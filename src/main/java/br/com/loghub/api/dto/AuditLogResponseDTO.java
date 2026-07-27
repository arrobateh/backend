package br.com.loghub.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuditLogResponseDTO {

    private Long id;
    private String eventId;
    private String typeEvent;
    private String user;
    private OffsetDateTime timestamp;
    private String status;
    private String messageError;
    private String userId;

    private String httpMethod;
    private String url;
    private Object request;
    private Object response;
}
