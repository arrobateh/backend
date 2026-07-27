package br.com.loghub.api.dto;

import lombok.*;

import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class LowStockAlertDTO {
    String skuCode;
    String name;
    Integer stockQuantity;
    OffsetDateTime lastSale;
    String status;
}
