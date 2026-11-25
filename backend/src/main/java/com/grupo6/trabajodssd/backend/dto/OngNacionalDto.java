package com.grupo6.trabajodssd.backend.dto;

public record OngNacionalDto(
        Long id,
        String cuit,
        String nombre,
        String nivelCertificacion,
        String estado,
        String usernameResponsable
) {}