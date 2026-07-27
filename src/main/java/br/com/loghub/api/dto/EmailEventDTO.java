package br.com.loghub.api.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor

public class EmailEventDTO {

    private String eventId;
    private String type;
    private String to;
    private String subject;
    private String htmlBody;
    private int attemptCount;
    private String failureReason;

}
