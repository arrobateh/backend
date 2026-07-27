package br.com.loghub.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImportResultDTO {
    private int linhasProcessadas;
    private int linhasComErro;
    private boolean sucesso;
    @Builder.Default
    private List<String> erros = new ArrayList<>();
}
