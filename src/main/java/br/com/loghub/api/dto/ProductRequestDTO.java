package br.com.loghub.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class ProductRequestDTO {

    @NotBlank(message = "O código SKU é obrigatório.")
    @Size(
    max = 32,
    message = "O código SKU deve ter no máximo 32 caracteres."
    )
    private String skuCode; 

    @NotBlank(message = "O Part Number é obrigatório.")
    private String partNumber;

    @NotBlank(message = "A marca/OEM é obrigatória.")
    private String oem;

    private String codInter; 

    @NotBlank(message = "O nome do produto é obrigatório.")
    private String name; 

    private String description; 

    @NotNull(message = "A quantidade em estoque não pode ser nula.")
    @PositiveOrZero(message = "A quantidade de estoque deve ser igual ou maior que zero.")
    private Integer stockQuantity; 

    @PositiveOrZero(message = "O estoque mínimo deve ser igual ou maior que zero.")
    private Integer minStockQuantity;

    @NotNull(message = "O preço não pode ser nulo.")
    @PositiveOrZero(message = "O preço deve ser igual ou maior que zero.")
    private BigDecimal price; 

    private StorageLocationDTO location;
    
    private Boolean isActive = true; 
}