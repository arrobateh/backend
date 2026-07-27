package br.com.loghub.api.kafka.consumer;

import br.com.loghub.api.config.KafkaConfig;
import br.com.loghub.api.dto.EmailEventDTO;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Profile({ "api", "default" })
@Slf4j

public class EmailWorker {

    private static final int MAX_ATTEMPTS = 3;

    private final JavaMailSender mailSender;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @KafkaListener(topics = KafkaConfig.TOPIC_SERVICES, groupId = "email-group", containerFactory = "kafkaListenerContainerFactory")

    public void processEmail(EmailEventDTO event, Acknowledgment ack) {

        try {

            if (!"EMAIL_SEND".equals(event.getType())) {
                return;
            }

            log.info("EmailWorker: processando email. eventId={}, para={}, tentativa={}", event.getEventId(),
                    event.getTo(), event.getAttemptCount());

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(event.getTo());
            helper.setSubject(event.getSubject());
            helper.setText(event.getHtmlBody(), true);
            mailSender.send(message);

            log.info("EmailWorker: email enviado com sucesso. eventId={}, para={}",
                    event.getEventId(), event.getTo());

        } catch (Exception e) {

            log.error("EmailWorker: falha ao enviar email. eventId={}, tentativa={}, erro={}",
                    event.getEventId(), event.getAttemptCount(), e.getMessage());

            event.setAttemptCount(event.getAttemptCount() + 1);
            event.setFailureReason(e.getMessage());

            if (event.getAttemptCount() >= MAX_ATTEMPTS) {

                log.warn("EmailWorker: maximo de tentativas atingido. Enviando para DLQ. eventId={}",
                        event.getEventId());
                sendToDlq(event, e.getMessage());

            } else {

                log.info("EmailWorker: reenviando para retry. tentativa={}/{}",
                        event.getAttemptCount(), MAX_ATTEMPTS);
                kafkaTemplate.send(KafkaConfig.TOPIC_SERVICES, event.getEventId(), event);
            }

        } finally {

            ack.acknowledge();
        }
    }

    private void sendToDlq(EmailEventDTO event, String reason) {

        log.warn("EmailWorker: enviando para DLQ. eventId={}, para={}, motivo={}",
                event.getEventId(), event.getTo(), reason);
        event.setFailureReason(reason);
        kafkaTemplate.send(KafkaConfig.TOPIC_SERVICES_DLQ, event.getEventId(), event);
    }

}
