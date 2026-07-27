package br.com.loghub.api.dto;

import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentEventDTO {

    private String eventId;
    private String type;
    private Long saleId;
    private Long userId;
    private String paymentMethod;
    private BigDecimal amount;
    private String status;
    private LocalDateTime createdAt;
    private int attemptCount;
    private String failureReason;

}
