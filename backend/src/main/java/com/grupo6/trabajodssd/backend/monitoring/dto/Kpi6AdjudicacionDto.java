package com.grupo6.trabajodssd.backend.monitoring.dto;

import java.util.List;

public record Kpi6AdjudicacionDto(
        double tiempoMedioGlobalHoras,
        List<Kpi6TendenciaPuntoDto> serieTemporal
) {}