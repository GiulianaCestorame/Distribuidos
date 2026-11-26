package com.grupo6.trabajodssd.backend.monitoring.dto;

import java.util.List;

public record Kpi5RubrosRestriccionesDto(
        List<RubroDemandaDto> demandaPorRubro,
        int totalOngsEvaluadasCloud,
        int ongsInhabilitadasCount,
        int ongsConRestriccionRiesgoCount,
        double tasaInhabilitacionPct,
        double tasaRestriccionTotalPct
) {}