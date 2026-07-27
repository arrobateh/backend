package br.com.loghub.api.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateStatusDTO {

    @NotNull(message = "O status (active) é obrigatório.")
    private Boolean active;
}