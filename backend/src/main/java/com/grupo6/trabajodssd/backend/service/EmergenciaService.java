package com.grupo6.trabajodssd.backend.service;

import com.grupo6.trabajodssd.backend.dto.EmergenciaDetalleDto;
import com.grupo6.trabajodssd.backend.dto.LoteResponseDto;
import com.grupo6.trabajodssd.backend.dto.OfertaResponseDto;
import com.grupo6.trabajodssd.backend.models.Emergencia;
import com.grupo6.trabajodssd.backend.models.Lote;
import com.grupo6.trabajodssd.backend.models.Oferta;
import com.grupo6.trabajodssd.backend.models.OfertaParticipante;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.repositories.EmergenciaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmergenciaService {

    private final EmergenciaRepository emergenciaRepository;


    @Transactional(readOnly = true)
    public List<EmergenciaDetalleDto> obtenerTodas() {
        return emergenciaRepository.findAll().stream()
                .map(this::mapearADetalleDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public EmergenciaDetalleDto obtenerPorId(Long id) {
        Emergencia em = emergenciaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Emergencia no encontrada con ID: " + id));
        return mapearADetalleDto(em);
    }

    @Transactional(readOnly = true)
    public List<EmergenciaDetalleDto> obtenerConvocatoriasAbiertas() {
        return emergenciaRepository.findAllByEstado(EstadoEmergencia.CONVOCATORIA_ABIERTA).stream()
                .map(this::mapearADetalleDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public EmergenciaDetalleDto obtenerConsolidadoPorCaseId(String caseId) {
        Emergencia em = emergenciaRepository.findByCaseId(caseId)
                .orElseThrow(() -> new RuntimeException("Emergencia no encontrada con CaseId de Bonita: " + caseId));
        return mapearADetalleDto(em);
    }

    public EmergenciaDetalleDto mapearADetalleDto(Emergencia em) {
        List<LoteResponseDto> lotesDto = new ArrayList<>();
        if (em.getLotes() != null) {
            lotesDto = em.getLotes().stream().map(this::mapearLoteADto).collect(Collectors.toList());
        }

        return EmergenciaDetalleDto.builder()
                .id(em.getId())
                .nivelGravedad(em.getNivelGravedad())
                .zonaAfectada(em.getZonaAfectada())
                .descripcion(em.getDescripcion())
                .caseId(em.getCaseId())
                .estado(em.getEstado())
                .fechaCreacion(em.getFechaCreacion())
                .lotes(lotesDto)
                .build();
    }

    public LoteResponseDto mapearLoteADto(Lote lote) {
        List<OfertaResponseDto> ofertasDto = new ArrayList<>();
        if (lote.getOfertas() != null) {
            ofertasDto = lote.getOfertas().stream().map(this::mapearOfertaADto).collect(Collectors.toList());
        }

        return LoteResponseDto.builder()
                .id(lote.getId())
                .emergenciaId(lote.getEmergencia().getId())
                .nombre(lote.getNombre())
                .categoria(lote.getCategoria())
                .cantidadRequerida(lote.getCantidadRequerida())
                .unidadMedida(lote.getUnidadMedida())
                .cantidadCubierta(lote.getCantidadCubierta())
                .ofertas(ofertasDto)
                .build();
    }

    public OfertaResponseDto mapearOfertaADto(Oferta oferta) {
        String ongNombre = oferta.getOngNombre();
        if (oferta.esConsorcio()) {
            List<String> nombres = new java.util.ArrayList<>();
            nombres.add(oferta.getOngNombre());
            for (OfertaParticipante p : oferta.getParticipantes()) {
                if (p.getEstado() == com.grupo6.trabajodssd.backend.models.enums.EstadoParticipacion.ACEPTADA) {
                    nombres.add(p.getOngNombre());
                }
            }
            ongNombre = String.join(" + ", nombres) + " (Consorcio)";
        }

        return OfertaResponseDto.builder()
                .id(oferta.getId())
                .loteId(oferta.getLote().getId())
                .ongNombre(ongNombre)
                .recursoOfrecido(oferta.getRecursoOfrecido())
                .cantidadOfrecida(oferta.getCantidadOfrecida())
                .observaciones(oferta.getObservaciones())
                .fechaCreacion(oferta.getFechaCreacion())
                .estado(oferta.getEstado())
                .recursoNacionalId(oferta.getRecursoNacionalId())
                .fechaFinalizacion(oferta.getFechaFinalizacion())
                .build();
    }
}
