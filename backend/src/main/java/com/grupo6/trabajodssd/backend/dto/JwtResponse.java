package com.grupo6.trabajodssd.backend.dto;

import java.util.List;

public record JwtResponse(
        String token,
        String username,
        List<String> roles
) {
    public JwtResponse(String token) {
        this(token, null, List.of());
    }
}