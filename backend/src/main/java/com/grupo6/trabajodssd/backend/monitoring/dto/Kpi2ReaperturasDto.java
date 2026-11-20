package com.grupo6.trabajodssd.backend.monitoring.dto;

public record Kpi2ReaperturasDto(
        int totalEvaluadas,
        int sinReapertura,
        int conReapertura,
        double tasaReaperturaPct,
        double promedioReaperturasPorCasoAfectado
) {}