package br.com.loghub.api.service;

import br.com.loghub.api.dto.ImportResultDTO;
import br.com.loghub.api.entity.Product;
import br.com.loghub.api.entity.StorageLocation;
import br.com.loghub.api.kafka.producer.AuditEventPublisher;
import br.com.loghub.api.repository.ProductRepository;
import br.com.loghub.api.repository.StorageLocationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExcelService {

    private final ProductRepository productRepository;
    private final StorageLocationRepository storageLocationRepository;
    private final AuditEventPublisher auditEventPublisher;



    private static final String[] TEMPLATE_HEADERS = {
            "SKU", "Part Number", "OEM", "Cod. Interno", "Nome",
            "Descricao", "Preco", "Qtd. Estoque", "Estoque Minimo",
            "Corredor", "Prateleira", "Gaveta"
    };

    private static final String[] INVENTORY_HEADERS = {
            "SKU", "Quantidade Contada", "Observacao"
    };

    public byte[] gerarTemplateProdutos() {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Produtos");
            Row headerRow = sheet.createRow(0);

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);

            for (int i = 0; i < TEMPLATE_HEADERS.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(TEMPLATE_HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }

            for (int i = 0; i < TEMPLATE_HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            workbook.write(outputStream);
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Erro ao gerar template de produtos", e);
        }
    }

    public byte[] gerarTemplateInventario() {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Inventario");
            Row headerRow = sheet.createRow(0);

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            for (int i = 0; i < INVENTORY_HEADERS.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(INVENTORY_HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }

            for (int i = 0; i < INVENTORY_HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            workbook.write(outputStream);
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Erro ao gerar template de inventario", e);
        }
    }

    public byte[] exportarProdutos(List<Product> products) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Produtos");
            Row headerRow = sheet.createRow(0);

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            for (int i = 0; i < TEMPLATE_HEADERS.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(TEMPLATE_HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowNum = 1;
            for (Product product : products) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(product.getSkuCode() != null ? product.getSkuCode() : "");
                row.createCell(1).setCellValue(product.getPartNumber() != null ? product.getPartNumber() : "");
                row.createCell(2).setCellValue(product.getOem() != null ? product.getOem() : "");
                row.createCell(3).setCellValue(product.getCodInter() != null ? product.getCodInter() : "");
                row.createCell(4).setCellValue(product.getName() != null ? product.getName() : "");
                row.createCell(5).setCellValue(product.getDescription() != null ? product.getDescription() : "");

                Cell priceCell = row.createCell(6);
                priceCell.setCellValue(product.getPrice() != null ? product.getPrice().doubleValue() : 0);

                Cell stockCell = row.createCell(7);
                stockCell.setCellValue(product.getStockQuantity() != null ? product.getStockQuantity() : 0);

                Cell minStockCell = row.createCell(8);
                minStockCell.setCellValue(product.getMinStockQuantity() != null ? product.getMinStockQuantity() : 5);

                if (product.getLocation() != null) {
                    row.createCell(9).setCellValue(product.getLocation().getCorridor() != null ? product.getLocation().getCorridor() : "");
                    row.createCell(10).setCellValue(product.getLocation().getShelf() != null ? product.getLocation().getShelf() : "");
                    row.createCell(11).setCellValue(product.getLocation().getDrawerBox() != null ? product.getLocation().getDrawerBox() : "");
                }
            }

            for (int i = 0; i < TEMPLATE_HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            workbook.write(outputStream);
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Erro ao exportar produtos", e);
        }
    }

    @Transactional
    public ImportResultDTO importarProdutos(InputStream inputStream) {
        List<String> erros = new ArrayList<>();
        int processadas = 0;
        int comErro = 0;

        try (Workbook workbook = WorkbookFactory.create(inputStream)) {
            Sheet sheet = workbook.getSheetAt(0);

            if (sheet.getPhysicalNumberOfRows() <= 1) {
                return ImportResultDTO.builder().sucesso(false)
                        .erros(List.of("A planilha esta vazia ou contem apenas o cabecalho."))
                        .linhasComErro(1).linhasProcessadas(0).build();
            }

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || isRowEmpty(row)) {
                    log.debug("Linha {} pulada: linha nula ou vazia", i + 1);
                    continue;
                }

                try {
                    String skuCode = getCellStringValue(row.getCell(0));
                    String partNumber = getCellStringValue(row.getCell(1));
                    String oem = getCellStringValue(row.getCell(2));
                    String codInter = getCellStringValue(row.getCell(3));
                    String name = getCellStringValue(row.getCell(4));
                    String description = getCellStringValue(row.getCell(5));
                    BigDecimal price = getCellBigDecimalValue(row.getCell(6));
                    Integer stockQuantity = getCellIntValue(row.getCell(7));
                    Integer minStockQuantity = getCellIntValue(row.getCell(8));
                    String corridor = getCellStringValue(row.getCell(9));
                    String shelf = getCellStringValue(row.getCell(10));
                    String drawerBox = getCellStringValue(row.getCell(11));

                    List<String> rowErrors = validateRow(i, skuCode, partNumber, oem, name, price, stockQuantity);
                    if (!rowErrors.isEmpty()) {
                        erros.addAll(rowErrors);
                        comErro++;
                        continue;
                    }

                    StorageLocation location = null;
                    if (corridor != null && !corridor.isBlank() && shelf != null && !shelf.isBlank()) {
                        location = new StorageLocation();
                        location.setCorridor(corridor);
                        location.setShelf(shelf);
                        location.setDrawerBox(drawerBox);
                        location = storageLocationRepository.save(location);
                    }

                    Optional<Product> existingProduct = productRepository.findBySkuCode(skuCode);
                    if (existingProduct.isPresent()) {
                        Product product = existingProduct.get();
                        product.setPartNumber(partNumber);
                        product.setOem(oem);
                        product.setCodInter(codInter);
                        product.setName(name);
                        product.setDescription(description);
                        product.setPrice(price);
                        product.setStockQuantity(stockQuantity);
                        if (minStockQuantity != null) product.setMinStockQuantity(minStockQuantity);
                        if (location != null) product.setLocation(location);

                        auditEventPublisher.publish(
                                "PRODUCT_UPDATED",
                                "Produto atualizado: " + product.getSkuCode() + " - " + product.getName(),
                                "SUCCESS",
                                null
                        );

                        productRepository.save(product);


                    } else {
                        Product product = new Product();
                        product.setSkuCode(skuCode);
                        product.setPartNumber(partNumber);
                        product.setOem(oem);
                        product.setCodInter(codInter);
                        product.setName(name);
                        product.setDescription(description);
                        product.setPrice(price);
                        product.setStockQuantity(stockQuantity);
                        product.setMinStockQuantity(minStockQuantity != null ? minStockQuantity : 5);
                        product.setActive(true);
                        if (location != null) product.setLocation(location);
                        auditEventPublisher.publish(
                                "PRODUCT_CREATED",
                                "Produto criado: " + product.getSkuCode() + " - " + product.getName(),
                                "SUCCESS",
                                null
                                );

                        productRepository.save(product);
                    }

                    processadas++;
                } catch (Exception e) {
                    erros.add("Linha " + (i + 1) + ": Erro inesperado - " + e.getMessage());
                    comErro++;
                }
            }

            return ImportResultDTO.builder()
                    .linhasProcessadas(processadas)
                    .linhasComErro(comErro)
                    .sucesso(comErro == 0)
                    .erros(erros)
                    .build();

        } catch (Exception e) {
            throw new RuntimeException("Erro ao processar planilha: " + e.getMessage(), e);
        }
    }

    @Transactional
    public ImportResultDTO importarInventario(InputStream inputStream) {
        List<String> erros = new ArrayList<>();
        int processadas = 0;
        int comErro = 0;

        try (Workbook workbook = WorkbookFactory.create(inputStream)) {
            Sheet sheet = workbook.getSheetAt(0);

            if (sheet.getPhysicalNumberOfRows() <= 1) {
                return ImportResultDTO.builder().sucesso(false)
                        .erros(List.of("A planilha esta vazia ou contem apenas o cabecalho."))
                        .linhasComErro(1).linhasProcessadas(0).build();
            }

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || isRowEmpty(row)) continue;

                try {
                    String skuCode = getCellStringValue(row.getCell(0));
                    Integer quantidadeContada = getCellIntValue(row.getCell(1));
                    String observacao = getCellStringValue(row.getCell(2));

                    if (skuCode == null || skuCode.isBlank()) {
                        erros.add("Linha " + (i + 1) + ": SKU e obrigatorio.");
                        comErro++;
                        continue;
                    }

                    if (quantidadeContada == null || quantidadeContada < 0) {
                        erros.add("Linha " + (i + 1) + ": Quantidade contada invalida.");
                        comErro++;
                        continue;
                    }

                    Optional<Product> productOpt = productRepository.findBySkuCode(skuCode);
                    if (productOpt.isEmpty()) {
                        erros.add("Linha " + (i + 1) + ": Produto com SKU '" + skuCode + "' nao encontrado.");
                        comErro++;
                        continue;
                    }

                    Product product = productOpt.get();
                    product.setStockQuantity(quantidadeContada);

                    auditEventPublisher.publish(
                            "PRODUCT_STOCK_UPDATED",
                            "Estoque atualizado para o produto: " + product.getSkuCode() + " - " + product.getName() + ". Quantidade contada: " + quantidadeContada,
                            "SUCCESS",
                            null
                    );

                    productRepository.save(product);
                    processadas++;

                } catch (Exception e) {
                    erros.add("Linha " + (i + 1) + ": Erro inesperado - " + e.getMessage());
                    comErro++;
                }
            }

            return ImportResultDTO.builder()
                    .linhasProcessadas(processadas)
                    .linhasComErro(comErro)
                    .sucesso(comErro == 0)
                    .erros(erros)
                    .build();

        } catch (Exception e) {
            throw new RuntimeException("Erro ao processar planilha de inventario: " + e.getMessage(), e);
        }
    }

    private List<String> validateRow(int rowNum, String skuCode, String partNumber, String oem, String name, BigDecimal price, Integer stockQuantity) {
        List<String> errors = new ArrayList<>();
        int excelRow = rowNum + 1;

        if (skuCode == null || skuCode.isBlank()) {
            errors.add("Linha " + excelRow + ": SKU e obrigatorio.");
        } else if (skuCode.length() > 32) {
            errors.add("Linha " + excelRow + ": SKU deve ter no maximo 32 caracteres.");
        }

        if (partNumber == null || partNumber.isBlank()) {
            errors.add("Linha " + excelRow + ": Part Number e obrigatorio.");
        }

        if (oem == null || oem.isBlank()) {
            errors.add("Linha " + excelRow + ": OEM e obrigatorio.");
        }

        if (name == null || name.isBlank()) {
            errors.add("Linha " + excelRow + ": Nome do produto e obrigatorio.");
        }

        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            errors.add("Linha " + excelRow + ": Preco invalido.");
        }

        if (stockQuantity == null || stockQuantity < 0) {
            errors.add("Linha " + excelRow + ": Quantidade de estoque invalida.");
        }

        return errors;
    }

    private String getCellStringValue(Cell cell) {
        if (cell == null) return null;
        DataFormatter formatter = new DataFormatter();
        String value = formatter.formatCellValue(cell);
        return (value != null && !value.isBlank()) ? value.trim() : null;
    }

    private Integer getCellIntValue(Cell cell) {
        if (cell == null) return null;
        try {
            if (cell.getCellType() == CellType.NUMERIC) {
                return (int) cell.getNumericCellValue();
            }
            String str = getCellStringValue(cell);
            if (str != null) return Integer.parseInt(str.trim());
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    private BigDecimal getCellBigDecimalValue(Cell cell) {
        if (cell == null) return null;
        try {
            if (cell.getCellType() == CellType.NUMERIC) {
                return BigDecimal.valueOf(cell.getNumericCellValue());
            }
            String str = getCellStringValue(cell);
            if (str != null) return new BigDecimal(str.trim().replace(",", "."));
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    private boolean isRowEmpty(Row row) {
        for (int c = 0; c < row.getLastCellNum(); c++) {
            Cell cell = row.getCell(c);
            if (cell != null && cell.getCellType() != CellType.BLANK) {
                String value = getCellStringValue(cell);
                if (value != null && !value.isBlank()) return false;
            }
        }
        return true;
    }
}
