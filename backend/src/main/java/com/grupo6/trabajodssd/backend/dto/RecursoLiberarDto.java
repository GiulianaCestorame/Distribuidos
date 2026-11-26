package com.grupo6.trabajodssd.backend.dto;

public record RecursoLiberarDto(
        Long recursoId,
        Integer cantidad,
        boolean esConsumible
) {}
