package br.com.loghub.api.kafka.consumer;

import br.com.loghub.api.config.KafkaConfig;
import br.com.loghub.api.dto.EmailEventDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Profile({ "api", "default" })
@Slf4j

public class DlqEmailMonitor {

    @KafkaListener(topics = KafkaConfig.TOPIC_SERVICES_DLQ, groupId = "dlq-email-monitor-group", containerFactory = "kafkaListenerContainerFactory")

    public void onDlqMessage(EmailEventDTO event, Acknowledgment ack) {

        try {

            if (!"EMAIL_SEND".equals(event.getType())) {
                return;
            }

            log.error("========= DLQ - EMAIL FALHOU =========");
            log.error("  Event ID:    {}", event.getEventId());
            log.error("  Destinatario: {}", event.getTo());
            log.error("  Assunto:      {}", event.getSubject());
            log.error("  Tentativas:   {}", event.getAttemptCount());
            log.error("  Motivo:       {}", event.getFailureReason());
            log.error("=========================================");

        } finally {

            ack.acknowledge();
        }
    }
}
