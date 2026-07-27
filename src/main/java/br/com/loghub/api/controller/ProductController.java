package br.com.loghub.api.controller;
import br.com.loghub.api.dto.AddStockDTO;
import br.com.loghub.api.dto.ImportResultDTO;
import br.com.loghub.api.dto.ProductRequestDTO;
import br.com.loghub.api.dto.ProductResponseDTO;
import br.com.loghub.api.dto.ProductUpdatePriceDTO;
import br.com.loghub.api.dto.UpdateStatusDTO;
import br.com.loghub.api.dto.UpdateStockDTO;
import br.com.loghub.api.entity.Product;
import br.com.loghub.api.service.ExcelService;
import br.com.loghub.api.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import br.com.loghub.api.repository.ProductRepository;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/products")
@Tag(name = "Products", description = "Endpoints for products and stock management")
public class ProductController {

    @Autowired
    private ProductService productService;

    @Autowired
    private ExcelService excelService;

    @Autowired
    private ProductRepository productRepository;

    @PostMapping
    @Operation(summary = "Create product", description = "Creates a new product")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Product created successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid product data"),
            @ApiResponse(responseCode = "409", description = "Product with the same SKU or Part Number already exists"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<ProductResponseDTO> create(@Valid @RequestBody ProductRequestDTO requestDTO) {
        ProductResponseDTO product = productService.create(requestDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(product);
    }

    @GetMapping
    @Operation(summary = "List products", description = "Lists products with pagination")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Products retrieved successfully"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<Page<ProductResponseDTO>> findAll(@PageableDefault(
            page = 0,
            size = 10,
            sort = "name",
            direction = Sort.Direction.ASC ) Pageable pageable) {
        return ResponseEntity.ok(productService.findAll(pageable)
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Find product by ID", description = "Finds a product by its ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Product found"),
            @ApiResponse(responseCode = "404", description = "Product not found"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<ProductResponseDTO> findById(@PathVariable Long id) {
        return ResponseEntity.ok(productService.findById(id));
    }

    @GetMapping("/sku/{skuCode}")
    @Operation(summary = "Find product by SKU", description = "Finds a product by its SKU code")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Product found"),
            @ApiResponse(responseCode = "404", description = "Product not found"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<ProductResponseDTO> findBySkuCode(@PathVariable String skuCode) {
        ProductResponseDTO product = productService.findBySkuCode(skuCode);
        return ResponseEntity.ok(product);
    }

    @GetMapping("/name/{name}")
    @Operation(summary = "Find products by name", description = "Finds products by name with pagination")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Products retrieved successfully"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<Page<ProductResponseDTO>> findByName(
            @PathVariable String name,
            @PageableDefault(
                    page = 0,
                    size = 10,
                    sort = "name",
                    direction = Sort.Direction.ASC ) Pageable pageable) {
        Page<ProductResponseDTO> products = productService.findProductsByName( name, pageable);
        return ResponseEntity.ok(products);
    }

    @GetMapping("/internal-code/{codInter}")
    @Operation(summary = "Find product by internal code", description = "Finds a product by its internal code")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Product found"),
            @ApiResponse(responseCode = "404", description = "Product not found"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<ProductResponseDTO> findByCodInter(
            @PathVariable String codInter
    ) {
        ProductResponseDTO product = productService.findByCodInter(codInter);
        return ResponseEntity.ok(product);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update product", description = "Updates an existing product")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Product updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid product data"),
            @ApiResponse(responseCode = "404", description = "Product not found"),
            @ApiResponse(responseCode = "409", description = "Product with the same SKU or Part Number already exists"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<ProductResponseDTO> update(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequestDTO requestDTO
    ) {
        ProductResponseDTO product = productService.update(id, requestDTO);
        return ResponseEntity.ok(product);
    }

    @PutMapping("/{id}/price")
    @Operation(summary = "Update product price", description = "Updates the price of an existing product")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Product price updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid price data"),
            @ApiResponse(responseCode = "404", description = "Product not found"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<ProductResponseDTO> updatePrice(
            @PathVariable Long id,
            @Valid @RequestBody ProductUpdatePriceDTO dto
    ) {
        ProductResponseDTO product = productService.updatePrice(id, dto);
        return ResponseEntity.ok(product);
    }

    @PutMapping("/{id}/stock")
    @Operation(summary = "Update product stock", description = "Sets the absolute stock quantity of a product")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Product stock updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid stock data"),
            @ApiResponse(responseCode = "404", description = "Product not found"),
            @ApiResponse(responseCode = "409", description = "Product was updated by another user"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<ProductResponseDTO> updateStock(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStockDTO dto
    ) {
        ProductResponseDTO product =
                productService.updateStock(id, dto.getStockQuantity());

        return ResponseEntity.ok(product);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate product", description = "Sets a product as active or inactive without deleting it")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Product status updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid status data"),
            @ApiResponse(responseCode = "404", description = "Product not found"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<ProductResponseDTO> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusDTO dto
    ) {
        ProductResponseDTO product =
                productService.updateStatus(id, dto.getActive());

        return ResponseEntity.ok(product);
    }

    @PatchMapping("/{id}/stock/add")
    @Operation(summary = "Add product stock", description = "Adds a quantity to the existing product stock")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Stock added successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid quantity"),
            @ApiResponse(responseCode = "404", description = "Product not found"),
            @ApiResponse(responseCode = "409", description = "Product was updated by another user"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<ProductResponseDTO> addStock(
            @PathVariable Long id,
            @Valid @RequestBody AddStockDTO dto
    ) {
        ProductResponseDTO product =
                productService.addStock(id, dto.getQuantity());

        return ResponseEntity.ok(product);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete product", description = "Deletes a product by its ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Product deleted successfully"),
            @ApiResponse(responseCode = "404", description = "Product not found"),
            @ApiResponse(responseCode = "409", description = "Product cannot be deleted because it has associated sales"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<Void> deleteById(@PathVariable Long id) {
        productService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/export/template")
    @Operation(
            summary = "Download product template",
            description = "Downloads an Excel template for importing products"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Product template downloaded successfully"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<byte[]> downloadTemplateProdutos() {
        byte[] excelBytes = excelService.gerarTemplateProdutos();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDisposition(ContentDisposition.builder("attachment")
                .filename("template_produtos.xlsx").build());

        return ResponseEntity.ok().headers(headers).body(excelBytes);
    }

    @GetMapping("/export")
    @Operation(
            summary = "Export products",
            description = "Exports all registered products to an Excel file"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Products exported successfully"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<byte[]> exportarProdutos() {
        List<Product> products = productRepository.findAll();
        byte[] excelBytes = excelService.exportarProdutos(products);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDisposition(ContentDisposition.builder("attachment")
                .filename("produtos.xlsx").build());

        return ResponseEntity.ok().headers(headers).body(excelBytes);
    }

    @PostMapping("/import")
    @Operation(
            summary = "Import products",
            description = "Imports products from an Excel file"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Products imported successfully"),
            @ApiResponse(responseCode = "400", description = "The uploaded file is empty or invalid"),
            @ApiResponse(responseCode = "500", description = "Error processing the uploaded file")
    })
    public ResponseEntity<ImportResultDTO> importarProdutos(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        try {
            ImportResultDTO result = excelService.importarProdutos(file.getInputStream());
            return ResponseEntity.ok(result);
        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/export/inventory-template")
    @Operation(
            summary = "Download inventory template",
            description = "Downloads an Excel template for importing inventory"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Inventory template downloaded successfully"),
            @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public ResponseEntity<byte[]> downloadTemplateInventario() {
        byte[] excelBytes = excelService.gerarTemplateInventario();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDisposition(ContentDisposition.builder("attachment")
                .filename("template_inventario.xlsx").build());

        return ResponseEntity.ok().headers(headers).body(excelBytes);
    }

    @PostMapping("/import/inventory")
    @Operation(
            summary = "Import inventory",
            description = "Imports inventory data from an Excel file"
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Inventory imported successfully"),
            @ApiResponse(responseCode = "400", description = "The uploaded file is empty or invalid"),
            @ApiResponse(responseCode = "500", description = "Error processing the uploaded file")
    })
    public ResponseEntity<ImportResultDTO> importarInventario(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        try {
            ImportResultDTO result = excelService.importarInventario(file.getInputStream());
            return ResponseEntity.ok(result);
        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}