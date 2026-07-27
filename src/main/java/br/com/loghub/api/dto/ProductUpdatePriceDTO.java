package br.com.loghub.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class ProductUpdatePriceDTO {

    @NotNull(message = "Price cannot be null.")
    @PositiveOrZero(message = "Price must be equal to or greater than zero.")
    private BigDecimal price;
}
