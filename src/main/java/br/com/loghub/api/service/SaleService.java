package br.com.loghub.api.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import br.com.loghub.api.dto.SaleItemRequestDTO;
import br.com.loghub.api.dto.SaleItemResponseDTO;
import br.com.loghub.api.dto.SaleRequestDTO;
import br.com.loghub.api.dto.SaleResponseDTO;
import br.com.loghub.api.enums.SaleStatus;
import br.com.loghub.api.exception.BusinessException;
import br.com.loghub.api.exception.ResourceNotFoundException;
import br.com.loghub.api.kafka.producer.AuditEventPublisher;
import br.com.loghub.api.mapper.SaleMapper;
import br.com.loghub.api.entity.SaleItem;
import br.com.loghub.api.entity.Product;
import br.com.loghub.api.entity.User;
import br.com.loghub.api.entity.Sale;
import br.com.loghub.api.repository.SaleRepository;
import br.com.loghub.api.repository.ProductRepository;
import br.com.loghub.api.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import br.com.loghub.api.config.KafkaConfig;
import br.com.loghub.api.dto.PaymentEventDTO;
import br.com.loghub.api.enums.PaymentMethod;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.data.jpa.domain.Specification;
import jakarta.persistence.criteria.Join;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

@Service
@Transactional
@Slf4j
@RequiredArgsConstructor
public class SaleService {

    private final SaleRepository saleRepository;
    private final SaleMapper saleMapper;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final AuditEventPublisher auditEventPublisher;
    private final ObjectMapper objectMapper;
    private final AlertService alertService;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public SaleResponseDTO createSale(SaleRequestDTO dto) {
        log.info("Creating sale: userId={}", dto.getUserId());

        validateSaleRequestDTO(dto);
        Sale sale = saleMapper.toEntity(dto);
        User user = userRepository.findById(dto.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));
        sale.setUser(user);

        createSaleItems(sale, dto.getItems());

        calculateSaleTotals(sale);

        sale = saleRepository.save(sale);
        log.info("Sale created successfully: id={}", sale.getId());

        alertService.recomputeAlertsForSaleItems(sale.getId());

        auditEventPublisher.publish(
                "SALE_CREATED",
                toJson(Map.of(
                        "saleId", String.valueOf(sale.getId()),
                        "totalSale", String.valueOf(sale.getFinalValue()))),
                "SUCCESS",
                null);

        if (dto.getPaymentMethod() == PaymentMethod.CASH) { // dinheiro confirma na hora

            sale.setStatus(SaleStatus.COMPLETED);
            saleRepository.save(sale);
            log.info("Venda {} finalizada", sale.getId());

        } else { // demais métodos são assincronos

            PaymentEventDTO paymentEvent = PaymentEventDTO.builder()
                    .eventId(UUID.randomUUID().toString())
                    .type("PAYMENT_PROCESS")
                    .saleId(sale.getId())
                    .userId(user.getId())
                    .paymentMethod(dto.getPaymentMethod().name())
                    .amount(sale.getFinalValue())
                    .status("PENDING")
                    .createdAt(LocalDateTime.now())
                    .attemptCount(0)
                    .build();

            Sale finalSale = sale;
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            try {
                                kafkaTemplate.send(
                                        KafkaConfig.TOPIC_SERVICES,
                                        String.valueOf(finalSale.getId()),
                                        paymentEvent)
                                        .thenAccept(result -> log.info(
                                                "Venda {} publicada na fila de pagamentos (metodo={})",
                                                finalSale.getId(), dto.getPaymentMethod()))
                                        .exceptionally(ex -> {
                                                log.error("Falha ao publicar evento de pagamento para venda {}: {}",
                                                        finalSale.getId(), ex.getMessage(), ex);
                                                return null;
                                        });
                            } catch (Exception ex) {
                                log.error("Erro ao enviar evento de pagamento para venda {}: {}",
                                        finalSale.getId(), ex.getMessage(), ex);
                            }
                        }
                    });
        }

        return saleMapper.toResponseDTO(sale);
    }

    public SaleResponseDTO findSaleById(Long id) {
        log.info("Finding sale: id={}", id);

        Sale sale = saleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with ID: " + id));

        log.info("Sale found: id={}", id);
        return saleMapper.toResponseDTO(sale);
    }

    public List<SaleResponseDTO> listAllSales() {
        log.info("Listing all sales");

        List<Sale> sales = saleRepository.findAll();

        log.info("Total sales: {}", sales.size());
        return saleMapper.toResponseDTOList(sales);
    }

    // === (Ordenado por data de criação) ===
    public Page<SaleResponseDTO> listAllSalesByDate(Pageable pageable) {

        log.info("Listing all sales sorted by creation date");
        return saleRepository.findAllByOrderBySaleDateDesc(pageable)
                .map(saleMapper::toResponseDTO);
    }

    // === (Filtro por período, operador e produto usado na tela de Histórico de vendas) ===
    public Page<SaleResponseDTO> listSales(
            LocalDate startDate,
            LocalDate endDate,
            Long userId,
            Long productId,
            Pageable pageable) {

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BusinessException("A data inicial não pode ser posterior à data final.");
        }

        log.info(
                "Listing sales with filters: startDate={}, endDate={}, userId={}, productId={}",
                startDate, endDate, userId, productId);

        Specification<Sale> filters = (root, query, builder) -> builder.conjunction();

        if (startDate != null) {
            LocalDateTime startOfDay = startDate.atStartOfDay();
            filters = filters.and(
                    (root, query, builder) -> builder.greaterThanOrEqualTo(
                            root.get("saleDate"), startOfDay));
        }

        if (endDate != null) {
            LocalDateTime endOfDay = endDate.atTime(LocalTime.MAX);
            filters = filters.and(
                    (root, query, builder) -> builder.lessThanOrEqualTo(
                            root.get("saleDate"), endOfDay));
        }

        if (userId != null) {
            filters = filters.and(
                    (root, query, builder) -> builder.equal(
                            root.get("user").get("id"), userId));
        }

        if (productId != null) {
            filters = filters.and(
                    (root, query, builder) -> {
                        query.distinct(true);
                        Join<Sale, SaleItem> itemsJoin = root.join("items");
                        return builder.equal(
                                itemsJoin.get("product").get("productId"), productId);
                    });
        }

        return saleRepository.findAll(filters, pageable)
                .map(saleMapper::toResponseDTO);
    }

    public List<SaleResponseDTO> listSalesByStatus(SaleStatus status) {
        log.info("Listing sales by status: {}", status);

        List<Sale> sales = saleRepository.findByStatus(status);

        log.info("Total sales with status {}: {}", status, sales.size());
        return saleMapper.toResponseDTOList(sales);
    }

    public SaleResponseDTO cancelSale(Long id) {
        log.info("Canceling sale: id={}", id);

        Sale sale = saleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with ID: " + id));

        if (sale.getStatus() == SaleStatus.CANCELLED) {
            throw new BusinessException("Sale is already canceled");
        }

        for (SaleItem item : sale.getItems()) {

            Product product = item.getProduct();

            product.setStockQuantity(
                    product.getStockQuantity() + item.getQuantity());

            productRepository.save(product);
        }

        sale.setStatus(SaleStatus.CANCELLED);
        sale = saleRepository.save(sale);

        log.info("Sale canceled successfully: id={}", id);

        alertService.recomputeAlertsForSaleItems(sale.getId());

        auditEventPublisher.publish(
                "SALE_CANCELLED",
                toJson(Map.of(
                        "saleId", String.valueOf(sale.getId()))),
                "SUCCESS",
                null);

        return saleMapper.toResponseDTO(sale);
    }

    public SaleResponseDTO confirmSale(Long id) {
        log.info("Confirming sale: id={}", id);

        Sale sale = saleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with ID: " + id));

        if (sale.getStatus() != SaleStatus.PENDING) {
            throw new BusinessException("Only pending sales can be confirmed");
        }

        sale.setStatus(SaleStatus.CONFIRMED);
        sale = saleRepository.save(sale);

        log.info("Sale confirmed successfully: id={}", id);

        auditEventPublisher.publish(
                "SALE_CONFIRMED",
                toJson(Map.of(
                        "saleId", String.valueOf(sale.getId()))),
                "SUCCESS",
                null);

        return saleMapper.toResponseDTO(sale);
    }

    public SaleResponseDTO completeSale(Long id) {
        log.info("Completing sale: id={}", id);

        Sale sale = saleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found with ID: " + id));

        if (sale.getStatus() != SaleStatus.CONFIRMED) {
            throw new BusinessException("Only confirmed sales can be completed");
        }

        sale.setStatus(SaleStatus.COMPLETED);
        sale = saleRepository.save(sale);

        log.info("Sale completed successfully: id={}", id);

        auditEventPublisher.publish(
                "SALE_COMPLETED",
                toJson(Map.of(
                        "saleId", String.valueOf(sale.getId()))),
                "SUCCESS",
                null);

        return saleMapper.toResponseDTO(sale);
    }

    private String toJson(Map<String, Object> data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "Não foi possível serializar os dados do evento de auditoria.",
                    exception);
        }
    }

    private void validateSaleRequestDTO(SaleRequestDTO dto) {
        if (dto.getItems() == null || dto.getItems().isEmpty()) {
            throw new BusinessException("Sale must have at least one item");
        }

        for (SaleItemRequestDTO item : dto.getItems()) {
            if (item.getQuantity() <= 0) {
                throw new BusinessException("Quantity must be positive");
            }
            if (item.getDiscount() != null && item.getDiscount().compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("Discount cannot be negative");
            }
        }
    }

    private void createSaleItems(Sale sale, List<SaleItemRequestDTO> itemsDTO) {
        for (SaleItemRequestDTO itemDTO : itemsDTO) {
            SaleItem item = new SaleItem();
            item.setSale(sale);

            Product product = productRepository.findById(itemDTO.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Produto não encontrado com ID: " + itemDTO.getProductId()));

            if (!Boolean.TRUE.equals(product.getActive())) {
                throw new BusinessException(
                        "Produto inativo não pode ser vendido: " + product.getName());
            }

            if (product.getStockQuantity() < itemDTO.getQuantity()) {
                throw new BusinessException(
                        "Estoque insuficiente para o produto: " + product.getName());
            }

            product.setStockQuantity(
                    product.getStockQuantity() - itemDTO.getQuantity());

            productRepository.save(product);

            item.setProduct(product);
            item.setQuantity(itemDTO.getQuantity());
            item.setDiscount(itemDTO.getDiscount() != null ? itemDTO.getDiscount() : BigDecimal.ZERO);

            item.setUnitPrice(product.getPrice());

            BigDecimal subtotal = product.getPrice()
                    .multiply(new BigDecimal(item.getQuantity()))
                    .subtract(item.getDiscount());
            item.setSubtotal(subtotal);

            sale.getItems().add(item);
        }
    }

    private void calculateSaleTotals(Sale sale) {
        BigDecimal totalValue = sale.getItems().stream()
                .map(SaleItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        sale.setTotalValue(totalValue);

        BigDecimal finalValue = totalValue.subtract(sale.getTotalDiscount());
        sale.setFinalValue(finalValue);
    }
}