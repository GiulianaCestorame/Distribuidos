package com.grupo6.trabajodssd.backend.monitoring.dto;

public record ActivityMetricBamDto(
        String nombreActividad,
        long instanciasCompletadas,
        double tiempoPromedioMinutos
) {}