package com.grupo6.trabajodssd.backend.models;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.grupo6.trabajodssd.backend.models.enums.OfertaEstado;
import com.grupo6.trabajodssd.backend.models.enums.EstadoParticipacion;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "ofertas")
public class Oferta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lote_id", nullable = false)
    @JsonBackReference
    private Lote lote;

    @Column(nullable = false)
    private String ongNombre;

    @Column(nullable = false)
    private String recursoOfrecido;

    @Column(nullable = false)
    private Integer cantidadOfrecida;

    @Column(length = 1000)
    private String observaciones;

    @Column(name = "ong_usuario")
    private String ongUsuario;

    @Column(name = "titular_finalizado", nullable = false)
    private Boolean titularFinalizado = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OfertaEstado estado = OfertaEstado.REGISTRADA;

    @Column(name = "recurso_nacional_id")
    private Long recursoNacionalId;

    @Column(name = "es_consumible")
    private Boolean esConsumible = false;

    @Column(name = "fecha_finalizacion")
    private LocalDateTime fechaFinalizacion;

    @Column(nullable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "nivel_competencia")
    private Integer nivelCompetencia;

    @Column(name = "nivel_riesgo")
    private String nivelRiesgo;

    @Column(name = "habilitada")
    private Boolean habilitada;

    @Column(name = "observaciones_validacion", length = 500)
    private String observacionesValidacion;

    @OneToMany(mappedBy = "oferta", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private List<OfertaParticipante> participantes = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (this.fechaCreacion == null) {
            this.fechaCreacion = LocalDateTime.now();
        }
        if (this.estado == null) {
            this.estado = OfertaEstado.REGISTRADA;
        }
        if (this.titularFinalizado == null) {
            this.titularFinalizado = false;
        }
    }

    public Oferta(Lote lote, String ongNombre, String recursoOfrecido, Integer cantidadOfrecida, String observaciones) {
        this.lote = lote;
        this.ongNombre = ongNombre;
        this.recursoOfrecido = recursoOfrecido;
        this.cantidadOfrecida = cantidadOfrecida;
        this.observaciones = observaciones;
        this.fechaCreacion = LocalDateTime.now();
    }

    public boolean esConsorcio() {
        return participantes != null && participantes.stream()
                .anyMatch(p -> p.getEstado() == EstadoParticipacion.ACEPTADA);
    }

    public int getCantidadTitular() {
        return this.cantidadOfrecida != null ? this.cantidadOfrecida : 0;
    }

    public int getCantidadParticipantesAceptados() {
        if (this.participantes == null) return 0;
        return this.participantes.stream()
                .filter(p -> p.getEstado() == EstadoParticipacion.ACEPTADA && p.getCantidadOfrecida() != null)
                .mapToInt(OfertaParticipante::getCantidadOfrecida)
                .sum();
    }

    public int getCantidadTotalConsorcio() {
        return getCantidadTitular() + getCantidadParticipantesAceptados();
    }
}