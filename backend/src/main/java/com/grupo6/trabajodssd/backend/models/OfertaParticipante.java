package com.grupo6.trabajodssd.backend.models;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.grupo6.trabajodssd.backend.models.enums.EstadoParticipacion;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "oferta_participantes")
public class OfertaParticipante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "oferta_id", nullable = false)
    @JsonBackReference
    private Oferta oferta;

    @Column(name = "ong_usuario", nullable = false)
    private String ongUsuario;

    @Column(name = "ong_nombre", nullable = false)
    private String ongNombre;

    @Column(name = "recurso_ofrecido")
    private String recursoOfrecido;

    @Column(name = "cantidad_ofrecida")
    private Integer cantidadOfrecida = 0;

    @Column(name = "recurso_nacional_id")
    private Long recursoNacionalId;

    @Column(name = "es_consumible")
    private Boolean esConsumible = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoParticipacion estado = EstadoParticipacion.PENDIENTE;

    @Column(name = "fecha_invitacion", nullable = false)
    private LocalDateTime fechaInvitacion = LocalDateTime.now();

    public OfertaParticipante(Oferta oferta, String ongUsuario, String ongNombre) {
        this.oferta = oferta;
        this.ongUsuario = ongUsuario;
        this.ongNombre = ongNombre;
        this.estado = EstadoParticipacion.PENDIENTE;
        this.actividadFinalizada = false;
        this.fechaInvitacion = LocalDateTime.now();
    }
}
