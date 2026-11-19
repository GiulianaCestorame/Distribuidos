package com.grupo6.trabajodssd.backend.monitoring.dto;

public record BamSummaryDto(
        int emergenciasActivas,
        int tareasPendientes,
        int cuellosDeBotella,
        double tiempoMedioActividadActivaMinutos
) {}