package br.com.loghub.api.dto;

import br.com.loghub.api.entity.Sale;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class AuditEventDTO {

    private String eventID; // UUID gerado do evento

    private String topic; // Tópico do evento.

    private String typeEvent; // Tipo do evento. Ex: "USER_LOGIN", "PRODUCT_CREATED", "SALE_CREATED", "STOCK_CHANGED", etc;

    private String user; // Email ou login do usuario, ou "SISTEMA" para eventos do sistema ou quando o usuario não estiver autenticado;

    private String userID;

    private String data; // Json com os dados do evento;

    private String status; // "SUCESSO" ou "ERRO";

    private String messageError; // "null" se sucesso;

    private Long saleId;

    public void setSale (Sale sale) {
        this.saleId = sale.getId();
    }
}
