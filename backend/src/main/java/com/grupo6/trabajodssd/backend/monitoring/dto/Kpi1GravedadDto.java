package com.grupo6.trabajodssd.backend.monitoring.dto;

public record Kpi1GravedadDto(
        String gravedad,
        int totalCerradas,
        int enTermino,
        double tasaCumplimientoPct,
        double tiempoMedioHoras,
        int slaObjetivoHoras
) {}