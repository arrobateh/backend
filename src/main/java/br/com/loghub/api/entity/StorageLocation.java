package br.com.loghub.api.entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
    @Table(name = "tb_storage_location")
public class StorageLocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "storage_location_id")
    private Long storageLocationId;

    @Column(name = "corridor", nullable = false)
    private String corridor;

    @Column(name = "shelf", nullable = false)
    private String shelf;

    @Column(name = "drawer_box")
    private String drawerBox;
}
