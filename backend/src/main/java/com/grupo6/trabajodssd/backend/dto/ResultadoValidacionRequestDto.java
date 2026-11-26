package com.grupo6.trabajodssd.backend.dto;

import java.util.List;

public record ResultadoValidacionRequestDto(
        List<ResultadoValidacionOfertaDto> resultados
) {}