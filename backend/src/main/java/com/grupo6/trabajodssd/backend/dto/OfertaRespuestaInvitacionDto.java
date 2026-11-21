package com.grupo6.trabajodssd.backend.dto;

public record OfertaRespuestaInvitacionDto(
        boolean aceptada,
        String recursoOfrecido,
        Integer cantidadOfrecida,
        Long recursoNacionalId,
        Boolean esConsumible
) {}
