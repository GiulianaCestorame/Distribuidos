package com.grupo6.trabajodssd.api.cloud.dto;

import jakarta.validation.constraints.NotNull;

public record LiberarRecursoItemDto(
        @NotNull Long recursoId,
        @NotNull Integer cantidad,
        boolean esConsumible
) {}
