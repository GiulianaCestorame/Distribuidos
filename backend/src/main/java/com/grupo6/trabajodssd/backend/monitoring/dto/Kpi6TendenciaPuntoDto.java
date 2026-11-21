package com.grupo6.trabajodssd.backend.monitoring.dto;

public record Kpi6TendenciaPuntoDto(
        String periodo,
        double tiempoMedioHoras,
        int casos
) {}