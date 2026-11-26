package com.grupo6.trabajodssd.backend.models;

import com.grupo6.trabajodssd.backend.models.enums.Rol;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String usuario;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String contra;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Rol rol;
}