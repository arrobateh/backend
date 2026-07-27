package br.com.loghub.api.dto;

import br.com.loghub.api.enums.UserStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class StatusChangeDTO {

    @NotNull(message = "New status is required.")
    private UserStatus newStatus;

}