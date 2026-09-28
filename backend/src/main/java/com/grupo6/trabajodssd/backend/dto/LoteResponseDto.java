package com.grupo6.trabajodssd.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoteResponseDto {
    private Long id;
    private Long emergenciaId;
    private String nombre;
    private String categoria;
    private Integer cantidadRequerida;
    private String unidadMedida;
    private Integer cantidadCubierta;
    private List<OfertaResponseDto> ofertas;
}
