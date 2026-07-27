package br.com.loghub.api.mapper;

import br.com.loghub.api.dto.SaleItemResponseDTO;
import br.com.loghub.api.dto.SaleRequestDTO;
import br.com.loghub.api.dto.SaleResponseDTO;
import br.com.loghub.api.entity.Sale;
import br.com.loghub.api.enums.SaleStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class SaleMapper {

    private final SaleItemMapper saleItemMapper;

   public SaleMapper(SaleItemMapper saleItemMapper) {
        this.saleItemMapper = saleItemMapper;
    }

    public Sale toEntity(SaleRequestDTO dto) {
        if (dto == null) {
            return null;
        }

        return Sale.builder()
                .paymentMethod(dto.getPaymentMethod())
                .totalDiscount(dto.getTotalDiscount() != null ? dto.getTotalDiscount() : BigDecimal.ZERO)
                .observation(dto.getObservation())
                .status(SaleStatus.PENDING)
                .build();
    }

    public SaleResponseDTO toResponseDTO(Sale sale) {
        if (sale == null) {
            return null;
        }

        List<SaleItemResponseDTO> itemsDTO = null;
        if (sale.getItems() != null) {
            itemsDTO = sale.getItems().stream()
                    .map(saleItemMapper::toResponseDTO)
                    .collect(Collectors.toList());
        }

        return SaleResponseDTO.builder()
                .id(sale.getId())
                .saleDate(sale.getSaleDate())
                .totalValue(sale.getTotalValue())
                .totalDiscount(sale.getTotalDiscount())
                .finalValue(sale.getFinalValue())
                .status(sale.getStatus())
                .paymentMethod(sale.getPaymentMethod())
                .observation(sale.getObservation())
                .userName((sale.getUser()) != null ? sale.getUser().getFirstName() : null)
                .userId((sale.getUser()) != null ? sale.getUser().getId() : null)
                .items(itemsDTO)
                .build();
    }

    public List<SaleResponseDTO> toResponseDTOList(List<Sale> sales) {
        if (sales == null) {
            return null;
        }
        return sales.stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }
}
