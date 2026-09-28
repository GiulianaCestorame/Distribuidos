package com.grupo6.trabajodssd.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OfertaResponseDto {
    private Long id;
    private Long loteId;
    private String ongNombre;
    private String recursoOfrecido;
    private Integer cantidadOfrecida;
    private String observaciones;
    private LocalDateTime fechaCreacion;
}
