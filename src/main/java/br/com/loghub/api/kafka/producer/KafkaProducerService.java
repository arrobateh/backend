package br.com.loghub.api.kafka.producer;

import br.com.loghub.api.dto.AuditEventDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaProducerService {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publish(AuditEventDTO event) {
        try {
            kafkaTemplate.send(event.getTopic(), event);
            log.debug("Mensagem publicada no tópico: {}", event.getTypeEvent());
        } catch (Exception e) {
            log.error("Erro ao publicar mensagem no tópico {}: {}", event.getTopic(), e.getMessage());
        }
    }
}