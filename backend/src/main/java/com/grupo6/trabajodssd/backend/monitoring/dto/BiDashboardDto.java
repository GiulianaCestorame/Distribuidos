package com.grupo6.trabajodssd.backend.monitoring.dto;

import java.util.List;

public record BiDashboardDto(
        String timestampConsulta,
        boolean modoHibridoActivo,
        boolean bonitaConectado,
        boolean cloudConectado,
        List<Kpi1GravedadDto> kpi1ResolucionPorGravedad,
        Kpi2ReaperturasDto kpi2ReaperturasConvocatoria,
        List<Kpi3OngRankingDto> kpi3RankingOngs,
        Kpi4CoberturaDto kpi4CoberturaEmergencias,
        Kpi5RubrosRestriccionesDto kpi5RubrosYRestricciones,
        Kpi6AdjudicacionDto kpi6TiempoAlertaAdjudicacion
) {}