package br.com.loghub.api.kafka.consumer;

import br.com.loghub.api.config.KafkaConfig;
import br.com.loghub.api.dto.AuditEventDTO;
import br.com.loghub.api.entity.AuditLog;
import br.com.loghub.api.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import java.time.OffsetDateTime;

@Profile({"audit", "default"})
@Service
@RequiredArgsConstructor
@Slf4j
public class AuditWorker {

    private final AuditLogRepository auditLogRepository;

    @KafkaListener(topics = KafkaConfig.EVENT_SYSTEM, groupId = "audit-group")
    public void consumeEvent(AuditEventDTO event) {
        try {
            AuditLog auditLog = new AuditLog();
            auditLog.setEventID(event.getEventID());
            auditLog.setTypeEvent(event.getTypeEvent());
            auditLog.setData(event.getData());
            auditLog.setUser(event.getUser());
            auditLog.setTimestamp(OffsetDateTime.now());
            auditLog.setStatus(event.getStatus());
            auditLog.setMessageError(event.getMessageError());
            auditLog.setTopic(event.getTopic());
            auditLog.setUserId(event.getUser());
            auditLog.setSaleId(event.getSaleId());


            auditLogRepository.save(auditLog);

            log.info("Evento auditado: topico {}, tipo={}, eventoID={}, status={}",
                    event.getTopic(), event.getTypeEvent(), event.getEventID(), event.getStatus());
        } catch (Exception e) {
            log.error("Erro ao processar evento de auditoria: {}", event, e);
        }
    }
}