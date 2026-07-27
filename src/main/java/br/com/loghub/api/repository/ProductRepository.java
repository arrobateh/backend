package br.com.loghub.api.repository;

import br.com.loghub.api.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsBySkuCode(String skuCode);

    boolean existsByPartNumber(String partNumber);

    boolean existsByCodInter(String codInter);

    Optional<Product> findBySkuCode(String skuCode);

    Optional<Product> findByCodInter(String codInter);
    
    List<Product> findByNameContainingIgnoreCase(String name);

    Page<   Product> findByNameContainingIgnoreCase(
            String name,
            Pageable pageable
    );

    Page<Product> findByActiveTrue(Pageable pageable);

    Page<Product> findByActiveTrueAndNameContainingIgnoreCase(
            String name,
            Pageable pageable
    );

    List<Product> findByActiveTrueAndNameContainingIgnoreCase(String name);

    default Optional<Product> findByCodigoSku(String codigoSku) {
        return findBySkuCode(codigoSku);
    }

    default boolean existsByCodigoSku(String codigoSku) {
        return existsBySkuCode(codigoSku);
    }
}