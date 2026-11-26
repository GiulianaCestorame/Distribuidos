package com.grupo6.trabajodssd.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grupo6.trabajodssd.backend.dto.FinalizarActividadResponseDto;
import com.grupo6.trabajodssd.backend.dto.OfertaActualizacionRequestDto;
import com.grupo6.trabajodssd.backend.dto.OfertaInvitacionRequestDto;
import com.grupo6.trabajodssd.backend.dto.OfertaParticipanteResponseDto;
import com.grupo6.trabajodssd.backend.dto.OfertaRequestDto;
import com.grupo6.trabajodssd.backend.dto.OfertaResponseDto;
import com.grupo6.trabajodssd.backend.dto.OfertaRespuestaInvitacionDto;
import com.grupo6.trabajodssd.backend.dto.OfertaVersionResponseDto;
import com.grupo6.trabajodssd.backend.dto.RecursoLiberarDto;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.models.*;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.models.enums.EstadoParticipacion;
import com.grupo6.trabajodssd.backend.models.enums.OfertaEstado;
import com.grupo6.trabajodssd.backend.repositories.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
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
    private final InventarioNacionalService inventarioNacionalService;
    private final EmergenciaService emergenciaService;
    private final OfertaVersionRepository ofertaVersionRepository;
    private final BonitaService bonitaService;
    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OngNacionalRepository ongNacionalRepository;
    private final ValidacionOngService validacionOngService;

    @Transactional
    public OfertaResponseDto registrarOferta(Long loteId, OfertaRequestDto dto, String ongUsuario) {
        if (ongUsuario == null || ongUsuario.isBlank()) {
            throw new IllegalStateException("Se requiere iniciar sesión con una cuenta de ONG para registrar ofertas.");
        }

        OngNacional ong = ongNacionalRepository.findByUsernameResponsable(ongUsuario)
                .orElseThrow(() -> new IllegalStateException("El usuario '" + ongUsuario + "' no tiene una ONG vinculada."));

        Lote lote = loteRepository.findById(loteId)
                .orElseThrow(() -> new RuntimeException("Lote no encontrado con ID: " + loteId));

        if (lote.getEmergencia().getEstado() != EstadoEmergencia.CONVOCATORIA_ABIERTA) {
            throw new IllegalStateException("No se pueden registrar ofertas porque la convocatoria no se encuentra abierta. Estado actual: "
                    + lote.getEmergencia().getEstado());
        }

        if (dto.getRecursoNacionalId() != null) {
            inventarioNacionalService.validarDisponibilidadRecurso(
                    dto.getRecursoNacionalId(),
                    dto.getCantidadOfrecida()
            );
        }

        var evaluacion = inventarioNacionalService.validarOngEnSistemaNacional(
                ong,
                lote.getId(),
                lote.getCategoria(),
                dto.getCantidadOfrecida(),
                validacionOngService
        );

        Oferta oferta = new Oferta(
                lote,
                ong.getNombre(),
                dto.getRecursoOfrecido(),
                dto.getCantidadOfrecida(),
                dto.getObservaciones()
        );
        oferta.setOngUsuario(ongUsuario);
        oferta.setEstado(OfertaEstado.REGISTRADA);
        oferta.setRecursoNacionalId(dto.getRecursoNacionalId());
        oferta.setEsConsumible(Boolean.TRUE.equals(dto.getEsConsumible()));
        oferta.setNivelCompetencia(evaluacion.nivelCompetencia());
        oferta.setNivelRiesgo(evaluacion.nivelRiesgo());
        oferta.setHabilitada(evaluacion.habilitada());
        oferta.setObservacionesValidacion(evaluacion.observaciones());

        Oferta guardada = ofertaRepository.save(oferta);

        if (evaluacion.habilitada()) {
            int actualCubierto = lote.getCantidadCubierta() != null ? lote.getCantidadCubierta() : 0;
            lote.setCantidadCubierta(actualCubierto + dto.getCantidadOfrecida());
            loteRepository.save(lote);
        }

        log.info("Oferta registrada para Lote ID {}. ONG: {} (Competencia: {}, Riesgo: {}, Habilitada: {})",
                loteId, ong.getNombre(), evaluacion.nivelCompetencia(), evaluacion.nivelRiesgo(), evaluacion.habilitada());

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

    @Transactional(readOnly = true)
    public List<OfertaResponseDto> obtenerMisOfertasAdjudicadas(String ongUsuario) {
        return ofertaRepository.findOfertasInvolucradas(ongUsuario).stream()
                .filter(o -> o.getEstado() == OfertaEstado.ADJUDICADA
                        || o.getEstado() == OfertaEstado.EN_EJECUCION
                        || o.getEstado() == OfertaEstado.FINALIZADA)
                .map(emergenciaService::mapearOfertaADto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<OfertaResponseDto> obtenerOfertasValidadas() {
        return ofertaRepository.findByHabilitadaTrue().stream()
                .map(emergenciaService::mapearOfertaADto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<OfertaResponseDto> obtenerOfertasValidadasPorLote(Long loteId) {
        return ofertaRepository.findByLoteIdAndHabilitadaTrue(loteId).stream()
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

        Long recursoIdAValidar = dto.recursoNacionalId() != null
                ? dto.recursoNacionalId()
                : (esTitular ? oferta.getRecursoNacionalId() : null);

        if (recursoIdAValidar != null) {
            inventarioNacionalService.validarDisponibilidadRecurso(
                    recursoIdAValidar,
                    dto.cantidadOfrecida()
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
                    Math.max(0, cantidadCubiertaActual - cantidadAnterior + cantidadNueva)
            );
            loteRepository.save(lote);

            // Recalcular también el total consolidado de la oferta del consorcio
            int ofertaTotalActual = oferta.getCantidadOfrecida() != null ? oferta.getCantidadOfrecida() : 0;
            oferta.setCantidadOfrecida(Math.max(1, ofertaTotalActual - cantidadAnterior + cantidadNueva));
            ofertaRepository.save(oferta);

            participante.setRecursoOfrecido(dto.recursoOfrecido().trim());
            participante.setCantidadOfrecida(cantidadNueva);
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
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new IllegalStateException("Se requiere iniciar sesión para finalizar una actividad.");
        }

        String token = authHeader.substring(7);
        String ongUsuario = jwtUtil.extractUsername(token);
        String ongPassword = jwtUtil.extractPassword(token);

        if (ongUsuario == null || ongUsuario.isBlank() || ongPassword == null || ongPassword.isBlank()) {
            throw new IllegalStateException("El token de sesión no contiene credenciales válidas.");
        }

        Oferta oferta = ofertaRepository.findById(ofertaId)
                .orElseThrow(() -> new IllegalArgumentException("Oferta no encontrada con ID: " + ofertaId));

        validarTitular(oferta, ongUsuario);

        if (oferta.getEstado() != OfertaEstado.ADJUDICADA && oferta.getEstado() != OfertaEstado.EN_EJECUCION) {
            throw new IllegalStateException("Solo se pueden finalizar ofertas adjudicadas o en ejecución.");
        }

        oferta.setEstado(OfertaEstado.FINALIZADA);
        oferta.setFechaFinalizacion(LocalDateTime.now());
        ofertaRepository.save(oferta);

        Emergencia emergencia = oferta.getLote().getEmergencia();
        String caseId = emergencia.getCaseId();

        List<RecursoLiberarDto> acumulados = recolectarRecursosDeOfertasFinalizadas(emergencia);
        try {
            String jsonPayload = objectMapper.writeValueAsString(Map.of("recursos", acumulados));
            bonitaService.actualizarVariableCaso(
                    caseId,
                    "recursosALiberar",
                    jsonPayload,
                    "java.lang.String",
                    ongUsuario,
                    ongPassword
            );
        } catch (Exception e) {
            log.warn("No se pudo actualizar recursosALiberar en Bonita: {}", e.getMessage());
        }

        // Completar tarea de actividades de ONG si está disponible en Bonita
        bonitaService.completarTareaSiExiste(caseId, "Marcar Actividades como Finalizadas", ongUsuario, ongPassword);

        // Verificar si ya terminaron TODAS las ofertas adjudicadas de la emergencia
        List<Oferta> ofertasComprometidas = emergencia.getLotes().stream()
                .flatMap(l -> ofertaRepository.findByLoteId(l.getId()).stream())
                .filter(o -> o.getEstado() == OfertaEstado.ADJUDICADA
                        || o.getEstado() == OfertaEstado.EN_EJECUCION
                        || o.getEstado() == OfertaEstado.FINALIZADA)
                .toList();

        boolean todasFinalizadas = !ofertasComprometidas.isEmpty()
                && ofertasComprometidas.stream().allMatch(o -> o.getEstado() == OfertaEstado.FINALIZADA);

        bonitaService.actualizarVariableBooleana(
                caseId,
                "ofertasFinalizadas",
                todasFinalizadas,
                ongUsuario,
                ongPassword
        );

        return new FinalizarActividadResponseDto(
                oferta.getId(),
                oferta.getEstado(),
                oferta.getFechaFinalizacion(),
                todasFinalizadas,
                todasFinalizadas
                        ? "Actividad finalizada. Todas las ofertas concluyeron; el Coordinador ya puede cerrar la emergencia."
                        : "Actividad finalizada. Se actualizaron los recursos a liberar en Bonita."
        );
    }

    private List<RecursoLiberarDto> recolectarRecursosDeOfertasFinalizadas(Emergencia emergencia) {
        List<RecursoLiberarDto> lista = new ArrayList<>();
        if (emergencia.getLotes() == null) {
            return lista;
        }

        for (Lote lote : emergencia.getLotes()) {
            if (lote.getOfertas() == null) {
                continue;
            }
            for (Oferta o : lote.getOfertas()) {
                if (o.getEstado() != OfertaEstado.FINALIZADA) {
                    continue;
                }

                if (o.getRecursoNacionalId() != null) {
                    int cantTitular = (o.getCantidadOfrecida() != null) ? o.getCantidadOfrecida() : 0;
                    if (o.getParticipantes() != null) {
                        int aporteSocios = o.getParticipantes().stream()
                                .filter(p -> p.getEstado() == EstadoParticipacion.ACEPTADA && p.getCantidadOfrecida() != null)
                                .mapToInt(OfertaParticipante::getCantidadOfrecida)
                                .sum();
                        cantTitular = Math.max(0, cantTitular - aporteSocios);
                    }
                    if (cantTitular > 0) {
                        lista.add(new RecursoLiberarDto(
                                o.getRecursoNacionalId(),
                                cantTitular,
                                Boolean.TRUE.equals(o.getEsConsumible())
                        ));
                    }
                }

                if (o.getParticipantes() != null) {
                    for (OfertaParticipante p : o.getParticipantes()) {
                        if (p.getEstado() == EstadoParticipacion.ACEPTADA && p.getRecursoNacionalId() != null) {
                            lista.add(new RecursoLiberarDto(
                                    p.getRecursoNacionalId(),
                                    p.getCantidadOfrecida(),
                                    Boolean.TRUE.equals(p.getEsConsumible())
                            ));
                        }
                    }
                }
            }
        }
        return lista;
    }

    @Transactional
    public OfertaParticipanteResponseDto invitarOferta(Long ofertaId, String authHeader, OfertaInvitacionRequestDto dto) {
        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtil.extractUsername(token);

        if (dto.ongUsuario() == null || dto.ongUsuario().isBlank() || dto.ongNombre() == null || dto.ongNombre().isBlank()) {
            throw new IllegalArgumentException("Debe indicar el usuario y el nombre de la ONG a invitar.");
        }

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

        String usuarioInvitado = dto.ongUsuario().trim();
        if (usuarioInvitado.equals(oferta.getOngUsuario())) {
            throw new IllegalArgumentException("No podés invitarte a vos misma como participante.");
        }

        boolean yaInvitado = oferta.getParticipantes().stream()
                .anyMatch(p -> p.getOngUsuario().equalsIgnoreCase(usuarioInvitado)
                        && p.getEstado() != EstadoParticipacion.RECHAZADA);
        if (yaInvitado) {
            throw new IllegalStateException("Ya existe una invitación pendiente o aceptada para este usuario.");
        }

        OfertaParticipante participante = new OfertaParticipante(oferta, usuarioInvitado, dto.ongNombre().trim());
        OfertaParticipante guardada = ofertaParticipanteRepository.save(participante);

        log.info("ONG {} invitó a {} ({}) a la oferta {}", username, usuarioInvitado, dto.ongNombre(), ofertaId);

        return emergenciaService.mapearParticipanteADto(guardada);
    }

    @Transactional(readOnly = true)
    public List<OfertaParticipanteResponseDto> misInvitacionesPendientes(String ongUsuario) {
        return ofertaParticipanteRepository.findMisInvitacionesPendientes(ongUsuario).stream()
                .map(emergenciaService::mapearParticipanteADto)
                .collect(Collectors.toList());
    }

    @Transactional
    public OfertaParticipanteResponseDto responderInvitacion(Long participanteId, String authHeader, OfertaRespuestaInvitacionDto dto) {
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
            return emergenciaService.mapearParticipanteADto(ofertaParticipanteRepository.save(participante));
        }

        if (dto.recursoOfrecido() == null || dto.recursoOfrecido().isBlank()
                || dto.cantidadOfrecida() == null || dto.cantidadOfrecida() < 1) {
            throw new IllegalArgumentException("Para aceptar la invitación debés indicar el recurso ofrecido y una cantidad mayor o igual a 1.");
        }

        Oferta oferta = participante.getOferta();
        Lote lote = oferta.getLote();

        if (lote.getEmergencia().getEstado() != EstadoEmergencia.CONVOCATORIA_ABIERTA) {
            throw new IllegalStateException("No se pueden aceptar invitaciones porque la convocatoria no está abierta.");
        }

        if (dto.recursoNacionalId() != null) {
            inventarioNacionalService.validarDisponibilidadRecurso(
                    dto.recursoNacionalId(),
                    dto.cantidadOfrecida()
            );
        }

        participante.setEstado(EstadoParticipacion.ACEPTADA);
        participante.setRecursoOfrecido(dto.recursoOfrecido().trim());
        participante.setCantidadOfrecida(dto.cantidadOfrecida());
        participante.setRecursoNacionalId(dto.recursoNacionalId());
        participante.setEsConsumible(Boolean.TRUE.equals(dto.esConsumible()));

        oferta.setCantidadOfrecida(oferta.getCantidadOfrecida() + dto.cantidadOfrecida());

        int cantidadCubiertaActual = lote.getCantidadCubierta() != null ? lote.getCantidadCubierta() : 0;
        lote.setCantidadCubierta(cantidadCubiertaActual + dto.cantidadOfrecida());
        loteRepository.save(lote);

        ofertaRepository.save(oferta);

        log.info("ONG {} aceptó la invitación a la oferta {}. Recurso: {}, Cantidad: {}",
                username, oferta.getId(), dto.recursoOfrecido(), dto.cantidadOfrecida());

        return emergenciaService.mapearParticipanteADto(ofertaParticipanteRepository.save(participante));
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
}