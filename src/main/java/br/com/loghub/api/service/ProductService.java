package br.com.loghub.api.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import br.com.loghub.api.dto.ProductRequestDTO;
import br.com.loghub.api.dto.ProductResponseDTO;
import br.com.loghub.api.dto.ProductUpdatePriceDTO;
import br.com.loghub.api.entity.Product;
import br.com.loghub.api.entity.StorageLocation;
import br.com.loghub.api.exception.ProductHasSaleException;
import br.com.loghub.api.exception.ProductNotFoundException;
import br.com.loghub.api.kafka.producer.AuditEventPublisher;
import br.com.loghub.api.repository.ProductRepository;
import br.com.loghub.api.repository.StorageLocationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.lang.NonNull;
import java.util.List;

@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private StorageLocationRepository storageLocationRepository;

    @Autowired
    private AuditEventPublisher auditEventPublisher;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AlertService alertService;

    /**
     * Somente ADMIN pode ver/editar produtos desativados. Demais papéis (ex.: STOCKKEEPER)
     * enxergam o catálogo como se os produtos inativos não existissem.
     */
    private boolean isAdmin() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null) {
            return false;
        }

        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority -> authority.equals("ROLE_ADMIN"));
    }

    @Transactional
    public ProductResponseDTO create(ProductRequestDTO requestDTO) {
        if (productRepository.existsBySkuCode(requestDTO.getSkuCode())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um produto cadastrado com este código SKU.");
        }

        if (productRepository.existsByPartNumber(requestDTO.getPartNumber())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um produto cadastrado com este Part Number.");
        }

        if (requestDTO.getCodInter() != null && !requestDTO.getCodInter().isBlank()
                && productRepository.existsByCodInter(requestDTO.getCodInter())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um produto cadastrado com este código interno.");
        }

        Product product = new Product();
        product.setSkuCode(requestDTO.getSkuCode());
        product.setPartNumber(requestDTO.getPartNumber());
        product.setOem(requestDTO.getOem());
        product.setCodInter(requestDTO.getCodInter());
        product.setName(requestDTO.getName());
        product.setDescription(requestDTO.getDescription());
        product.setStockQuantity(requestDTO.getStockQuantity());
        product.setPrice(requestDTO.getPrice());
        product.setActive(requestDTO.getIsActive() != null ? requestDTO.getIsActive() : true);

        if (requestDTO.getLocation() != null) {
            StorageLocation location = new StorageLocation();
            location.setCorridor(requestDTO.getLocation().getCorridor());
            location.setShelf(requestDTO.getLocation().getShelf());
            location.setDrawerBox(requestDTO.getLocation().getDrawerBox());

            StorageLocation savedLocation = storageLocationRepository.save(location);

            product.setLocation(savedLocation);
        }

        Product savedProduct = productRepository.save(product);

        alertService.recomputeProductAlerts(savedProduct, savedProduct.getStockQuantity());

        auditEventPublisher.publish(
                "PRODUCT_CREATED",
                toJson(Map.of(
                        "productId", String.valueOf(savedProduct.getId()),
                        "nameProduct", savedProduct.getName())),
                "SUCCESS",
                null);

        return new ProductResponseDTO(savedProduct);
    }

    public Page<ProductResponseDTO> findAll(@NonNull Pageable pageable) {
        Page<Product> products = isAdmin()
                ? productRepository.findAll(pageable)
                : productRepository.findByActiveTrue(pageable);

        return products.map(ProductResponseDTO::new);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponseDTO> findProductsByName(
            String name,
            Pageable pageable) {

        String trimmedName = name.trim();

        Page<Product> products = isAdmin()
                ? productRepository.findByNameContainingIgnoreCase(trimmedName, pageable)
                : productRepository.findByActiveTrueAndNameContainingIgnoreCase(trimmedName, pageable);

        return products.map(ProductResponseDTO::new);
    }

    public ProductResponseDTO findById(Long id) {
        Product product = productRepository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));

        if (!isAdmin() && !Boolean.TRUE.equals(product.getActive())) {
            throw new ProductNotFoundException(id);
        }

        return new ProductResponseDTO(product);
    }

    public ProductResponseDTO findBySkuCode(String skuCode) {
        Product product = productRepository.findBySkuCode(skuCode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Produto não encontrado para o SKU informado."));

        if (!isAdmin() && !Boolean.TRUE.equals(product.getActive())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Produto não encontrado para o SKU informado.");
        }

        auditEventPublisher.publish(
                "PRODUCT_RETRIEVED",
                toJson(Map.of(
                        "productId", String.valueOf(product.getId()))),
                "SUCCESS",
                null);

        return new ProductResponseDTO(product);
    }

    public ProductResponseDTO findByCodInter(String codInter) {
        Product product = productRepository.findByCodInter(codInter)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Produto não encontrado para o código interno informado."));

        if (!isAdmin() && !Boolean.TRUE.equals(product.getActive())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Produto não encontrado para o código interno informado.");
        }

        return new ProductResponseDTO(product);
    }

    public List<ProductResponseDTO> findByName(String name) {
        List<Product> products = isAdmin()
                ? productRepository.findByNameContainingIgnoreCase(name)
                : productRepository.findByActiveTrueAndNameContainingIgnoreCase(name);

        return products.stream()
                .map(ProductResponseDTO::new)
                .toList();
    }

    @Transactional
    public ProductResponseDTO update(Long id, ProductRequestDTO updatedProduct) {

        Product product = productRepository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));

        if (!isAdmin() && !Boolean.TRUE.equals(product.getActive())) {
            throw new ProductNotFoundException(id);
        }

        if (!product.getSkuCode().equals(updatedProduct.getSkuCode())
                && productRepository.existsBySkuCode(updatedProduct.getSkuCode())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um produto cadastrado com este código SKU.");
        }

        if (!product.getPartNumber().equals(updatedProduct.getPartNumber())
                && productRepository.existsByPartNumber(updatedProduct.getPartNumber())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um produto cadastrado com este Part Number.");
        }

        String novoCodInter = updatedProduct.getCodInter();
        if (novoCodInter != null && !novoCodInter.isBlank()
                && !novoCodInter.equals(product.getCodInter())
                && productRepository.existsByCodInter(novoCodInter)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um produto cadastrado com este código interno.");
        }

        product.setSkuCode(updatedProduct.getSkuCode());
        product.setPartNumber(updatedProduct.getPartNumber());
        product.setOem(updatedProduct.getOem());
        product.setCodInter(updatedProduct.getCodInter());
        product.setName(updatedProduct.getName());
        product.setDescription(updatedProduct.getDescription());
        product.setStockQuantity(updatedProduct.getStockQuantity());
        product.setPrice(updatedProduct.getPrice());
        if (updatedProduct.getMinStockQuantity() != null) {
            product.setMinStockQuantity(updatedProduct.getMinStockQuantity());
        }

        if (updatedProduct.getLocation() != null) {
            StorageLocation location = new StorageLocation();
            location.setCorridor(updatedProduct.getLocation().getCorridor());
            location.setShelf(updatedProduct.getLocation().getShelf());
            location.setDrawerBox(updatedProduct.getLocation().getDrawerBox());

            product.setLocation(storageLocationRepository.save(location));
        }

        Product savedProduct = productRepository.save(product);

        alertService.recomputeProductAlerts(savedProduct, savedProduct.getStockQuantity());

        auditEventPublisher.publish(
                "PRODUCT_UPDATED",
                toJson(Map.of(
                        "productId", String.valueOf(savedProduct.getId()))),
                "SUCCESS",
                null);

        return new ProductResponseDTO(savedProduct);
    }

    public ProductResponseDTO updatePrice(Long id, ProductUpdatePriceDTO dto) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));

        product.setPrice(dto.getPrice());

        Product savedProduct = productRepository.save(product);

        auditEventPublisher.publish(
                "PRODUCT_PRICE_UPDATED",
                toJson(Map.of(
                        "productId", String.valueOf(savedProduct.getId()))),
                "SUCCESS",
                null);

        return new ProductResponseDTO(savedProduct);
    }

    @Transactional
    public ProductResponseDTO addStock(Long id, Integer quantity) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));

        Integer currentStock = product.getStockQuantity();

        if (currentStock == null) {
            currentStock = 0;
        }

        product.setStockQuantity(currentStock + quantity);

        Product savedProduct = productRepository.save(product);

        alertService.recomputeProductAlerts(savedProduct, savedProduct.getStockQuantity());

        auditEventPublisher.publish(
                "STOCK_CHANGED",
                toJson(Map.of(
                        "productId", String.valueOf(savedProduct.getId()))),
                "SUCCESS",
                null);

        return new ProductResponseDTO(savedProduct);
    }

    public ProductResponseDTO updateStock(Long id, Integer stockQuantity) {
        Product product = productRepository.findById(
                id)
                .orElseThrow(() -> new ProductNotFoundException(id));

        product.setStockQuantity(stockQuantity);

        Product savedProduct = productRepository.save(product);

        alertService.recomputeProductAlerts(savedProduct, savedProduct.getStockQuantity());

        auditEventPublisher.publish(
                "STOCK_CHANGED",
                toJson(Map.of(
                        "productId", String.valueOf(savedProduct.getId()))),
                "SUCCESS",
                null);

        return new ProductResponseDTO(savedProduct);
    }

    public ProductResponseDTO updateStatus(Long id, Boolean active) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));

        product.setActive(active);

        Product savedProduct = productRepository.save(product);

        auditEventPublisher.publish(
                active ? "PRODUCT_ACTIVATED" : "PRODUCT_DEACTIVATED",
                toJson(Map.of(
                        "productId", String.valueOf(savedProduct.getId()))),
                "SUCCESS",
                null);

        return new ProductResponseDTO(savedProduct);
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

    public void deleteById(Long id) {
        if (!productRepository.existsById(id)) {
            throw new ProductNotFoundException(id);
        }

        try {
            productRepository.deleteById(id);
        } catch (DataIntegrityViolationException e) {
            throw new ProductHasSaleException(id);
        }
    }
}