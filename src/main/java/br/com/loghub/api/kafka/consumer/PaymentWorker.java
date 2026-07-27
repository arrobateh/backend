package br.com.loghub.api.kafka.consumer;

import br.com.loghub.api.config.KafkaConfig;
import br.com.loghub.api.dto.PaymentEventDTO;
import br.com.loghub.api.entity.PaymentRecord;
import br.com.loghub.api.entity.Sale;
import br.com.loghub.api.enums.SaleStatus;
import br.com.loghub.api.repository.PaymentRepository;
import br.com.loghub.api.repository.SaleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Profile({ "api", "default" })
@Slf4j
public class PaymentWorker {

    private static final int MAX_ATTEMPTS = 3;

    private final SaleRepository saleRepository;
    private final PaymentRepository paymentRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @KafkaListener(topics = KafkaConfig.TOPIC_SERVICES, groupId = "payment-group", containerFactory = "kafkaListenerContainerFactory")
    @Transactional
    public void processPayment(PaymentEventDTO event, Acknowledgment ack) {

        try {
            if (!"PAYMENT_PROCESS".equals(event.getType())) {
                return;
            }

            log.info("PaymentWorker: evento recebido. eventId={}, saleId={}, tentativa={}",
                    event.getEventId(), event.getSaleId(), event.getAttemptCount());

            if (paymentRepository.existsByEventId(event.getEventId())) {
                log.info("PaymentWorker: evento {} ja processado. Pulando.", event.getEventId());
                return;
            }

            Sale sale = saleRepository.findById(event.getSaleId()).orElse(null);

            if (sale == null) {
                log.error("PaymentWorker: venda {} nao encontrada. Enviando para DLQ.", event.getSaleId());
                sendToDlq(event, "Venda nao encontrada: " + event.getSaleId());
                return;
            }

            if (sale.getStatus() == SaleStatus.COMPLETED) {
                log.info("PaymentWorker: venda {} ja COMPLETED. Idempotencia de estado.", event.getSaleId());
                return;
            }

            if (sale.getStatus() == SaleStatus.CANCELLED) {
                log.warn("PaymentWorker: venda {} CANCELLED. Ignorando pagamento.", event.getSaleId());
                return;
            }

            boolean paymentSuccess = simulatePaymentProcessing(event);

            if (paymentSuccess) {

                sale.setStatus(SaleStatus.COMPLETED);
                saleRepository.save(sale);

                paymentRepository.save(PaymentRecord.builder()
                        .eventId(event.getEventId())
                        .saleId(event.getSaleId())
                        .status("COMPLETED")
                        .processedAt(LocalDateTime.now())
                        .build());

                log.info("PaymentWorker: pagamento da venda {} processado com SUCESSO.", event.getSaleId());

            } else {

                throw new RuntimeException("Simulacao de pagamento retornou falha.");
            }

        } catch (Exception e) {

            log.error("PaymentWorker: falha no processamento. eventId={}, tentativa={}, erro={}", event.getEventId(),
                    event.getAttemptCount(), e.getMessage());

            event.setAttemptCount(event.getAttemptCount() + 1);
            event.setFailureReason(e.getMessage());
            event.setStatus("FAILED");

            if (event.getAttemptCount() >= MAX_ATTEMPTS) {

                sendToDlq(event, e.getMessage());

                paymentRepository.save(PaymentRecord.builder()
                        .eventId(event.getEventId())
                        .saleId(event.getSaleId())
                        .status("FAILED")
                        .processedAt(LocalDateTime.now())
                        .build());

            } else {

                log.info("PaymentWorker: reenviando para retry. tentativa={}/{}",
                        event.getAttemptCount(), MAX_ATTEMPTS);
                kafkaTemplate.send(KafkaConfig.TOPIC_SERVICES,
                        String.valueOf(event.getSaleId()), event);
            }
        } finally {
            ack.acknowledge();
        }
    }

    private boolean simulatePaymentProcessing(PaymentEventDTO event) {

        try {

            Thread.sleep(2000 + (long) (Math.random() * 3000));

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();
        }

        return Math.random() > 0.1;
    }

    private void sendToDlq(PaymentEventDTO event, String reason) {

        log.warn("PaymentWorker: enviando para DLQ. eventId={}, motivo={}",
                event.getEventId(), reason);
        event.setStatus("DLQ");
        event.setFailureReason(reason);
        kafkaTemplate.send(KafkaConfig.TOPIC_SERVICES_DLQ,
                String.valueOf(event.getSaleId()), event);

    }

}
