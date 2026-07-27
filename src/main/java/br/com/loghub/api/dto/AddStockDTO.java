package br.com.loghub.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class AddStockDTO {

    @NotNull(message = "A quantidade é obrigatória.")
    @Positive(message = "A quantidade adicionada deve ser maior que zero.")
    private Integer quantity;

}
