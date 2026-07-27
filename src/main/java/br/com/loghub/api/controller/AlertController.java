package br.com.loghub.api.controller;

import br.com.loghub.api.dto.LowStockAlertDTO;
import br.com.loghub.api.repository.AlertRepository;
import br.com.loghub.api.service.AlertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/alerts")
@Tag(name = "Alert", description = "Endpoints for inventory and stock alerts")
public class AlertController {

    private final AlertRepository alertRepository;
    private final AlertService alertService;

    public AlertController(AlertRepository alertRepository, AlertService alertService, AlertService alertService1) {
        this.alertRepository = alertRepository;
        this.alertService = alertService1;
    }

    @GetMapping
    @Operation(summary = "List alerts", description = "Lists all alerts ordered by most recently updated")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Alerts retrieved successfully"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public List<Map<String, Object>> list() {
        return alertRepository.findAllByOrderByUpdatedAtDesc().stream()
                .map(a -> Map.<String, Object>of(
                        "type", a.getType(),
                        "title", a.getTitle(),
                        "desc", a.getDescription(),
                        "tag", a.getTag(),
                        "updatedAt", a.getUpdatedAt()
                ))
                .toList();
    }

    @GetMapping("/low-stock")
    @Operation(summary = "List low-stock alerts", description = "Lists products with low stock")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Low-stock alerts retrieved successfully"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<List<LowStockAlertDTO>> getLowStockAlerts() {
        return ResponseEntity.ok(alertService.getLowStockAlerts());
    }
}
