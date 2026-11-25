package com.grupo6.trabajodssd.api.cloud.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record LiberarRecursosLoteRequestDto(
        @NotEmpty List<@Valid LiberarRecursoItemDto> recursos
) {}
