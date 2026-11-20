package com.grupo6.trabajodssd.backend.dto;

import com.grupo6.trabajodssd.backend.models.enums.OfertaEstado;

import java.time.LocalDateTime;

public record FinalizarActividadResponseDto(
        Long ofertaId,
        OfertaEstado estado,
        LocalDateTime fechaFinalizacion,
        boolean liberacionNacional,
        String mensaje
) {}
