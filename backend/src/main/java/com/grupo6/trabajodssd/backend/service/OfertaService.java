package com.grupo6.trabajodssd.backend.service;

import com.grupo6.trabajodssd.backend.dto.OfertaRequestDto;
import com.grupo6.trabajodssd.backend.dto.OfertaResponseDto;
import com.grupo6.trabajodssd.backend.models.Lote;
import com.grupo6.trabajodssd.backend.models.Oferta;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.repositories.LoteRepository;
import com.grupo6.trabajodssd.backend.repositories.OfertaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

import com.grupo6.trabajodssd.backend.dto.OfertaActualizacionRequestDto;
import com.grupo6.trabajodssd.backend.dto.OfertaVersionResponseDto;
import com.grupo6.trabajodssd.backend.models.OfertaVersion;
import com.grupo6.trabajodssd.backend.repositories.OfertaVersionRepository;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class OfertaService {

    private final LoteRepository loteRepository;
    private final OfertaRepository ofertaRepository;
    private final EmergenciaService emergenciaService;
	private final OfertaVersionRepository ofertaVersionRepository;

    @Transactional
    public OfertaResponseDto registrarOferta(Long loteId, OfertaRequestDto dto) {
        Lote lote = loteRepository.findById(loteId)
                .orElseThrow(() -> new RuntimeException("Lote no encontrado con ID: " + loteId));

        if (lote.getEmergencia().getEstado() != EstadoEmergencia.CONVOCATORIA_ABIERTA) {
            throw new IllegalStateException("No se pueden registrar ofertas porque la convocatoria no se encuentra abierta. Estado actual: "
                    + lote.getEmergencia().getEstado());
        }

        Oferta oferta = new Oferta(lote, dto.getOngNombre(), dto.getRecursoOfrecido(), dto.getCantidadOfrecida(), dto.getObservaciones());
        Oferta guardada = ofertaRepository.save(oferta);

        int actualCubierto = lote.getCantidadCubierta() != null ? lote.getCantidadCubierta() : 0;
        lote.setCantidadCubierta(actualCubierto + dto.getCantidadOfrecida());
        loteRepository.save(lote);

        log.info("Oferta registrada exitosamente para el Lote ID {}. ONG: {}, Recurso: {}, Cantidad: {}",
                loteId, dto.getOngNombre(), dto.getRecursoOfrecido(), dto.getCantidadOfrecida());

        return emergenciaService.mapearOfertaADto(guardada);
    }

    @Transactional(readOnly = true)
    public List<OfertaResponseDto> obtenerOfertasPorLote(Long loteId) {
        return ofertaRepository.findByLoteId(loteId).stream()
                .map(emergenciaService::mapearOfertaADto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<OfertaResponseDto> obtenerTodas() {
        return ofertaRepository.findAll().stream()
                .map(emergenciaService::mapearOfertaADto)
                .collect(Collectors.toList());
    }
	
	@Transactional
	public OfertaResponseDto actualizarOferta(
			Long ofertaId,
			OfertaActualizacionRequestDto dto
	) {
		Oferta oferta = ofertaRepository.findById(ofertaId)
				.orElseThrow(() ->
						new IllegalArgumentException(
								"Oferta no encontrada con ID: " + ofertaId
						)
				);

		Lote lote = oferta.getLote();

		if (lote.getEmergencia().getEstado()
				!= EstadoEmergencia.CONVOCATORIA_ABIERTA) {
			throw new IllegalStateException(
					"No se puede modificar la oferta porque la convocatoria no está abierta."
			);
		}

		ofertaVersionRepository.save(
				OfertaVersion.builder()
						.oferta(oferta)
						.ongNombre(oferta.getOngNombre())
						.recursoOfrecido(oferta.getRecursoOfrecido())
						.cantidadOfrecida(oferta.getCantidadOfrecida())
						.observaciones(oferta.getObservaciones())
						.fechaModificacion(LocalDateTime.now())
						.build()
		);

		int cantidadAnterior = oferta.getCantidadOfrecida();
		int cantidadNueva = dto.cantidadOfrecida();

		int cantidadCubiertaActual = lote.getCantidadCubierta() != null
				? lote.getCantidadCubierta()
				: 0;

		lote.setCantidadCubierta(
				Math.max(
						0,
						cantidadCubiertaActual
								- cantidadAnterior
								+ cantidadNueva
				)
		);

		loteRepository.save(lote);

		oferta.setRecursoOfrecido(dto.recursoOfrecido().trim());
		oferta.setCantidadOfrecida(cantidadNueva);
		oferta.setObservaciones(
				dto.observaciones() != null
						? dto.observaciones().trim()
						: ""
		);

		Oferta actualizada = ofertaRepository.save(oferta);

		return emergenciaService.mapearOfertaADto(actualizada);
	}

	@Transactional(readOnly = true)
	public List<OfertaVersionResponseDto> obtenerHistorial(Long ofertaId) {
		if (!ofertaRepository.existsById(ofertaId)) {
			throw new IllegalArgumentException(
					"Oferta no encontrada con ID: " + ofertaId
			);
		}

		return ofertaVersionRepository
				.findByOferta_IdOrderByFechaModificacionDesc(ofertaId)
				.stream()
				.map(version -> new OfertaVersionResponseDto(
						version.getId(),
						version.getOferta().getId(),
						version.getOngNombre(),
						version.getRecursoOfrecido(),
						version.getCantidadOfrecida(),
						version.getObservaciones(),
						version.getFechaModificacion()
				))
				.toList();
	}
}
