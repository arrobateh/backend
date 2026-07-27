package br.com.loghub.api.dto;

import br.com.loghub.api.enums.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SaleRequestDTO {

    @NotNull(message = "User ID is required")
    private Long userId;
    @NotNull(message = "Payment method is required")
    private PaymentMethod paymentMethod;
    private BigDecimal totalDiscount;
    private String observation;
    @Valid
    @NotNull(message = "Items list is required")
    private List<SaleItemRequestDTO> items;
}
