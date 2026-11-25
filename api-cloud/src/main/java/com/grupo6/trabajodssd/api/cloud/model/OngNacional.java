package com.grupo6.trabajodssd.api.cloud.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "ongs_nacional")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OngNacional {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cuit", nullable = false, unique = true)
    private String cuit;

    @Column(name = "username_responsable", unique = true) 
    private String usernameResponsable;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    @Column(name = "nivel_certificacion")
    private String nivelCertificacion; // e.g., "LOCAL", "REGIONAL", "NACIONAL"

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private EstadoOng estado;
}