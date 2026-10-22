package com.grupo6.trabajodssd.api.cloud.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ValidarOfertaRequest {
    private Long ongId;
    private Long loteId;
    private String tipoRecurso;
    private Integer cantidad;
}