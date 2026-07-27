package br.com.loghub.api.controller;

import br.com.loghub.api.dto.SaleRequestDTO;
import br.com.loghub.api.dto.SaleResponseDTO;
import br.com.loghub.api.enums.SaleStatus;
import br.com.loghub.api.service.SaleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/sales")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "Sales", description = "Endpoints for sales management")
public class SaleController {

    private final SaleService saleService;

    @PostMapping
    @Operation(summary = "Create sale", description = "Creates a new sale in the system")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Sale created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid data"),
            @ApiResponse(responseCode = "404", description = "User or product not found"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<SaleResponseDTO> createSale(
            @Parameter(description = "Sale data") @RequestBody @Valid SaleRequestDTO dto) {

        log.info("Received request to create sale");
        SaleResponseDTO response = saleService.createSale(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Find sale by ID", description = "Finds a specific sale by ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Sale found"),
            @ApiResponse(responseCode = "404", description = "Sale not found"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<SaleResponseDTO> findSaleById(
            @Parameter(description = "Sale ID") @PathVariable Long id) {

        log.info("Received request to find sale: id={}", id);
        SaleResponseDTO response = saleService.findSaleById(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    @Operation(summary = "List all sales sorted by creation date", description = "Lists all sales in the system, optionally filtered by period, operator and product")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "List of sales"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })

    public ResponseEntity<Page<SaleResponseDTO>> listAllSales(
            @Parameter(description = "Data inicial do período (YYYY-MM-DD)")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,

            @Parameter(description = "Data final do período (YYYY-MM-DD)")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate,

            @Parameter(description = "ID do operador (usuário) responsável pela venda")
            @RequestParam(required = false)
            Long userId,

            @Parameter(description = "ID do produto vendido")
            @RequestParam(required = false)
            Long productId,

            @PageableDefault(sort = "saleDate", direction = Sort.Direction.DESC)
            Pageable pageable) {

        log.info("Received request to list sales with filters: startDate={}, endDate={}, userId={}, productId={}",
                startDate, endDate, userId, productId);
        return ResponseEntity.ok(saleService.listSales(startDate, endDate, userId, productId, pageable));
    }

    @GetMapping("/status/{status}")
    @Operation(summary = "List sales by status", description = "Lists sales filtered by status")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "List of sales"),
            @ApiResponse(responseCode = "400", description = "Invalid status"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<List<SaleResponseDTO>> listSalesByStatus(
            @Parameter(description = "Sale status") @PathVariable SaleStatus status) {

        log.info("Received request to list sales by status: {}", status);
        List<SaleResponseDTO> response = saleService.listSalesByStatus(status);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/cancel")
    @Operation(summary = "Cancel sale", description = "Cancels an existing sale")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Sale canceled"),
            @ApiResponse(responseCode = "404", description = "Sale not found"),
            @ApiResponse(responseCode = "400", description = "Sale cannot be canceled"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<SaleResponseDTO> cancelSale(
            @Parameter(description = "Sale ID") @PathVariable Long id) {

        log.info("Received request to cancel sale: id={}", id);
        SaleResponseDTO response = saleService.cancelSale(id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/confirm")
    @Operation(summary = "Confirm sale", description = "Confirms a pending sale")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Sale confirmed"),
            @ApiResponse(responseCode = "404", description = "Sale not found"),
            @ApiResponse(responseCode = "400", description = "Sale cannot be confirmed"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<SaleResponseDTO> confirmSale(
            @Parameter(description = "Sale ID") @PathVariable Long id) {

        log.info("Received request to confirm sale: id={}", id);
        SaleResponseDTO response = saleService.confirmSale(id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}/complete")
    @Operation(summary = "Complete sale", description = "Completes a confirmed sale")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Sale completed"),
            @ApiResponse(responseCode = "404", description = "Sale not found"),
            @ApiResponse(responseCode = "400", description = "Sale cannot be completed"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<SaleResponseDTO> completeSale(
            @Parameter(description = "Sale ID") @PathVariable Long id) {

        log.info("Received request to complete sale: id={}", id);
        SaleResponseDTO response = saleService.completeSale(id);
        return ResponseEntity.ok(response);
    }
}