package com.grupo6.trabajodssd.backend.service;

import com.grupo6.trabajodssd.backend.dto.EmergenciaDetalleDto;
import com.grupo6.trabajodssd.backend.dto.LoteResponseDto;
import com.grupo6.trabajodssd.backend.dto.OfertaResponseDto;
import com.grupo6.trabajodssd.backend.models.Emergencia;
import com.grupo6.trabajodssd.backend.models.Lote;
import com.grupo6.trabajodssd.backend.models.Oferta;
import com.grupo6.trabajodssd.backend.models.Usuario;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.models.enums.Rol;
import com.grupo6.trabajodssd.backend.repositories.EmergenciaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmergenciaService {

    private final EmergenciaRepository emergenciaRepository;
    private final AuthenticatedUserService authenticatedUserService;


    @Transactional(readOnly = true)
    public List<EmergenciaDetalleDto> obtenerTodas(Usuario usuario) {
        List<Emergencia> emergencias = switch (usuario.getRol()) {
            case CENTRO_COORDINADOR -> emergenciaRepository.findAll();
            case REPRESENTANTE_ONG -> emergenciaRepository.findAllByEstado(EstadoEmergencia.CONVOCATORIA_ABIERTA);
            case DIRECTIVO, OPERADOR_MUNICIPAL -> emergenciaRepository.findAllByUsuario_Id(usuario.getId());
        };
        return emergencias.stream()
                .map(emergencia -> mapearADetalleDto(emergencia, usuario))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public EmergenciaDetalleDto obtenerPorId(Long id, Usuario usuario) {
        Emergencia em = emergenciaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Emergencia no encontrada."));
        authenticatedUserService.requireEmergencyAccess(usuario, em);
        return mapearADetalleDto(em, usuario);
    }

    @Transactional(readOnly = true)
    public List<EmergenciaDetalleDto> obtenerConvocatoriasAbiertas(Usuario usuario) {
        return emergenciaRepository.findAllByEstado(EstadoEmergencia.CONVOCATORIA_ABIERTA).stream()
                .filter(emergencia -> usuario.getRol() == Rol.CENTRO_COORDINADOR
                        || usuario.getRol() == Rol.REPRESENTANTE_ONG
                        || (emergencia.getUsuario() != null
                        && usuario.getId().equals(emergencia.getUsuario().getId())))
                .map(emergencia -> mapearADetalleDto(emergencia, usuario))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public EmergenciaDetalleDto obtenerConsolidadoPorCaseId(String caseId) {
        Emergencia em = emergenciaRepository.findByCaseId(caseId)
                .orElseThrow(() -> new RuntimeException("Emergencia no encontrada con CaseId de Bonita: " + caseId));
        return mapearADetalleDto(em);
    }

    public EmergenciaDetalleDto mapearADetalleDto(Emergencia em) {
        return mapearADetalleDto(em, null);
    }

    public EmergenciaDetalleDto mapearADetalleDto(Emergencia em, Usuario usuario) {
        List<LoteResponseDto> lotesDto = new ArrayList<>();
        if (em.getLotes() != null) {
            lotesDto = em.getLotes().stream()
                    .map(lote -> mapearLoteADto(lote, usuario, em))
                    .collect(Collectors.toList());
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
        return mapearLoteADto(lote, null, lote.getEmergencia());
    }

    public LoteResponseDto mapearLoteADto(Lote lote, Usuario usuario) {
        return mapearLoteADto(lote, usuario, lote.getEmergencia());
    }

    private LoteResponseDto mapearLoteADto(Lote lote, Usuario usuario, Emergencia emergencia) {
        List<OfertaResponseDto> ofertasDto = new ArrayList<>();
        if (lote.getOfertas() != null) {
            ofertasDto = lote.getOfertas().stream()
                    .filter(oferta -> usuario == null
                            || usuario.getRol() == Rol.CENTRO_COORDINADOR
                            || (emergencia.getUsuario() != null
                            && usuario.getId().equals(emergencia.getUsuario().getId()))
                            || (oferta.getUsuario() != null
                            && usuario.getId().equals(oferta.getUsuario().getId())))
                    .map(this::mapearOfertaADto)
                    .collect(Collectors.toList());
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
        return OfertaResponseDto.builder()
                .id(oferta.getId())
                .loteId(oferta.getLote().getId())
                .ongNombre(oferta.getOngNombre())
                .recursoOfrecido(oferta.getRecursoOfrecido())
                .cantidadOfrecida(oferta.getCantidadOfrecida())
                .observaciones(oferta.getObservaciones())
                .fechaCreacion(oferta.getFechaCreacion())
                .build();
    }
}
