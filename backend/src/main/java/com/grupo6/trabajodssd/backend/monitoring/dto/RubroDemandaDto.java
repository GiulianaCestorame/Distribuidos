package com.grupo6.trabajodssd.backend.monitoring.dto;

public record RubroDemandaDto(
        String categoria,
        long cantidadTotalRequerida,
        int cantidadLotes
) {}