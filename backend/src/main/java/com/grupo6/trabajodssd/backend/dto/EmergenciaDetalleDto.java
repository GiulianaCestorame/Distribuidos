package com.grupo6.trabajodssd.backend.dto;

import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.models.enums.NivelGravedad;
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
public class EmergenciaDetalleDto {
    private Long id;
    private NivelGravedad nivelGravedad;
    private String zonaAfectada;
    private String descripcion;
    private String caseId;
    private EstadoEmergencia estado;
    private LocalDateTime fechaCreacion;
    private List<LoteResponseDto> lotes;
}
