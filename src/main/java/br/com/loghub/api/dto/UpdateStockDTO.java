package br.com.loghub.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

@Data
public class UpdateStockDTO {

    @NotNull(message = "A quantidade é obrigatória.")
    @PositiveOrZero(message = "A quantidade deve ser igual ou maior que zero.")
    private Integer stockQuantity;
}
