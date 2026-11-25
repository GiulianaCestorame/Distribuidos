package com.grupo6.trabajodssd.backend.dto;

import java.time.LocalDateTime;

public record MonitoreoOfertaItemDto(
        Long ofertaId,
        String loteNombre,
        String ongResponsable,
        String recursoOfrecido,
        Integer cantidadOfrecida,
        String estadoActividad,
        LocalDateTime fechaFinalizacion
) {}
