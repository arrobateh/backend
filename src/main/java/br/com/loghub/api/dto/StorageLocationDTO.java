package br.com.loghub.api.dto;

import lombok.Data;

@Data
public class StorageLocationDTO {
    private String corridor;
    private String shelf;
    private String drawerBox;
}