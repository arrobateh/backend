package br.com.loghub.api.repository;

import br.com.loghub.api.entity.SaleItem;
import br.com.loghub.api.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SaleItemRepository extends JpaRepository<SaleItem, Long> {

    List<SaleItem> findBySale(Sale sale);
    List<SaleItem> findBySaleId(Long saleId);
    List<SaleItem> findByProductId(Long productId);

    @Query("SELECT i FROM SaleItem i JOIN FETCH i.product WHERE i.sale.id = :saleId")
    List<SaleItem> findBySaleIdWithProduct(@Param("saleId") Long saleId);

    @Query("SELECT i.product.productId, SUM(i.quantity) FROM SaleItem i GROUP BY i.product.productId")
    List<Object[]> sumQuantityByProduct();

    @Query("SELECT SUM(i.subtotal) FROM SaleItem i WHERE i.sale.id = :saleId")
    java.math.BigDecimal sumSubtotalBySaleId(@Param("saleId") Long saleId);

    @Query("SELECT COUNT(i) FROM SaleItem i WHERE i.sale.id = :saleId")
    Long countBySaleId(@Param("saleId") Long saleId);
}
