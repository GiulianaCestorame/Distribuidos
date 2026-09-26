package com.grupo6.trabajodssd.backend.models;

import com.grupo6.trabajodssd.backend.models.enums.NivelGravedad;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class Emergencia {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private NivelGravedad nivelGravedad;

    @Column(nullable = false)
    private String zonaAfectada;

    @Column(nullable = false)
    private String descripcion;

    @Column(nullable = false)
    private String caseId;
}
