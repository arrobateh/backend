package br.com.loghub.api.kafka.producer;

import br.com.loghub.api.config.KafkaConfig;
import br.com.loghub.api.dto.AuditEventDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditEventPublisher {

    private final KafkaProducerService kafkaProducerService;

    public void publish(String typeEvent, String data, String status, String messageError) {
        try {
            AuditEventDTO event = AuditEventDTO.builder()
                    .topic(KafkaConfig.EVENT_SYSTEM)
                    .eventID(UUID.randomUUID().toString())
                    .typeEvent(typeEvent)
                    .user(obterUsuarioAutenticado())
                    .userID(obterUsuarioAutenticado())
                    .data(data)
                    .status(status)
                    .messageError(messageError)
                    .saleId(null)
                    .build();

            kafkaProducerService.publish(event);

            log.debug("Evento publicado: tipo={}, usuario={}", typeEvent, event.getUser());
        } catch (Exception e) {
            log.warn("Falha ao publicar evento de auditoria: {} - {}", typeEvent, e.getMessage());
        }
    }

    private String obterUsuarioAutenticado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()
                && !"anonymousUser".equals(auth.getName())) {
            return auth.getName();
        }
        return "SISTEMA";
    }
}
