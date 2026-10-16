package com.grupo6.trabajodssd.api.cloud.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "recursos_nacional")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecursoNacional {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "ong_id", referencedColumnName = "id")
    private OngNacional ong;

    @Column(name = "tipo_recurso", nullable = false)
    private String tipoRecurso; // e.g., "Paramédico", "Alimento"

    @Column(name = "cantidad_total", nullable = false)
    private Integer cantidadTotal;

    @Column(name = "cantidad_comprometida", nullable = false)
    private Integer cantidadComprometida = 0;

    @Column(name = "cantidad_disponible", nullable = false)
    private Integer cantidadDisponible;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private RecursoEstado estado = RecursoEstado.DISPONIBLE;
}