package br.com.loghub.api.controller;

import br.com.loghub.api.dto.AuditLogResponseDTO;
import br.com.loghub.api.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/audit")
@RequiredArgsConstructor
@Tag(name = "Audit Log", description = "Endpoints for audit management")
public class AuditLogController {

        private final AuditService auditService;

@GetMapping
@Operation(
        summary = "List audit logs",
        description = "Lists audit logs with pagination and optional filters"
)
@ApiResponses(value = {
        @ApiResponse(
                responseCode = "200",
                description = "Audit logs retrieved successfully"
        ),
        @ApiResponse(
                responseCode = "400",
                description = "Invalid filter parameters"
        ),
        @ApiResponse(
                responseCode = "500",
                description = "Internal server error"
        )
})
public ResponseEntity<Page<AuditLogResponseDTO>> getAllAuditLogs(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,

        @RequestParam(required = false)
        String user,

        @RequestParam(required = false)
        String status,

        @RequestParam(required = false)
        String typeEvent,

        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
        OffsetDateTime dataInicio,

        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
        OffsetDateTime dataFim
) {
    Pageable pageable = PageRequest.of(
            page,
            size,
            Sort.by(
                    Sort.Direction.DESC,
                    "timestamp"
            )
    );

    Page<AuditLogResponseDTO> result = auditService.findAll(
            user,
            status,
            typeEvent,
            dataInicio,
            dataFim,
            pageable
    );

    return ResponseEntity.ok(result);
}

        @GetMapping("/evento/{eventoId}")
        @Operation(summary = "Filter audit logs by event", description = "Lists audit logs filtered by event ID")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Audit logs retrieved successfully"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        public ResponseEntity<List<AuditLogResponseDTO>> getAuditLogByEventoId(
                        @PathVariable String eventoId) {
                return ResponseEntity.ok(auditService.findByEventId(eventoId));
        }

        @GetMapping("/tipo/{tipoEvento}")
        @Operation(summary = "Filter audit logs by event type", description = "Lists audit logs filtered by event type")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Audit logs retrieved successfully"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        public ResponseEntity<List<AuditLogResponseDTO>> getAuditLogByTipoEvento(
                        @PathVariable String tipoEvento) {
                return ResponseEntity.ok(auditService.findByTypeEvent(tipoEvento));
        }

        @GetMapping("/status/{status}")
        @Operation(summary = "Filter audit logs by status", description = "Lists audit logs filtered by status")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Audit logs retrieved successfully"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        public ResponseEntity<List<AuditLogResponseDTO>> getAuditLogByStatus(
                        @PathVariable String status) {
                return ResponseEntity.ok(auditService.findByStatus(status));
        }

        @GetMapping("/user-count")
        @Operation(summary = "Count log users", description = "Get quantity of users in the audit_log table")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Audit logs retrieved successfully"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        public ResponseEntity<Long> getUserCount() {
                return ResponseEntity.ok(auditService.countPerUser());
        }

        @GetMapping("/success-count")
        @Operation(summary = "Count success logs", description = "Get quantity of success logs in the audit_log table")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Audit logs retrieved successfully"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        public ResponseEntity<Long> getSuccessCount() {
                return ResponseEntity.ok(auditService.countSuccess());
        }

        @GetMapping("/failure-count")
        @Operation(summary = "Count failure logs", description = "Get quantity of failure logs in the audit_log table")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Audit logs retrieved successfully"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        public ResponseEntity<Long> getFailureCount() {
                return ResponseEntity.ok(auditService.countFailure());
        }

        @GetMapping("/periodo")
        @Operation(summary = "Filter audit logs by period", description = "Lists audit logs between two dates")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Audit logs retrieved successfully"),
                        @ApiResponse(responseCode = "400", description = "Invalid date or period parameters"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        public ResponseEntity<List<AuditLogResponseDTO>> getAuditLogByPeriodo(
                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dataInicio,
                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime dataFim) {
                return ResponseEntity.ok(auditService.findByPeriod(dataInicio, dataFim));
        }

        @GetMapping("/estatisticas")
        @Operation(summary = "Get audit statistics", description = "Returns statistics about successful and failed audit events")
        @ApiResponses(value = {
                        @ApiResponse(responseCode = "200", description = "Audit statistics retrieved successfully"),
                        @ApiResponse(responseCode = "500", description = "Internal server error")
        })
        public ResponseEntity<Map<String, Object>> getAuditStats() {
                Map<String, Object> stats = new HashMap<>();
                stats.put("sucesso", auditService.countPerStatus("SUCCESS"));
                stats.put("erro", auditService.countPerStatus("FAILURE"));
                stats.put("total", auditService.countPerStatus("SUCCESS") + auditService.countPerStatus("FAILURE"));
                return ResponseEntity.ok(stats);
        }
}
