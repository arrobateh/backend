package br.com.loghub.api.kafka.consumer;

import br.com.loghub.api.config.KafkaConfig;
import br.com.loghub.api.dto.PaymentEventDTO;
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

public class DlqPaymentMonitor {

    @KafkaListener(topics = KafkaConfig.TOPIC_SERVICES_DLQ, groupId = "dlq-monitor-group", containerFactory = "kafkaListenerContainerFactory")

    public void onDlqMessage(PaymentEventDTO event, Acknowledgment ack) {

        try {
            log.error("========= DLQ - PAGAMENTO FALHOU =========");
            log.error("  Event ID:   {}", event.getEventId());
            log.error("  Sale ID:    {}", event.getSaleId());
            log.error("  User ID:    {}", event.getUserId());
            log.error("  Metodo:     {}", event.getPaymentMethod());
            log.error("  Valor:      R$ {}", event.getAmount());
            log.error("  Tentativas: {}", event.getAttemptCount());
            log.error("  Motivo:     {}", event.getFailureReason());
            log.error("  Criado em:  {}", event.getCreatedAt());
            log.error("============================================");
        } finally {
            ack.acknowledge();
        }

    }

}
