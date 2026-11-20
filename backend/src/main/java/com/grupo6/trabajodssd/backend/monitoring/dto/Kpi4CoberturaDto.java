package com.grupo6.trabajodssd.backend.monitoring.dto;

public record Kpi4CoberturaDto(
        int totalCerradas,
        int coberturaTotalCount,
        int coberturaParcialCount,
        double coberturaTotalPct,
        double coberturaParcialPct,
        double porcentajeCoberturaPromedioGlobal
) {}