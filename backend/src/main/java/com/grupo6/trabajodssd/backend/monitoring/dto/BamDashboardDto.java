package com.grupo6.trabajodssd.backend.monitoring.dto;

import java.time.LocalDateTime;
import java.util.List;

public record BamDashboardDto(
        LocalDateTime timestampConsulta,
        boolean bonitaConectado,
        String mensajeEstadoBonita,
        BamSummaryDto resumen,
        List<ActiveCaseBamDto> casosActivos,
        List<ActivityMetricBamDto> rendimientoActividadesActivas
) {}