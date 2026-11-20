package com.grupo6.trabajodssd.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grupo6.trabajodssd.backend.dto.FinalizarActividadResponseDto;
import com.grupo6.trabajodssd.backend.dto.OfertaInvitacionRequestDto;
import com.grupo6.trabajodssd.backend.dto.OfertaActualizacionRequestDto;
import com.grupo6.trabajodssd.backend.dto.OfertaRequestDto;
import com.grupo6.trabajodssd.backend.dto.OfertaRespuestaInvitacionDto;
import com.grupo6.trabajodssd.backend.dto.OfertaResponseDto;
import com.grupo6.trabajodssd.backend.dto.OfertaVersionResponseDto;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.models.Lote;
import com.grupo6.trabajodssd.backend.models.Oferta;
import com.grupo6.trabajodssd.backend.models.OfertaParticipante;
import com.grupo6.trabajodssd.backend.models.OfertaVersion;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.models.enums.EstadoParticipacion;
import com.grupo6.trabajodssd.backend.models.enums.OfertaEstado;
import com.grupo6.trabajodssd.backend.repositories.LoteRepository;
import com.grupo6.trabajodssd.backend.repositories.OfertaParticipanteRepository;
import com.grupo6.trabajodssd.backend.repositories.OfertaRepository;
import com.grupo6.trabajodssd.backend.repositories.OfertaVersionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OfertaService {

    private final LoteRepository loteRepository;
    private final OfertaRepository ofertaRepository;
    private final OfertaParticipanteRepository ofertaParticipanteRepository;
    private final EmergenciaService emergenciaService;
    private final OfertaVersionRepository ofertaVersionRepository;
    private final BonitaService bonitaService;
    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    @Transactional
    public OfertaResponseDto registrarOferta(Long loteId, OfertaRequestDto dto, String ongUsuario) {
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
        return ofertaRepository.findOfertasInvolucradas(ongUsuario).stream()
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

        boolean esTitular = oferta.getOngUsuario() != null && oferta.getOngUsuario().equals(ongUsuario);
        boolean esParticipanteAceptado = oferta.getParticipantes().stream()
                .anyMatch(p -> p.getOngUsuario().equals(ongUsuario)
                        && p.getEstado() == EstadoParticipacion.ACEPTADA);

        if (!esTitular && !esParticipanteAceptado) {
            throw new IllegalStateException(
                    "No tenés permisos para editar esta oferta."
            );
        }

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

        if (esTitular) {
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

            if (dto.recursoNacionalId() != null) {
                oferta.setRecursoNacionalId(dto.recursoNacionalId());
            }
            if (dto.esConsumible() != null) {
                oferta.setEsConsumible(dto.esConsumible());
            }

            Oferta actualizada = ofertaRepository.save(oferta);
            return emergenciaService.mapearOfertaADto(actualizada);
        } else {
            OfertaParticipante participante = buscarParticipanteAceptado(oferta, ongUsuario);

            int cantidadAnterior = participante.getCantidadOfrecida() != null
                    ? participante.getCantidadOfrecida()
                    : 0;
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

            participante.setRecursoOfrecido(dto.recursoOfrecido().trim());
            participante.setCantidadOfrecida(cantidadNueva);
            participante.setObservaciones(
                    dto.observaciones() != null
                            ? dto.observaciones().trim()
                            : ""
            );
            if (dto.recursoNacionalId() != null) {
                participante.setRecursoNacionalId(dto.recursoNacionalId());
            }
            if (dto.esConsumible() != null) {
                participante.setEsConsumible(dto.esConsumible());
            }

            OfertaParticipante actualizado = ofertaParticipanteRepository.save(participante);
            return emergenciaService.mapearOfertaADto(actualizado.getOferta());
        }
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

        if (oferta.getOngUsuario() == null || !oferta.getOngUsuario().equals(username)) {
            throw new IllegalStateException(
                    "Solo el titular (creador original) de la oferta puede finalizarla."
            );
        }

        if (oferta.getEstado() == OfertaEstado.FINALIZADA) {
            throw new IllegalStateException(
                    "La actividad ya se encuentra finalizada."
            );
        }

        oferta.setTitularFinalizado(true);
        oferta.setEstado(OfertaEstado.FINALIZADA);
        oferta.setFechaFinalizacion(LocalDateTime.now());
        ofertaRepository.save(oferta);

        boolean tieneRecursoNacional = tieneRecursoNacional(oferta);

        try {
            String password = jwtUtil.extractPassword(token);
            String caseId = oferta.getLote().getEmergencia().getCaseId();

            String jsonRecursos = armarJsonRecursosALiberar(oferta);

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

    @Transactional
    public OfertaParticipante invitarOferta(Long ofertaId, String authHeader, OfertaInvitacionRequestDto dto) {
        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtil.extractUsername(token);

        Oferta oferta = ofertaRepository.findById(ofertaId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Oferta no encontrada con ID: " + ofertaId)
                );

        validarTitular(oferta, username);

        if (oferta.getEstado() != OfertaEstado.REGISTRADA) {
            throw new IllegalStateException("Solo se pueden invitar participantes a ofertas en estado REGISTRADA.");
        }

        Lote lote = oferta.getLote();
        if (lote.getEmergencia().getEstado() != EstadoEmergencia.CONVOCATORIA_ABIERTA) {
            throw new IllegalStateException("No se pueden invitar participantes porque la convocatoria no está abierta.");
        }

        if (dto.ongUsuario() != null && dto.ongUsuario().equals(oferta.getOngUsuario())) {
            throw new IllegalArgumentException("No podés invitarte a vos misma como participante.");
        }

        boolean yaInvitado = oferta.getParticipantes().stream()
                .anyMatch(p -> p.getOngUsuario().equals(dto.ongUsuario()));
        if (yaInvitado) {
            throw new IllegalStateException("Ya existe una invitación pendiente para este usuario.");
        }

        OfertaParticipante participante = new OfertaParticipante(oferta, dto.ongUsuario(), dto.ongNombre());
        OfertaParticipante guardada = ofertaParticipanteRepository.save(participante);

        log.info("ONG {} invitó a {} a la oferta {}", username, dto.ongUsuario(), ofertaId);

        return guardada;
    }

    @Transactional(readOnly = true)
    public List<OfertaParticipante> misInvitacionesPendientes(String ongUsuario) {
        return ofertaParticipanteRepository.findMisInvitacionesPendientes(ongUsuario);
    }

    @Transactional
    public OfertaParticipante responderInvitacion(Long participanteId, String authHeader, OfertaRespuestaInvitacionDto dto) {
        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtil.extractUsername(token);

        OfertaParticipante participante = ofertaParticipanteRepository.findById(participanteId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Invitación no encontrada con ID: " + participanteId)
                );

        if (!participante.getOngUsuario().equals(username)) {
            throw new IllegalStateException("No tenés permisos para responder esta invitación.");
        }

        if (participante.getEstado() != EstadoParticipacion.PENDIENTE) {
            throw new IllegalStateException("Esta invitación ya fue respondida previamente.");
        }

        if (!dto.aceptada()) {
            participante.setEstado(EstadoParticipacion.RECHAZADA);
            log.info("ONG {} rechazó la invitación a la oferta {}", username, participante.getOferta().getId());
            return ofertaParticipanteRepository.save(participante);
        }

        participante.setEstado(EstadoParticipacion.ACEPTADA);
        participante.setRecursoOfrecido(dto.recursoOfrecido());
        participante.setCantidadOfrecida(dto.cantidadOfrecida());
        participante.setRecursoNacionalId(dto.recursoNacionalId());
        participante.setEsConsumible(dto.esConsumible());

        Oferta oferta = participante.getOferta();
        Lote lote = oferta.getLote();

        if (lote.getEmergencia().getEstado() != EstadoEmergencia.CONVOCATORIA_ABIERTA) {
            throw new IllegalStateException("No se pueden aceptar invitaciones porque la convocatoria no está abierta.");
        }

        oferta.setCantidadOfrecida(oferta.getCantidadOfrecida() + dto.cantidadOfrecida());

        int cantidadCubiertaActual = lote.getCantidadCubierta() != null ? lote.getCantidadCubierta() : 0;
        lote.setCantidadCubierta(cantidadCubiertaActual + dto.cantidadOfrecida());
        loteRepository.save(lote);

        ofertaRepository.save(oferta);

        log.info("ONG {} aceptó la invitación a la oferta {}. Recurso: {}, Cantidad: {}",
                username, oferta.getId(), dto.recursoOfrecido(), dto.cantidadOfrecida());

        return ofertaParticipanteRepository.save(participante);
    }

    private void validarTitular(Oferta oferta, String ongUsuario) {
        if (oferta.getOngUsuario() == null || !oferta.getOngUsuario().equals(ongUsuario)) {
            throw new IllegalStateException("Solo la ONG creadora de la oferta puede realizar esta operación.");
        }
    }

    private OfertaParticipante buscarParticipanteAceptado(Oferta oferta, String username) {
        return oferta.getParticipantes().stream()
                .filter(p -> p.getOngUsuario().equals(username)
                        && p.getEstado() == EstadoParticipacion.ACEPTADA)
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException("No se encontró tu participación aceptada en esta oferta.")
                );
    }

    private boolean tieneRecursoNacional(Oferta oferta) {
        if (oferta.getRecursoNacionalId() != null) {
            return true;
        }
        return oferta.getParticipantes().stream()
                .filter(p -> p.getEstado() == EstadoParticipacion.ACEPTADA)
                .anyMatch(p -> p.getRecursoNacionalId() != null);
    }

    private String armarJsonRecursosALiberar(Oferta oferta) throws Exception {
        List<Map<String, Object>> recursos = new java.util.ArrayList<>();

        if (oferta.getRecursoNacionalId() != null) {
            recursos.add(Map.of(
                    "recursoId", oferta.getRecursoNacionalId(),
                    "cantidad", oferta.getCantidadOfrecida(),
                    "esConsumible", Boolean.TRUE.equals(oferta.getEsConsumible())
            ));
        }

        for (OfertaParticipante p : oferta.getParticipantes()) {
            if (p.getEstado() == EstadoParticipacion.ACEPTADA && p.getRecursoNacionalId() != null) {
                recursos.add(Map.of(
                        "recursoId", p.getRecursoNacionalId(),
                        "cantidad", p.getCantidadOfrecida(),
                        "esConsumible", Boolean.TRUE.equals(p.getEsConsumible())
                ));
            }
        }

        return objectMapper.writeValueAsString(recursos);
    }

    private void validarPropietario(Oferta oferta, String ongUsuario) {
        if (oferta.getOngUsuario() != null
                && !oferta.getOngUsuario().equals(ongUsuario)) {
            throw new IllegalStateException(
                    "No tenés permisos para operar sobre esta oferta."
            );
        }
    }
}
