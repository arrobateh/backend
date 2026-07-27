package br.com.loghub.api.repository;

import br.com.loghub.api.entity.Alert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface AlertRepository extends JpaRepository<Alert, Long> {
    List<Alert> findAllByOrderByUpdatedAtDesc();

    Optional<Alert> findByTypeAndProductCode(String type, String productCode);

    @Modifying
    @Transactional
    @Query("DELETE FROM Alert a WHERE a.type = :type AND a.productCode = :productCode")
    void deleteByTypeAndProductCode(String type, String productCode);

    @Modifying
    @Transactional
    @Query("DELETE FROM Alert a WHERE a.type = :type")
    void deleteByType(String type);

    @Modifying
    @Transactional
    @Query("DELETE FROM Alert a WHERE a.productCode = :productCode AND a.type IN ('critico', 'reposicao')")
    void deleteStockAlertsByProductCode(String productCode);
}
