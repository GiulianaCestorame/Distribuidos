package com.grupo6.trabajodssd.backend.dto;

import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.models.enums.EstadoParticipacion;

import java.time.LocalDateTime;

public record OfertaParticipanteResponseDto(
        Long id,
        Long ofertaId,
        Long loteId,
        String loteNombre,
        String loteUnidadMedida,
        Long emergenciaId,
        String emergenciaZona,
        EstadoEmergencia emergenciaEstado,
        String ongTitularUsuario,
        String ongTitularNombre,
        String ofertaRecursoPrincipal,
        Integer ofertaCantidadTotal,
        String ongUsuario,
        String ongNombre,
        String recursoOfrecido,
        Integer cantidadOfrecida,
        Long recursoNacionalId,
        Boolean esConsumible,
        EstadoParticipacion estado,
        LocalDateTime fechaInvitacion
) {}