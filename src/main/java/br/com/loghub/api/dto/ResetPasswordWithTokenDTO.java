package br.com.loghub.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ResetPasswordWithTokenDTO {

    @NotBlank(message = "Token obrigatório.")
    private String token;

    @NotBlank(message = "A nova senha é obrigatória.")
    @jakarta.validation.constraints.Size(min = 8, message = "A senha deve ter no minimo 8 caracteres.")
    private String newPassword;
}