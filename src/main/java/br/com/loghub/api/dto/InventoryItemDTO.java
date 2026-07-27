package br.com.loghub.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InventoryItemDTO {
    private String skuCode;
    private Integer quantidadeContada;
    private String observacao;
}
