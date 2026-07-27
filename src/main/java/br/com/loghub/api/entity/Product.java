package br.com.loghub.api.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import br.com.loghub.api.entity.StorageLocation;

@Data
@Entity
@Table(name = "tb_products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long productId;

    @Column(name = "sku_code", unique = true, nullable = false)
    private String skuCode;

    @Column(name = "part_number", unique = true, nullable = false)
    private String partNumber;

    @Column(nullable = false)
    private String oem;

    @Column(name = "cod_inter", unique = true)
    private String codInter;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "stock_quantity", nullable = false)
    private Integer stockQuantity;

    @Column(name = "price", nullable = false)
    private BigDecimal price;

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    @Column(name = "minstock", nullable = false)
    private Integer minStockQuantity = 5; 

    @Column(name = "registration_date", updatable = false)
    private LocalDateTime registration_date;

    @Version
    private Long Version;

    @ManyToOne
    @JoinColumn(name = "storage_location_id", foreignKey = @ForeignKey(name = "fk_product_storage_location"))
    private StorageLocation location;

    @PrePersist
    protected void onCreate() {
        this.registration_date = LocalDateTime.now();
    }

    public String getCode() { return this.skuCode; }
    public Long getId() { return this.productId; }
}