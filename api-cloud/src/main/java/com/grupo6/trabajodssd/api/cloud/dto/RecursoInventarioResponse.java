package com.grupo6.trabajodssd.api.cloud.dto;

import com.grupo6.trabajodssd.api.cloud.model.RecursoEstado;

public record RecursoInventarioResponse(
        Long id,
        Long ongId,
        String ongNombre,
        String tipoRecurso,
        Integer cantidadTotal,
        Integer cantidadComprometida,
        Integer cantidadDisponible,
        RecursoEstado estado
) {}