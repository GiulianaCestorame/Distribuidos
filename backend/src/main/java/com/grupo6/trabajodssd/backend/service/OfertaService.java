package com.grupo6.trabajodssd.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grupo6.trabajodssd.backend.dto.FinalizarActividadResponseDto;
import com.grupo6.trabajodssd.backend.dto.OfertaRequestDto;
import com.grupo6.trabajodssd.backend.dto.OfertaResponseDto;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.models.Lote;
import com.grupo6.trabajodssd.backend.models.Oferta;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.models.enums.OfertaEstado;
import com.grupo6.trabajodssd.backend.repositories.LoteRepository;
import com.grupo6.trabajodssd.backend.repositories.OfertaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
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
    private final BonitaService bonitaService;
    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional
    public OfertaResponseDto registrarOferta(Long loteId, OfertaRequestDto dto, String ongUsuario) {
		if (ongUsuario == null || ongUsuario.isBlank()) {
    		throw new IllegalStateException("Se requiere iniciar sesión con una cuenta de ONG para registrar ofertas.");
		}

        Lote lote = loteRepository.findById(loteId)
                .orElseThrow(() -> new RuntimeException("Lote no encontrado con ID: " + loteId));

        if (lote.getEmergencia().getEstado() != EstadoEmergencia.CONVOCATORIA_ABIERTA) {
            throw new IllegalStateException("No se pueden registrar ofertas porque la convocatoria no se encuentra abierta. Estado actual: "
                    + lote.getEmergencia().getEstado());
        }

        Oferta oferta = new Oferta(lote, dto.getOngNombre(), dto.getRecursoOfrecido(), dto.getCantidadOfrecida(), dto.getObservaciones());
        oferta.setOngUsuario(ongUsuario);
        oferta.setEstado(OfertaEstado.REGISTRADA);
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

    @Transactional(readOnly = true)
    public List<OfertaResponseDto> obtenerOfertasPorUsuario(String ongUsuario) {
        return ofertaRepository.findByOngUsuarioOrderByFechaCreacionDesc(ongUsuario).stream()
                .map(emergenciaService::mapearOfertaADto)
                .collect(Collectors.toList());
    }

	@Transactional
	public OfertaResponseDto actualizarOferta(
			Long ofertaId,
			OfertaActualizacionRequestDto dto,
			String ongUsuario
	) {
		Oferta oferta = ofertaRepository.findById(ofertaId)
				.orElseThrow(() ->
						new IllegalArgumentException(
								"Oferta no encontrada con ID: " + ofertaId
						)
				);

		validarPropietario(oferta, ongUsuario);

		if (oferta.getEstado() == OfertaEstado.FINALIZADA) {
			throw new IllegalStateException(
					"No se puede modificar una oferta que ya fue finalizada."
			);
		}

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

	@Transactional
	public FinalizarActividadResponseDto finalizarOferta(Long ofertaId, String authHeader) {
		String token = authHeader.replace("Bearer ", "");
		String username = jwtUtil.extractUsername(token);

		Oferta oferta = ofertaRepository.findById(ofertaId)
				.orElseThrow(() ->
						new IllegalArgumentException(
								"Oferta no encontrada con ID: " + ofertaId
						)
				);

		validarPropietario(oferta, username);

		if (oferta.getEstado() == OfertaEstado.FINALIZADA) {
			throw new IllegalStateException(
					"La actividad ya se encuentra finalizada."
			);
		}

		boolean tieneRecursoNacional = oferta.getRecursoNacionalId() != null;

		oferta.setEstado(OfertaEstado.FINALIZADA);
		oferta.setFechaFinalizacion(LocalDateTime.now());
		ofertaRepository.save(oferta);

		try {
			String password = jwtUtil.extractPassword(token);
			String caseId = oferta.getLote().getEmergencia().getCaseId();

			String jsonRecursos = "[]";
			if (tieneRecursoNacional) {
				Map<String, Object> item = new java.util.LinkedHashMap<>();
				item.put("recursoId", oferta.getRecursoNacionalId());
				item.put("cantidad", oferta.getCantidadOfrecida());
				item.put("esConsumible", Boolean.TRUE.equals(oferta.getEsConsumible()));
				jsonRecursos = objectMapper.writeValueAsString(List.of(item));
			}

			bonitaService.actualizarVariableYCompletarTarea(
					username,
					password,
					caseId,
					"recursosALiberarJson",
					jsonRecursos,
					"Marcar Actividades como Finalizadas"
			);
		} catch (Exception e) {
			throw new IllegalStateException(
					"No se pudo avanzar el caso en Bonita BPM: " + e.getMessage()
			);
		}

		String mensaje = tieneRecursoNacional
				? "Actividad finalizada. Se notificó a Bonita para liberar los recursos en el Sistema Nacional."
				: "Actividad finalizada. No había recursos nacionales comprometidos para liberar.";

		return new FinalizarActividadResponseDto(
				oferta.getId(),
				oferta.getEstado(),
				oferta.getFechaFinalizacion(),
				tieneRecursoNacional,
				mensaje
		);
	}

	private void validarPropietario(Oferta oferta, String ongUsuario) {
        if (ongUsuario == null || oferta.getOngUsuario() == null || !oferta.getOngUsuario().equals(ongUsuario)) {
            throw new IllegalStateException("No tenés permisos para operar sobre esta oferta.");
        }
	}
}
