package br.com.loghub.api.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.email.remetente}")
    private String remetente;

    public void sendPasswordResetEmail(String to, String resetLink) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(remetente);
            helper.setTo(to);
            helper.setSubject("Redefinição de senha — LogHub");
            helper.setText(buildPasswordResetHtml(resetLink), true);

            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("Erro ao enviar e-mail de redefinição.", e);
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
                                    <a href="{RESET_LINK}" style="display:inline-block;padding:14px 34px;font-size:15px;font-weight:700;color:#FFFFFF;text-decoration:none;border-radius:8px;">
                                      Redefinir minha senha                                        
                                    </a>
                                    </td>
                                </tr>
                                </table>
                                <table role="presentation" width="100%" cellspacing="0" cellpadding="0"
                                style="margin-bottom:24px;">
                                <tr>
                                    <td style="border-top:1px solid #494E58;"></td>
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
            """.replace("{RESET_LINK}", resetLink);
    }
}