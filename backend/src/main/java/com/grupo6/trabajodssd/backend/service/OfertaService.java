package com.grupo6.trabajodssd.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grupo6.trabajodssd.backend.dto.FinalizacionOfertaResponseDto;
import com.grupo6.trabajodssd.backend.dto.OfertaActualizacionRequestDto;
import com.grupo6.trabajodssd.backend.dto.OfertaInvitacionRequestDto;
import com.grupo6.trabajodssd.backend.dto.OfertaParticipanteResponseDto;
import com.grupo6.trabajodssd.backend.dto.OfertaRequestDto;
import com.grupo6.trabajodssd.backend.dto.OfertaResponseDto;
import com.grupo6.trabajodssd.backend.dto.OfertaRespuestaInvitacionDto;
import com.grupo6.trabajodssd.backend.dto.OfertaVersionResponseDto;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.models.*;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.models.enums.EstadoParticipacion;
import com.grupo6.trabajodssd.backend.models.enums.OfertaEstado;
import com.grupo6.trabajodssd.backend.repositories.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpHeaders;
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

        var evaluacion = validacionOngService.evaluarOferta(
                ong,
                loteId,
                dto.getRecursoOfrecido(),
                dto.getCantidadOfrecida()
        );

        Long recursoNacionalFinal = dto.getRecursoNacionalId() != null
                ? dto.getRecursoNacionalId()
                : evaluacion.recursoId();

        Oferta oferta = new Oferta(
                lote,
                ong.getNombre(),
                dto.getRecursoOfrecido(),
                dto.getCantidadOfrecida(),
                dto.getObservaciones()
        );
        oferta.setOngUsuario(ongUsuario);
        oferta.setEstado(OfertaEstado.REGISTRADA);
        oferta.setRecursoNacionalId(recursoNacionalFinal);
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

            ongNacionalRepository.findByUsernameResponsable(ongUsuario).ifPresent(ongTitular -> {
                var eval = validacionOngService.evaluarOferta(
                        ongTitular,
                        lote.getId(),
                        oferta.getRecursoOfrecido(),
                        oferta.getCantidadOfrecida()
                );
                oferta.setNivelCompetencia(eval.nivelCompetencia());
                oferta.setNivelRiesgo(eval.nivelRiesgo());
                oferta.setHabilitada(eval.habilitada());
                oferta.setObservacionesValidacion(eval.observaciones());
                if (oferta.getRecursoNacionalId() == null && eval.recursoId() != null) {
                    oferta.setRecursoNacionalId(eval.recursoId());
                }
            });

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
    public FinalizacionOfertaResponseDto finalizarOferta(Long ofertaId, String authHeader) {
        Oferta oferta = ofertaRepository.findById(ofertaId)
                .orElseThrow(() -> new IllegalArgumentException("Oferta no encontrada con ID: " + ofertaId));

        String username = null;
        String password = null;
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.replace("Bearer ", "");
            username = jwtUtil.extractUsername(token);
            password = jwtUtil.extractPassword(token);
            validarTitular(oferta, username);
        }

        Emergencia emergencia = oferta.getLote().getEmergencia();
        boolean tareaBonitaPendiente = emergencia.getCaseId() != null
                && !emergencia.getCaseId().isBlank()
                && bonitaService.tieneTareaPendiente(
                emergencia.getCaseId(),
                "Marcar Actividades como Finalizadas",
                username,
                password
        );

        if (oferta.getEstado() == OfertaEstado.FINALIZADA && !tareaBonitaPendiente) {
            throw new IllegalStateException("La oferta ya se encuentra finalizada.");
        }

        if (emergencia.getCaseId() != null && !emergencia.getCaseId().isBlank()) {
            boolean monitoreoAunPendiente = bonitaService.tieneTareaPendiente(
                    emergencia.getCaseId(),
                    "7. Monitorear Ejecución en Terreno",
                    "john.coord",
                    "1234"
            );
            if (monitoreoAunPendiente) {
                throw new IllegalStateException(
                        "El Centro Coordinador aún debe confirmar el monitoreo en terreno antes de finalizar la actividad."
                );
            }
        }

        boolean yaEstabaFinalizadaLocal = (oferta.getEstado() == OfertaEstado.FINALIZADA);
        oferta.setEstado(OfertaEstado.FINALIZADA);
        if (oferta.getFechaFinalizacion() == null) {
            oferta.setFechaFinalizacion(LocalDateTime.now());
        }
        ofertaRepository.save(oferta);

        var recursosALiberar = construirListaRecursosALiberar(oferta);

        boolean notificadoBonita = false;
        if (emergencia.getCaseId() != null && !emergencia.getCaseId().isBlank()) {
            try {
                String recursosJson = objectMapper.writeValueAsString(recursosALiberar);
                bonitaService.finalizarActividadOferta(
                        emergencia.getCaseId(),
                        recursosJson,
                        username,
                        password
                );
                notificadoBonita = true;
            } catch (Exception e) {
                log.warn("No se pudo completar la tarea de finalización en Bonita (caseId {}): {}",
                        emergencia.getCaseId(), e.getMessage());
            }
        }

        if (!notificadoBonita && !yaEstabaFinalizadaLocal && !recursosALiberar.isEmpty()) {
            inventarioNacionalService.liberarRecursos(recursosALiberar);
        }

        boolean emergenciaCerrada = emergenciaService.evaluarYCerrarEmergenciaSiCorresponde(emergencia);

        String mensaje = emergenciaCerrada
                ? "Actividad finalizada. Todas las actividades de la emergencia #" + emergencia.getId()
                + " concluyeron: la emergencia pasó a estado FINALIZADA."
                : "Actividad marcada como finalizada y recursos procesados correctamente.";

        return new FinalizacionOfertaResponseDto(
                oferta.getId(),
                oferta.getEstado(),
                oferta.getFechaFinalizacion(),
                emergencia.getId(),
                emergencia.getEstado(),
                emergenciaCerrada,
                recursosALiberar.size(),
                mensaje
        );
    }
    
        private List< Map<String, Object> > construirListaRecursosALiberar(Oferta oferta) {
        List< Map<String, Object> > items = new ArrayList<>();

        if (oferta.getRecursoNacionalId() != null) {
            int cantidadTitular = oferta.getCantidadOfrecida() != null ? oferta.getCantidadOfrecida() : 0;
            if (oferta.getParticipantes() != null) {
                int aporteAliados = oferta.getParticipantes().stream()
                        .filter(p -> p.getEstado() == EstadoParticipacion.ACEPTADA && p.getCantidadOfrecida() != null)
                        .mapToInt(OfertaParticipante::getCantidadOfrecida)
                        .sum();
                cantidadTitular = Math.max(0, cantidadTitular - aporteAliados);
            }

            if (cantidadTitular > 0) {
                items.add(Map.of(
                        "recursoId", oferta.getRecursoNacionalId(),
                        "cantidad", cantidadTitular,
                        "esConsumible", Boolean.TRUE.equals(oferta.getEsConsumible())
                ));
            }
        }

        if (oferta.getParticipantes() != null) {
            for (OfertaParticipante p : oferta.getParticipantes()) {
                if (p.getEstado() == EstadoParticipacion.ACEPTADA
                        && p.getRecursoNacionalId() != null
                        && p.getCantidadOfrecida() != null
                        && p.getCantidadOfrecida() > 0) {
                    items.add(Map.of(
                            "recursoId", p.getRecursoNacionalId(),
                            "cantidad", p.getCantidadOfrecida(),
                            "esConsumible", Boolean.TRUE.equals(p.getEsConsumible())
                    ));
                }
            }
        }

        return items;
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


        Long recursoAliadoId = dto.recursoNacionalId();
        var ongAliadaOpt = ongNacionalRepository.findByUsernameResponsable(username);
        if (ongAliadaOpt.isPresent()) {
            var evalAliada = validacionOngService.evaluarOferta(
                    ongAliadaOpt.get(),
                    lote.getId(),
                    dto.recursoOfrecido(),
                    dto.cantidadOfrecida()
            );
            if (!evalAliada.habilitada()) {
                throw new IllegalStateException(
                        "Tu organización no está habilitada en el Sistema Nacional para este recurso: "
                                + evalAliada.observaciones()
                );
            }
            if (recursoAliadoId == null) {
                recursoAliadoId = evalAliada.recursoId();
            }
        }

        participante.setEstado(EstadoParticipacion.ACEPTADA);
        participante.setRecursoOfrecido(dto.recursoOfrecido().trim());
        participante.setCantidadOfrecida(dto.cantidadOfrecida());
        participante.setRecursoNacionalId(recursoAliadoId);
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

        private String normalizarNombreOng(String nombreRaw, String usuarioRaw) {
                String base = (nombreRaw != null && !nombreRaw.isBlank()) ? nombreRaw.trim() : "";
                String clave = base.toLowerCase();
                String user = usuarioRaw != null ? usuarioRaw.trim().toLowerCase() : "";

                if (clave.equals("carlos.ong") || clave.equals("cruzroja") || clave.equals("cruz roja")
                        || (clave.isEmpty() && (user.equals("carlos.ong") || user.equals("cruzroja")))) {
                return "Cruz Roja Argentina";
                }
        return base;
    }
}