package com.grupo6.trabajodssd.backend.dto;

import java.util.List;

public record JwtResponse(
        String token,
        Long id,
        String usuario,
        String nombre,
        String email,
        String rol,
        List<String> roles
) {}