package com.grupo6.trabajodssd.backend.dto;

import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.models.enums.OfertaEstado;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OfertaResponseDto {
    private Long id;
    private Long loteId;
    private String ongUsuario;
    private String ongNombre;
    private String recursoOfrecido;
    private Integer cantidadOfrecida;
    private String observaciones;
    private LocalDateTime fechaCreacion;
    private OfertaEstado estado;
    private Long recursoNacionalId;
    private Boolean esConsumible;
    private LocalDateTime fechaFinalizacion;
    private boolean esConsorcio;
    private List<OfertaParticipanteResponseDto> participantes;
    private Integer nivelCompetencia;
    private String nivelRiesgo;
    private Boolean habilitada;
    private String observacionesValidacion;
    private String tipoLote;
    private String nivelHabilitacion;
    private String loteNombre;
    private String unidadMedida;
    private Long emergenciaId;
    private String zonaAfectada;
    private EstadoEmergencia emergenciaEstado;
    private Integer cantidadTitular;
    private String detalleRecursosConsorcio;
}