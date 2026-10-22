package com.grupo6.trabajodssd.backend.models;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "lotes")
public class Lote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "emergencia_id", nullable = false)
    @JsonBackReference
    private Emergencia emergencia;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String categoria;

    @Column(nullable = false)
    private Integer cantidadRequerida;

    @Column(nullable = false)
    private String unidadMedida;

    @Column(nullable = false)
    private Integer cantidadCubierta = 0;

    @OneToMany(mappedBy = "lote", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private List<Oferta> ofertas = new ArrayList<>();

    public Lote(Emergencia emergencia, String nombre, String categoria, Integer cantidadRequerida, String unidadMedida) {
        this.emergencia = emergencia;
        this.nombre = nombre;
        this.categoria = categoria;
        this.cantidadRequerida = cantidadRequerida;
        this.unidadMedida = unidadMedida;
        this.cantidadCubierta = 0;
    }
}
