package com.grupo6.trabajodssd.backend.dto;

public record ResultadoValidacionOfertaDto(
        Long ofertaId,
        Integer nivelCompetencia,
        String nivelRiesgo,
        Boolean habilitada,
        String observaciones
) {}