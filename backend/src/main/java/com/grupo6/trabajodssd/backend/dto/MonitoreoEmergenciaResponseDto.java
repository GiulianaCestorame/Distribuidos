package com.grupo6.trabajodssd.backend.dto;

import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;

import java.util.List;

public record MonitoreoEmergenciaResponseDto(
        Long emergenciaId,
        String caseId,
        String zonaAfectada,
        EstadoEmergencia estadoEmergencia,
        int totalOfertasAdjudicadas,
        int ofertasFinalizadasCount,
        boolean ofertasFinalizadas,
        List<MonitoreoOfertaItemDto> detalleOfertas,
        List<RecursoLiberarDto> recursosALiberar
) {}
