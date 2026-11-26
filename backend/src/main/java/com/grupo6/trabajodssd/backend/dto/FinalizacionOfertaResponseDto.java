package com.grupo6.trabajodssd.backend.dto;

import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.models.enums.OfertaEstado;

import java.time.LocalDateTime;

public record FinalizacionOfertaResponseDto(
        Long ofertaId,
        OfertaEstado estado,
        LocalDateTime fechaFinalizacion,
        Long emergenciaId,
        EstadoEmergencia emergenciaEstado,
        boolean emergenciaFinalizada,
        int recursosProcesados,
        String mensaje
) {}