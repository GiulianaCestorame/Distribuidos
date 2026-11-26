package com.grupo6.trabajodssd.backend.monitoring.dto;

public record ActiveCaseBamDto(
        Long emergenciaId,
        String caseId,
        String zonaAfectada,
        String nivelGravedad,
        String estadoNegocio,
        String tareaActualBonita,
        String rolResponsable,
        long minutosEnEstadoActual,
        boolean alertaCuelloBotella,
        double porcentajeCoberturaActual
) {}