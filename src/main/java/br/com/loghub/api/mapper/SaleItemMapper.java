package br.com.loghub.api.mapper;

import br.com.loghub.api.dto.SaleItemRequestDTO;
import br.com.loghub.api.dto.SaleItemResponseDTO;
import br.com.loghub.api.entity.SaleItem;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;


@Component
public class SaleItemMapper {

    public SaleItem toEntity(SaleItemRequestDTO dto) {
        if (dto == null) {
            return null;
        }

        return SaleItem.builder()
                .quantity(dto.getQuantity())
                .discount(dto.getDiscount() != null ? dto.getDiscount() : BigDecimal.ZERO)
                .build();
    }
   
    public SaleItemResponseDTO toResponseDTO(SaleItem item) {
        if (item == null) {
            return null;
        }

        String productName = null;
        Long productId = null;
        if (item.getProduct() != null) {
            productName = item.getProduct().getName();
            productId = item.getProduct().getId();
        }

        return SaleItemResponseDTO.builder()
                .id(item.getId())
                .productId(productId)
                .productName(productName)
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .discount(item.getDiscount())
                .subtotal(item.getSubtotal())
                .build();
    }

    public List<SaleItem> toEntityList(List<SaleItemRequestDTO> dtos) {
        if (dtos == null) {
            return null;
        }
        return dtos.stream()
                .map(this::toEntity)
                .collect(Collectors.toList());
    }

   public List<SaleItemResponseDTO> toResponseDTOList(List<SaleItem> items) {
        if (items == null) {
            return null;
        }
        return items.stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }
}
