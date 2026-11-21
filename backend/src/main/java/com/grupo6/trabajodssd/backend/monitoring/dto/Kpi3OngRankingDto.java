package com.grupo6.trabajodssd.backend.monitoring.dto;

public record Kpi3OngRankingDto(
        int posicion,
        String ongNombre,
        long volumenRecursosAsignados,
        int cantidadOfertasAdjudicadas,
        double tiempoMedioRespuestaMinutos,
        double cumplimientoTiemposPct
) {}