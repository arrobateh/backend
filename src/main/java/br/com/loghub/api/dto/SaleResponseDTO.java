package br.com.loghub.api.dto;

import br.com.loghub.api.enums.PaymentMethod;
import br.com.loghub.api.enums.SaleStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SaleResponseDTO {

    private Long id;
    private LocalDateTime saleDate;
    private BigDecimal totalValue;
    private BigDecimal totalDiscount;
    private BigDecimal finalValue;
    private SaleStatus status;
    private PaymentMethod paymentMethod;
    private String observation;
    private String userName;
    private Long userId;
    private List<SaleItemResponseDTO> items;
}
