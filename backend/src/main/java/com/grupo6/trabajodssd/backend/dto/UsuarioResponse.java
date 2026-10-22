package com.grupo6.trabajodssd.backend.dto;

import com.grupo6.trabajodssd.backend.models.enums.Rol;

public record UsuarioResponse(Long id, String email, Rol rol) {
}
