package br.com.loghub.api.kafka.consumer;

import br.com.loghub.api.config.KafkaConfig;
import br.com.loghub.api.dto.AuditEventDTO;
import br.com.loghub.api.repository.ProductRepository;
import br.com.loghub.api.service.AlertService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Profile({"stock-alert", "default"})
@Slf4j
public class StockAlertWorker {

    private final AlertService alertService;
    private final ProductRepository productRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = KafkaConfig.EVENT_SYSTEM, groupId = "stock-alert-group")
    @Transactional
    public void consumeEvent(AuditEventDTO event) {
        if (event == null || event.getTypeEvent() == null) {
            return;
        }

        try {
            switch (event.getTypeEvent()) {
                case "STOCK_CHANGED" -> handleStockChanged(event);
                case "SALE_CREATED" -> handleSaleCreated(event);
                case "SALE_CANCELLED" -> handleSaleCancelled(event);
                case "SALE_CONFIRMED" -> handleSaleConfirmed(event);
                default -> {
                }
            }
        } catch (Exception e) {
            log.error("Erro ao processar evento ID {}: {}", event.getEventID(), e.getMessage(), e);
        }
    }

    private void handleStockChanged(AuditEventDTO event) throws Exception {
        Map<String, Object> data = objectMapper.readValue(event.getData(), new TypeReference<>() {});

        Long productId = parseToLong(data.get("productId"));
        if (productId == null) {
            log.warn("productId não encontrado ou inválido no payload do evento {}", event.getEventID());
            return;
        }

        alertService.recomputeProductAlertsById(productId);
    }

    private void handleSaleCreated(AuditEventDTO event) throws Exception {
        if (event.getData() == null || event.getData().isBlank()) {
            return;
        }

        Map<String, Object> data = objectMapper.readValue(event.getData(), new TypeReference<>() {});
        Long saleId = parseToLong(data.get("saleId"));
        if (saleId == null) {
            log.warn("saleId não encontrado ou inválido no payload do evento {}", event.getEventID());
            return;
        }

        alertService.recomputeAlertsForSaleItems(saleId);
    }

    private void handleSaleCancelled(AuditEventDTO event) throws Exception {
        if (event.getData() == null || event.getData().isBlank()) {
            return;
        }

        Map<String, Object> data = objectMapper.readValue(event.getData(), new TypeReference<>() {});
        Long saleId = parseToLong(data.get("saleId"));
        if (saleId == null) {
            log.warn("saleId não encontrado ou inválido no payload do evento {}", event.getEventID());
            return;
        }

        alertService.recomputeAlertsForSaleItems(saleId);
    }

    private void handleSaleConfirmed(AuditEventDTO event) throws Exception {
        if (event == null || event.getData() == null || event.getData().isBlank()) {
            return;
        }

        Map<String, Object> data = objectMapper.readValue(event.getData(), new TypeReference<>() {});
        Long saleId = parseToLong(data.get("saleId"));
        if (saleId == null) {
            log.warn("saleId não encontrado ou inválido no payload do evento {}", event.getEventID());
            return;
        }

        alertService.recomputeAlertsForSaleItems(saleId);
        alertService.recomputeAllSaleRankings();
    }
    
    private Long parseToLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        } else if (value instanceof String str) {
            try {
                return Long.parseLong(str.trim());
            } catch (NumberFormatException e) {
                log.warn("Falha ao converter String para Long: {}", str);
            }
        }
        return null;
    }
}