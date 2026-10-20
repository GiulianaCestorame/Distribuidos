package com.grupo6.trabajodssd.backend.dto;

import java.time.LocalDateTime;

public record OfertaVersionResponseDto(
        Long id,
        Long ofertaId,
        String ongNombre,
        String recursoOfrecido,
        Integer cantidadOfrecida,
        String observaciones,
        LocalDateTime fechaModificacion
) {}