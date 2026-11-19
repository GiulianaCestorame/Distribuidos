package com.grupo6.trabajodssd.backend.monitoring.dto;

import java.time.LocalDate;

public record MonitoringFilterDto(
        LocalDate fechaDesde,
        LocalDate fechaHasta,
        String gravedad,
        String estado
) {
    public String cacheKey() {
        return String.format("BI_%s_%s_%s_%s",
                fechaDesde != null ? fechaDesde : "ALL",
                fechaHasta != null ? fechaHasta : "ALL",
                gravedad != null && !gravedad.isBlank() ? gravedad.toUpperCase() : "TODAS",
                estado != null && !estado.isBlank() ? estado.toUpperCase() : "TODOS");
    }
}