package br.com.loghub.api.service;

import br.com.loghub.api.dto.LowStockAlertDTO;
import br.com.loghub.api.entity.Alert;
import br.com.loghub.api.entity.Product;
import br.com.loghub.api.entity.SaleItem;
import br.com.loghub.api.repository.AlertRepository;
import br.com.loghub.api.repository.ProductRepository;
import br.com.loghub.api.repository.SaleItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AlertService {

    private final AlertRepository alertRepository;
    private final ProductRepository productRepository;
    private final SaleItemRepository saleItemRepository;
    private final JdbcTemplate jdbcTemplate;

    @Transactional
    public void recomputeProductAlerts(Product product, int currentQty) {
        String codigoSku = product.getSkuCode();
        int minQty = product.getMinStockQuantity();

        Long totalSoldLong = jdbcTemplate.queryForObject(
                "SELECT COALESCE(SUM(quantity), 0) FROM sale_item WHERE product_id = ?",
                Long.class, product.getProductId());
        long totalSold = totalSoldLong != null ? totalSoldLong : 0;

        if (currentQty == 0 || (minQty > 0 && currentQty <= minQty * 0.4)) {

            upsertAlert(
                    "critico",
                    product,
                    "Estoque crítico",
                    "O produto " + product.getName() + " possui " + currentQty + " unidades.",
                    "Prioridade alta");

            alertRepository.deleteByTypeAndProductCode("baixo", codigoSku);

        } else if (minQty > 0 && currentQty <= minQty) {

            upsertAlert(
                    "baixo",
                    product,
                    "Estoque baixo",
                    "O produto " + product.getName() + " possui " + currentQty
                            + " unidades, com mínimo de " + minQty + ".",
                    "Prioridade média");

            alertRepository.deleteByTypeAndProductCode("critico", codigoSku);

        } else {

            alertRepository.deleteByTypeAndProductCode("critico", codigoSku);
            alertRepository.deleteByTypeAndProductCode("baixo", codigoSku);
        }
        if (currentQty > 0 && minQty > 0 && currentQty <= minQty && totalSold > 0) {

            int sugestao = Math.max(minQty * 2 - currentQty, minQty);

            upsertAlert(
                    "reposicao",
                    product,
                    "Reposição sugerida",
                    "Comprar " + sugestao + " unidades de "
                            + product.getName()
                            + " para cobrir a demanda.",
                    "Sugestão simples");

        } else {

            alertRepository.deleteByTypeAndProductCode(
                    "reposicao",
                    codigoSku);
        }
        if (currentQty > 0 && totalSold == 0) {
            upsertAlert("parado", product,
                    "Pouca movimentação",
                    "O produto " + product.getName() + " possui " + currentQty + " unid. e nenhuma venda registrada.",
                    "Estoque parado");
        } else if (currentQty > 0 && totalSold > 0 && totalSold <= 5) {
            upsertAlert("parado", product,
                    "Pouca movimentação",
                    "O produto " + product.getName() + " possui " + currentQty + " unid. com apenas " + totalSold
                            + " vendas registradas.",
                    "Movimento baixo");
        } else {
            alertRepository.deleteByTypeAndProductCode("parado", codigoSku);
        }
    }

    @Transactional
    public void recomputeProductAlertsById(Long productId) {
        Optional<Product> productOpt = productRepository.findById(productId);
        if (productOpt.isEmpty()) {
            log.warn("Produto ID {} não encontrado para recálculo de alerta.", productId);
            return;
        }
        Product product = productOpt.get();
        recomputeProductAlerts(product, product.getStockQuantity());
    }

    @Transactional
    public void recomputeAlertsForSaleItems(Long saleId) {
        List<SaleItem> items = saleItemRepository.findBySaleIdWithProduct(saleId);
        for (SaleItem item : items) {
            Product product = item.getProduct();
            recomputeProductAlerts(product, product.getStockQuantity());
        }
        recomputeTopSold();
        recomputeLeastSold();
    }

    @Transactional
    public void recomputeAllSaleRankings() {
        recomputeTopSold();
        recomputeLeastSold();
    }

    private void recomputeTopSold() {
        String topSoldSql = """
                SELECT si.product_id, p.sku_code, p.name, SUM(si.quantity) AS total_sold
                FROM sale_item si
                JOIN tb_products p ON p.id = si.product_id
                GROUP BY si.product_id, p.sku_code, p.name
                ORDER BY total_sold DESC
                LIMIT 1
                """;

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(topSoldSql);

        alertRepository.deleteByType("vendido");

        if (!rows.isEmpty()) {
            Map<String, Object> top = rows.get(0);
            String skuCode = (String) top.get("sku_code");
            String name = (String) top.get("name");
            Number sold = (Number) top.get("total_sold");

            Alert alert = new Alert();
            alert.setType("vendido");
            alert.setProductCode(skuCode);
            alert.setTitle("Mais vendido");
            alert.setDescription(name + " lidera o ranking de vendas com " + sold + " unidades vendidas.");
            alert.setTag("Movimento alto");
            alert.setUpdatedAt(OffsetDateTime.now());

            alertRepository.save(alert);
        }
    }

    private void recomputeLeastSold() {
        String leastSoldSql = """
                SELECT si.product_id, p.sku_code, p.name, SUM(si.quantity) AS total_sold
                FROM sale_item si
                JOIN tb_products p ON p.id = si.product_id
                GROUP BY si.product_id, p.sku_code, p.name
                ORDER BY total_sold ASC
                LIMIT 1
                """;

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(leastSoldSql);

        alertRepository.deleteByType("menos_vendido");

        if (!rows.isEmpty()) {
            Map<String, Object> least = rows.get(0);
            String skuCode = (String) least.get("sku_code");
            String name = (String) least.get("name");
            Number sold = (Number) least.get("total_sold");

            Alert alert = new Alert();
            alert.setType("menos_vendido");
            alert.setProductCode(skuCode);
            alert.setTitle("Menos vendido");
            alert.setDescription(
                    name + " ocupa a última posição no ranking de vendas com " + sold + " unidades vendidas.");
            alert.setTag("Movimento baixo");
            alert.setUpdatedAt(OffsetDateTime.now());

            alertRepository.save(alert);
        }
    }

    // Mét0do para facilitar a obtenção de campos específicos dos alertas
@Transactional(readOnly = true)
public List<LowStockAlertDTO> getLowStockAlerts() {

    List<Alert> stockAlerts = alertRepository
            .findAllByOrderByUpdatedAtDesc()
            .stream()
            .filter(alert ->
                    "critico".equalsIgnoreCase(alert.getType())
                            || "baixo".equalsIgnoreCase(alert.getType())
            )
            .toList();

    return stockAlerts.stream()
            .map(alert -> {

                Optional<Product> productOpt =
                        productRepository.findBySkuCode(
                                alert.getProductCode()
                        );

                String name = productOpt
                        .map(Product::getName)
                        .orElse("Produto não encontrado");

                Integer stock = productOpt
                        .map(Product::getStockQuantity)
                        .orElse(0);

                String status =
                        "critico".equalsIgnoreCase(alert.getType())
                                ? "Crítico"
                                : "Baixo";

                return new LowStockAlertDTO(
                        alert.getProductCode(),
                        name,
                        stock,
                        alert.getUpdatedAt(),
                        status
                );
            })
            .toList();
}

    private void upsertAlert(String type, Product product, String title, String description, String tag) {
        Optional<Alert> existing = alertRepository.findByTypeAndProductCode(type, product.getSkuCode());
        Alert alert = existing.orElse(new Alert());
        alert.setType(type);
        alert.setProductCode(product.getSkuCode());
        alert.setTitle(title);
        alert.setDescription(description);
        alert.setTag(tag);
        alert.setUpdatedAt(OffsetDateTime.now());
        alertRepository.save(alert);
    }
}
