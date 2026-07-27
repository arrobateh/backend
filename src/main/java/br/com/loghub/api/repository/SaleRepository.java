package br.com.loghub.api.repository;

import br.com.loghub.api.enums.SaleStatus;
import br.com.loghub.api.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SaleRepository extends JpaRepository<Sale, Long>, JpaSpecificationExecutor<Sale> {

    // === (Ordenação automática por data de criação) ===
    List<Sale> findAllByOrderBySaleDateDesc();

    List<Sale> findByStatus(SaleStatus status);
    List<Sale> findByUserId(Long userId);
    List<Sale> findBySaleDateBetween(LocalDateTime start, LocalDateTime end);
    List<Sale> findByStatusAndSaleDateBetween(SaleStatus status, LocalDateTime start, LocalDateTime end);
    List<Sale> findByPaymentMethod(br.com.loghub.api.enums.PaymentMethod paymentMethod);
    Page<Sale> findAllByOrderBySaleDateDesc(Pageable pageable);

    // Ajustadas as queries abaixo de "SaleSale" para "Sale"
    @Query("SELECT s FROM Sale s LEFT JOIN FETCH s.items")
    List<Sale> findAllWithItems();

    @Query("SELECT s FROM Sale s LEFT JOIN FETCH s.items WHERE s.id = :id")
    Sale findByIdWithItems(@Param("id") Long id);

    @Query("SELECT s.status, COUNT(s) FROM Sale s GROUP BY s.status")
    List<Object[]> countByStatus();

    @Query("SELECT s.status, SUM(s.finalValue) FROM Sale s GROUP BY s.status")
    List<Object[]> sumFinalValueByStatus();
}