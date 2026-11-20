package com.grupo6.trabajodssd.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record OfertaActualizacionRequestDto(
        @NotBlank(message = "El detalle del recurso ofrecido es obligatorio")
        String recursoOfrecido,

        @NotNull(message = "La cantidad ofrecida es obligatoria")
        @Min(value = 1, message = "La cantidad ofrecida debe ser al menos 1")
        Integer cantidadOfrecida,

        String observaciones,

        Long recursoNacionalId,

        Boolean esConsumible
) {}
