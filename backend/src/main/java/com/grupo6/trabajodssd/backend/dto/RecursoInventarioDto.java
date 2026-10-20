package com.grupo6.trabajodssd.backend.dto;

public record RecursoInventarioDto(
        Long id,
        Long ongId,
        String ongNombre,
        String tipoRecurso,
        Integer cantidadTotal,
        Integer cantidadComprometida,
        Integer cantidadDisponible,
        String estado
) {}