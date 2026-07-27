package br.com.loghub.api.entity;

import br.com.loghub.api.entity.Sale;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Check;

import java.time.OffsetDateTime;

@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false)
    private String eventID;

    @Column(name = "type_event", nullable = false)
    private String typeEvent;

    @Column(name = "data", columnDefinition = "TEXT")
    private String data;

    @Column(name = "\"user\"")
    private String user;

    @Column(name = "timestamptz", nullable = false)
    private OffsetDateTime timestamp;

    @Column(name = "user_id")
    private String userId;

    @Column(name = "status", nullable = false)
    @Check(constraints = "status IN ('SUCCESS', 'FAILURE')")
    private String status;

    @Column(name = "message_error", columnDefinition = "TEXT")
    private String messageError;

    @Column(name = "topic")
    private String topic;


    @Column(name = "sale_id")
    private Long saleId;
}
