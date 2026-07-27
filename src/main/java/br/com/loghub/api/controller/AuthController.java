package br.com.loghub.api.controller;

import br.com.loghub.api.dto.AuthRequestDTO;
import br.com.loghub.api.dto.AuthResponseDTO;
import br.com.loghub.api.dto.ResetPasswordDTO;
import br.com.loghub.api.repository.UserRepository;
import br.com.loghub.api.service.AuthService;
import br.com.loghub.api.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import br.com.loghub.api.dto.ForgotPasswordDTO;
import br.com.loghub.api.dto.ResetPasswordWithTokenDTO;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Profile({ "api", "default" })
@Tag(name = "Authentication", description = "Endpoints for auth management")
public class AuthController {

        private final AuthService authService;
        private final UserRepository userRepository;

        @Value("${api.security.cookie.name:loghub_token}")
        private String cookieName;

        @Value("${api.security.cookie.max-age:7200}")
        private int cookieMaxAge;

        @Value("${api.security.cookie.domain:}")
        private String cookieDomain;

        @Value("${api.security.cookie.secure:false}")
        private boolean cookieSecure;

        @PostMapping("/login")
        @Operation(summary = "Authenticate user", description = "Authenticates a user and returns the authentication response")
        @ApiResponses(value = {
                @ApiResponse(responseCode = "200", description = "Authentication successful"),
                @ApiResponse(responseCode = "400", description = "Invalid login data"),
                @ApiResponse(responseCode = "401", description = "Invalid email or password"),
                @ApiResponse(responseCode = "428", description = "Password reset is required"),
                @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        public ResponseEntity<AuthResponseDTO> login(
                        @Valid @RequestBody AuthRequestDTO request,
                        HttpServletResponse response) {

                AuthResponseDTO dto = authService.login(request);

                String token = authService.getLastGeneratedToken();

                long durationInSeconds = request.isRemember() ? (30L * 24 * 60 * 60) : -1;

                ResponseCookie cookie = ResponseCookie.from(cookieName, token)
                                .httpOnly(true)
                                .secure(cookieSecure)
                                .sameSite("Lax")
                                .path("/api")
                                .maxAge(durationInSeconds)
                                .domain(cookieDomain)
                                .build();

                response.addHeader("Set-Cookie", cookie.toString());

                return ResponseEntity.ok(dto);
        }

        @PostMapping("/reset-password")
        @Operation(summary = "Reset password", description = "Updates the user's password")
        @ApiResponses(value = {
                @ApiResponse(responseCode = "200", description = "Password updated successfully"),
                @ApiResponse(responseCode = "400", description = "Invalid password data"),
                @ApiResponse(responseCode = "404", description = "User not found"),
                @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody ResetPasswordDTO request) {
                authService.resetPassword(request);

                return ResponseEntity.ok(Map.of("message", "Senha atualizada. Realize o login novamente."));
        }

        @PostMapping("/forgot-password")
        @Operation(
                summary = "Request password recovery",
                description = "Requests password recovery instructions for the provided email"
        )
        @ApiResponses(value = {
                @ApiResponse(responseCode = "200", description = "Password recovery request processed successfully"),
                @ApiResponse(responseCode = "400", description = "Invalid email data"),
                @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        public ResponseEntity<Map<String, String>> forgotPassword(
                        @Valid @RequestBody ForgotPasswordDTO request) {

                authService.forgotPassword(request.getEmail());

                return ResponseEntity.ok(
                                Map.of("message",
                                                "Se o e-mail estiver cadastrado, você receberá instruções para redefinir a senha."));
        }

        @PostMapping("/reset-password-with-token")
        @Operation(
                summary = "Reset password with token",
                description = "Resets the user's password using a valid password recovery token"
        )
        @ApiResponses(value = {
                @ApiResponse(responseCode = "200", description = "Password reset successfully"),
                @ApiResponse(responseCode = "400", description = "Invalid or expired token, or invalid password data"),
                @ApiResponse(responseCode = "404", description = "User associated with the token not found"),
                @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        public ResponseEntity<Map<String, String>> resetPasswordWithToken(
                        @Valid @RequestBody ResetPasswordWithTokenDTO request) {

                authService.resetPasswordWithToken(
                                request.getToken(),
                                request.getNewPassword());

                return ResponseEntity.ok(
                                Map.of("message", "Senha redefinida com sucesso."));
        }

        @GetMapping("/me")
        @Operation(
                summary = "Get authenticated user",
                description = "Returns information about the currently authenticated user"
        )
        @ApiResponses(value = {
                @ApiResponse(responseCode = "200", description = "Authenticated user retrieved successfully"),
                @ApiResponse(responseCode = "401", description = "User is not authenticated"),
                @ApiResponse(responseCode = "404", description = "Authenticated user was not found"),
                @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        public ResponseEntity<AuthResponseDTO> me() {

                org.springframework.security.core.Authentication auth = org.springframework.security.core.context.SecurityContextHolder
                                .getContext().getAuthentication();

                if (auth == null || !auth.isAuthenticated()
                                || "anonymousUser".equals(auth.getPrincipal())) {
                        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

                }

                org.springframework.security.core.userdetails.UserDetails userDetails = (org.springframework.security.core.userdetails.UserDetails) auth
                                .getPrincipal();

                User user = userRepository.findByEmail(userDetails.getUsername())
                                .orElseThrow(() -> new RuntimeException("Usuario nao encontrado."));

                return ResponseEntity.ok(new AuthResponseDTO(
                                user.getRole().name(), user.getFullName(), user.getId()));
        }

        @PostMapping("/logout")
        @Operation(
                summary = "Logout user",
                description = "Expires the authentication cookie and logs out the current user"
        )
        @ApiResponses(value = {
                @ApiResponse(responseCode = "204", description = "Logout successfully completed"),
                @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        public ResponseEntity<Void> logout(HttpServletResponse response) {

                ResponseCookie cookie = ResponseCookie.from(cookieName, "")
                                .httpOnly(true)
                                .secure(cookieSecure)
                                .sameSite("Lax")
                                .path("/api")
                                .maxAge(0)
                                .domain(cookieDomain)
                                .build();

                response.addHeader("Set-Cookie", cookie.toString());

                return ResponseEntity.noContent().build();
        }

}