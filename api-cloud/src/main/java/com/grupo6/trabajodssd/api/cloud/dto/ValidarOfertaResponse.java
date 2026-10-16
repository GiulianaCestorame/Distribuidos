package com.grupo6.trabajodssd.api.cloud.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class ValidarOfertaResponse {
    private Long recursoId;
    private String tipoRecurso;
    private Integer nivelCompetencia; // Ej: 1 (Lote Principal), 2 (Apoyo Secundario)
    private String nivelRiesgo;       // Ej: "BAJO", "MEDIO", "ALTO"
    private boolean habilitada;
    private String observaciones;
}