package com.grupo6.trabajodssd.api.cloud.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CrearRecursoRequest(
        Long ongId,
        String usernameResponsable,
        @NotBlank String tipoRecurso,
        @NotNull @Min(1) Integer cantidadTotal
) {}