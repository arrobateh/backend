package br.com.loghub.api.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import br.com.loghub.api.dto.AuthRequestDTO;
import br.com.loghub.api.dto.AuthResponseDTO;
import br.com.loghub.api.dto.ResetPasswordDTO;
import br.com.loghub.api.entity.PasswordResetToken;
import br.com.loghub.api.entity.User;
import br.com.loghub.api.enums.UserStatus;
import br.com.loghub.api.exception.*;
import br.com.loghub.api.kafka.producer.AuditEventPublisher;
import br.com.loghub.api.repository.PasswordResetTokenRepository;
import br.com.loghub.api.repository.UserRepository;
import br.com.loghub.api.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import br.com.loghub.api.config.KafkaConfig;
import br.com.loghub.api.dto.EmailEventDTO;
import org.springframework.kafka.core.KafkaTemplate;
import java.util.UUID;

import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
@RequiredArgsConstructor
@Profile({ "api", "default" })
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final ObjectMapper objectMapper;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditEventPublisher auditEventPublisher;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailService emailService;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    private final ThreadLocal<String> lastGeneratedToken = new ThreadLocal<>();

    @Value("${app.frontend.url}")
    private String frontendUrl;

    public AuthResponseDTO login(AuthRequestDTO request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Erro de sincronização."));

        if (user.getStatus() == UserStatus.INACTIVE) {
            log.warn("Tentativa de login em conta desativada. email={}", user.getEmail());
            throw new UserInactiveException();
        }

        if (user.isAccountLocked()) {
            throw new LockedException("Conta bloqueada. Atividades suspeitas detectadas.");
        }

        if (user.isMustChangePassword()) {
            throw new PasswordResetRequiredException();
        }

        String token = jwtService.generateToken(user.getEmail(), user.getRole().name());
        this.lastGeneratedToken.set(token);

        SecurityContextHolder.getContext().setAuthentication(authentication);

        auditEventPublisher.publish(
                "USER_LOGIN",
                toJson(Map.of(
                        "email", user.getEmail(),
                        "role", user.getRole().name())),
                "SUCCESS",
                null);

        return new AuthResponseDTO(user.getRole().name(), user.getFullName(), user.getId());
    }

    public void resetPassword(ResetPasswordDTO request) {

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getOldPassword()));

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("Erro de sincronização."));

        String hashedNewPassword = passwordEncoder.encode(request.getNewPassword());
        user.setPassword(hashedNewPassword);
        user.setMustChangePassword(false);

        userRepository.save(user);

        auditEventPublisher.publish(
                "USER_PASSWORD_RESET",
                toJson(Map.of(
                        "email", user.getEmail())),
                "SUCCESS",
                null);
    }

    public String getLastGeneratedToken() {

        String token = this.lastGeneratedToken.get();
        this.lastGeneratedToken.remove();

        return token;
    }

    public void forgotPassword(String email) {

        userRepository.findByEmail(email).ifPresent(user -> {

            String token = UUID.randomUUID().toString();
            PasswordResetToken resetToken = PasswordResetToken.builder()
                    .token(token)
                    .email(email)
                    .expiresAt(LocalDateTime.now(ZoneId.of("America/Sao_Paulo")).plusHours(1))
                    .used(false)
                    .build();
            passwordResetTokenRepository.save(resetToken);
            String resetLink = frontendUrl + "/reset-password-with-token?token=" + token;

            EmailEventDTO emailEvent = EmailEventDTO.builder()
                    .eventId(UUID.randomUUID().toString())
                    .type("EMAIL_SEND")
                    .to(email)
                    .subject("Redefinição de senha — LogHub")
                    .htmlBody(buildPasswordResetHtml(resetLink))
                    .attemptCount(0)
                    .build();

            try {
                kafkaTemplate.send(
                        KafkaConfig.TOPIC_SERVICES,
                        emailEvent.getEventId(),
                        emailEvent)
                        .thenAccept(result -> log.info(
                                "Email de reset publicado na fila Kafka. email={}, eventId={}",
                                email, emailEvent.getEventId()))
                        .exceptionally(ex -> {
                                log.error("Falha ao publicar evento de email para {}: {}",
                                        email, ex.getMessage(), ex);
                                return null;
                        });
            } catch (Exception ex) {
                log.error("Erro ao enviar evento de email para {}: {}", email, ex.getMessage(), ex);
            }
        });
    }

    public void resetPasswordWithToken(String token, String newPassword) {
        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(token)
                .orElseThrow(() -> new InvalidPasswordResetTokenException("Token inválido."));

        if (resetToken.isUsed()) {
            throw new PasswordResetTokenAlreadyUsedException("Este link já foi utilizado.");
        }

        if (resetToken.getExpiresAt().isBefore(LocalDateTime.now(ZoneId.of("America/Sao_Paulo")))) {
            throw new PasswordResetTokenExpiredException("Este link expirou.");
        }

        User user = userRepository.findByEmail(resetToken.getEmail())
                .orElseThrow(() -> new PasswordResetSynchronizationException("Erro de sincronização."));

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);
    }

    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void clearExpiredTokens() {
        passwordResetTokenRepository.deleteByExpiresAtBefore(LocalDateTime.now(ZoneId.of("America/Sao_Paulo")));
    }

    private String toJson(Map<String, Object> data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "Não foi possível serializar os dados do evento de auditoria.",
                    exception);
        }
    }

    private String buildPasswordResetHtml(String resetLink) {
        return """
                <!DOCTYPE html>
                <html lang="pt-BR">
                <head>
                <meta charset="UTF-8" />
                <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                <title>Redefinição de Senha — LogHub</title>
                </head>
                <body style="margin:0;padding:0;background-color:#141A26;font-family:'Segoe UI',Arial,sans-serif;">
                <table role="presentation" width="100%" cellspacing="0" cellpadding="0"
                    style="background-color:#141A26;padding:40px 16px;">
                    <tr>
                    <td align="center">
                        <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="max-width:520px;">
                        <tr>
                            <td style="background-color:#212631;border-radius:12px;overflow:hidden;box-shadow:0 8px 32px rgba(0,0,0,.35);">
                            <table role="presentation" width="100%" cellspacing="0" cellpadding="0">
                                <tr>
                                <td style="height:4px;background-color:#CA4A09;"></td>
                                </tr>
                            </table>
                            <table role="presentation" width="100%" cellspacing="0" cellpadding="0"
                                style="padding:40px 36px;">
                                <tr>
                                <td>
                                    <h1 style="margin:0 0 10px;font-size:24px;font-weight:700;color:#FFFFFF;line-height:1.3;">
                                    Redefinição de senha
                                    </h1>
                                    <p style="margin:0 0 24px;font-size:14px;line-height:1.7;color:#C5C8D0;">
                                    Recebemos uma solicitação para redefinir a senha da sua conta no ambiente operacional
                                    <strong style="color:#FFFFFF;">LogHub</strong>.
                                    </p>
                                    <table role="presentation" width="100%" cellspacing="0" cellpadding="0"
                                    style="margin-bottom:24px;">
                                    <tr>
                                        <td style="border-top:1px solid #494E58;"></td>
                                    </tr>
                                    </table>
                                    <p style="margin:0 0 28px;font-size:15px;line-height:1.7;color:#FFFFFF;">
                                    Clique no botão abaixo para criar uma nova senha. O link é válido por
                                    <strong style="color:#CA4A09;">1 hora</strong>
                                    e pode ser utilizado apenas uma vez.
                                    </p>
                                    <table role="presentation" cellspacing="0" cellpadding="0" style="margin-bottom:32px;">
                                    <tr>
                                        <td bgcolor="#CA4A09" style="border-radius:8px;">
                                        <a href="{RESET_LINK}"
                                            style="display:inline-block;padding:14px 34px;font-size:15px;font-weight:700;color:#FFFFFF;text-decoration:none;border-radius:8px;">
                                            Redefinir minha senha
                                    </tr>
                                    </table>
                                    <table role="presentation" width="100%" cellspacing="0" cellpadding="0"
                                    style="background-color:#141A26;border-left:4px solid #CA4A09;border-radius:0 8px 8px 0;">
                                    <tr>
                                        <td style="padding:16px;">
                                        <p style="margin:0;font-size:13px;line-height:1.7;color:#C5C8D0;">
                                            <strong style="color:#FFFFFF;">Não foi você?</strong><br><br>
                                            Se você não solicitou essa redefinição, basta ignorar este e-mail.
                                            Sua senha permanecerá a mesma e nenhuma alteração será realizada.
                                        </p>
                                        </td>
                                    </tr>
                                    </table>
                                </td>
                                </tr>
                            </table>
                            </td>
                        </tr>
                        <tr>
                            <td align="center" style="padding-top:28px;">
                            <p style="margin:0 0 6px;font-size:12px;color:#C5C8D0;">
                                © 2026 LogHub — Controle de Autopeças.
                            </p>
                            <p style="margin:0;font-size:11px;color:#C5C8D0;">
                                Este é um e-mail automático. Por favor, não responda.
                            </p>
                            </td>
                        </tr>
                        </table>
                    </td>
                    </tr>
                </table>
                </body>
                </html>
                """
                .replace("{RESET_LINK}", resetLink);
    }

}