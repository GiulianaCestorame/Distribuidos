package com.grupo6.trabajodssd.backend.monitoring.dto;

public record Kpi6TendenciaPuntoDto(
        String casoLabel,
        double tiempoRealHoras,
        double slaObjetivoHoras
) {}