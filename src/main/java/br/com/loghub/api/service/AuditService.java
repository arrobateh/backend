package br.com.loghub.api.service;

import br.com.loghub.api.dto.AuditLogResponseDTO;
import br.com.loghub.api.entity.AuditLog;
import br.com.loghub.api.exception.BusinessException;
import br.com.loghub.api.repository.AuditLogRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public Page<AuditLogResponseDTO> findAll(
            Pageable pageable) {
        return auditLogRepository
                .findAll(pageable)
                .map(this::toDTO);
    }

    private String cleanFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    public Page<AuditLogResponseDTO> findAll(
            String user,
            String status,
            String typeEvent,
            OffsetDateTime dataInicio,
            OffsetDateTime dataFim,
            Pageable pageable) {
        String userFilter = cleanFilter(user);

        String cleanedStatus = cleanFilter(status);
        String statusFilter = cleanedStatus == null
                ? null
                : cleanedStatus.toUpperCase(Locale.ROOT);

        String cleanedTypeEvent = cleanFilter(typeEvent);
        String typeEventFilter = cleanedTypeEvent == null
                ? null
                : cleanedTypeEvent.toUpperCase(Locale.ROOT);

        if (statusFilter != null
                && !VALID_STATUS.contains(statusFilter)) {
            throw new BusinessException("Status inválido.");
        }

        if (dataInicio != null
                && dataFim != null
                && dataInicio.isAfter(dataFim)) {
            throw new BusinessException(
                    "A data inicial não pode ser posterior à data final.");
        }

        Specification<AuditLog> filters = (root, query, builder) -> builder.conjunction();

        if (userFilter != null) {
            String userPattern = "%" + userFilter.toLowerCase(Locale.ROOT) + "%";

            filters = filters.and(
                    (root, query, builder) -> builder.like(
                            builder.lower(
                                    root.<String>get("user")),
                            userPattern));
        }

        if (statusFilter != null) {
            filters = filters.and(
                    (root, query, builder) -> builder.equal(
                            builder.upper(
                                    root.<String>get("status")),
                            statusFilter));
        }

        if (typeEventFilter != null) {
            filters = filters.and(
                    (root, query, builder) -> builder.equal(
                            builder.upper(
                                    root.<String>get("typeEvent")),
                            typeEventFilter));
        }

        if (dataInicio != null) {
            filters = filters.and(
                    (root, query, builder) -> builder.greaterThanOrEqualTo(
                            root.<OffsetDateTime>get("timestamp"),
                            dataInicio));
        }

        if (dataFim != null) {
            filters = filters.and(
                    (root, query, builder) -> builder.lessThanOrEqualTo(
                            root.<OffsetDateTime>get("timestamp"),
                            dataFim));
        }

        return auditLogRepository
                .findAll(filters, pageable)
                .map(this::toDTO);
    }

    public List<AuditLogResponseDTO> findByEventId(String eventoId) {
        return auditLogRepository.findByEventID(eventoId).stream().map(this::toDTO).toList();
    }

    public List<AuditLogResponseDTO> findByTypeEvent(String tipoEvento) {
        return auditLogRepository.findByTypeEvent(tipoEvento).stream().map(this::toDTO).toList();
    }

    private static final Set<String> VALID_STATUS = Set.of(
            "SUCCESS",
            "FAILURE");

    public List<AuditLogResponseDTO> findByStatus(String status) {
        if (!VALID_STATUS.contains(status.toUpperCase())) {
            throw new BusinessException("Status inválido.");
        }
        return auditLogRepository.findByStatus(status).stream().map(this::toDTO).toList();
    }

    public List<AuditLogResponseDTO> findByPeriod(OffsetDateTime inicio, OffsetDateTime fim) {
        return auditLogRepository.findByTimestampRange(inicio, fim).stream().map(this::toDTO).toList();
    }

    public Long countPerStatus(String status) {
        return auditLogRepository.countByStatus(status);
    }

    public Long countPerUser() {
        return auditLogRepository.countByUser();
    }

    public Long countSuccess() {
        return auditLogRepository.countSuccess();
    }

    public Long countFailure() {
        return auditLogRepository.countFailure();
    }

    private AuditLogResponseDTO toDTO(AuditLog auditLog) {
        var builder = AuditLogResponseDTO.builder()
                .id(auditLog.getId())
                .eventId(auditLog.getEventID())
                .typeEvent(auditLog.getTypeEvent())
                .user(auditLog.getUser())
                .timestamp(auditLog.getTimestamp())
                .status(auditLog.getStatus())
                .messageError(auditLog.getMessageError());

        if (auditLog.getData() != null && !auditLog.getData().isBlank()) {
            try {
                JsonNode json = objectMapper.readTree(auditLog.getData());
                builder.httpMethod(json.has("httpMethod") ? json.get("httpMethod").asText() : null);
                builder.url(json.has("url") ? json.get("url").asText() : null);
                builder.request(json.has("request") ? objectMapper.convertValue(json.get("request"),
                        Object.class) : null);
            } catch (Exception e) {
                log.warn("Não foi possivel parsear dados do audit log {}: {}", auditLog.getId(), e.getMessage());
            }
        }
        return builder.build();
    }
}