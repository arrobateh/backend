package br.com.loghub.api.dto;

import br.com.loghub.api.entity.Product;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductResponseDTO {
    private Long id;
    private String skuCode;
    private String partNumber;
    private String oem;
    private String codInter;
    private String name;
    private String description;
    private Integer stockQuantity;
    private Boolean available;
    private BigDecimal price;
    private Boolean active;
    private Integer minStockQuantity;
    private Long locationId;
    

    public ProductResponseDTO(Product product) {
        this.id = product.getProductId();
        this.skuCode = product.getSkuCode();
        this.partNumber = product.getPartNumber();
        this.oem = product.getOem();
        this.codInter = product.getCodInter();
        this.name = product.getName();
        this.description = product.getDescription();
        this.stockQuantity = product.getStockQuantity();
        this.available = product.getStockQuantity() != null
                && product.getStockQuantity() > 0;
        this.price = product.getPrice();
        this.active = product.getActive();
        this.minStockQuantity = product.getMinStockQuantity();
                
        if (product.getLocation() != null) {
            this.locationId = product.getLocation().getStorageLocationId();
        }
    }
}