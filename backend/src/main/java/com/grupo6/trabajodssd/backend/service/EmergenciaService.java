package com.grupo6.trabajodssd.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grupo6.trabajodssd.backend.dto.EmergenciaDetalleDto;
import com.grupo6.trabajodssd.backend.dto.LoteResponseDto;
import com.grupo6.trabajodssd.backend.dto.OfertaParticipanteResponseDto;
import com.grupo6.trabajodssd.backend.dto.OfertaResponseDto;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.models.Emergencia;
import com.grupo6.trabajodssd.backend.models.Lote;
import com.grupo6.trabajodssd.backend.models.Oferta;
import com.grupo6.trabajodssd.backend.models.OfertaParticipante;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.models.enums.EstadoParticipacion;
import com.grupo6.trabajodssd.backend.models.enums.OfertaEstado;
import com.grupo6.trabajodssd.backend.repositories.EmergenciaRepository;
import com.grupo6.trabajodssd.backend.repositories.OfertaRepository;
import com.grupo6.trabajodssd.backend.repositories.OngNacionalRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmergenciaService {

    private final EmergenciaRepository emergenciaRepository;
    private final OfertaRepository ofertaRepository;
    private final OngNacionalRepository ongNacionalRepository;
    private final ValidacionOngService validacionOngService;
    private final BonitaService bonitaService;
    private final JwtUtil jwtUtil;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String TAREA_CAMINO_ALTERNATIVO =
            "Evaluar y Decidir Curso de Acción (Camino Alternativo)";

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

    @Transactional
    public EmergenciaDetalleDto obtenerConsolidadoPorCaseId(String caseId) {
        Emergencia em = emergenciaRepository.findByCaseId(caseId)
                .orElseThrow(() -> new RuntimeException("Emergencia no encontrada con CaseId de Bonita: " + caseId));

        if (em.getLotes() != null) {
            for (Lote lote : em.getLotes()) {
                int cubiertaValida = 0;
                List<Oferta> ofertasLote = ofertaRepository.findByLoteId(lote.getId());

                for (Oferta oferta : ofertasLote) {
                    if (oferta.getEstado() == OfertaEstado.REGISTRADA && oferta.getOngUsuario() != null) {
                        ongNacionalRepository.findByUsernameResponsable(oferta.getOngUsuario()).ifPresent(ong -> {
                            var eval = validacionOngService.evaluarOferta(
                                    ong,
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
                            ofertaRepository.save(oferta);
                        });
                    }

                    if (Boolean.TRUE.equals(oferta.getHabilitada())) {
                        cubiertaValida += oferta.getCantidadOfrecida() != null ? oferta.getCantidadOfrecida() : 0;
                    }
                }
                lote.setCantidadCubierta(cubiertaValida);
            }
        }

        boolean todosCubiertos = em.getLotes() != null && !em.getLotes().isEmpty()
                && em.getLotes().stream().allMatch(l ->
                (l.getCantidadCubierta() != null ? l.getCantidadCubierta() : 0) >= l.getCantidadRequerida()
        );

        em.setEstado(EstadoEmergencia.EVALUANDO);
        emergenciaRepository.save(em);

        HttpHeaders auth = null;
        try {
            auth = bonitaService.login("john.coord", "1234");
            bonitaService.actualizarVariableProceso(
                    auth,
                    caseId,
                    "lotesCompletos",
                    String.valueOf(todosCubiertos),
                    "java.lang.Boolean"
            );
        } catch (Exception e) {
            log.warn("No se pudo actualizar lotesCompletos en Bonita para caso {}: {}", caseId, e.getMessage());
        } finally {
            if (auth != null) {
                bonitaService.logout(auth);
            }
        }
        return mapearADetalleDto(em);
    }

    public Map<String, Object> verificarEstadoCaminoAlternativo(Long emergenciaId, String authHeader) {
        Emergencia emergencia = emergenciaRepository.findById(emergenciaId)
                .orElseThrow(() -> new IllegalArgumentException("Emergencia no encontrada: " + emergenciaId));

        String caseId = emergencia.getCaseId();
        if (caseId == null || caseId.isBlank()) {
            return Map.of("requiereDecisionAlternativa", false, "tareaActual", "");
        }

        HttpHeaders auth = null;
        try {
            String[] creds = extraerCredencialesBonita(authHeader);
            auth = bonitaService.login(creds[0], creds[1]);

            String url = "http://localhost:8080/bonita/API/bpm/humanTask?f=caseId=" + caseId;
            ResponseEntity<String> res = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(auth), String.class);
            JsonNode root = objectMapper.readTree(res.getBody());

            if (root != null && root.isArray() && !root.isEmpty()) {
                JsonNode task = root.get(0);
                String state = task.path("state").asText("");
                String name = task.path("name").asText("");

                boolean esTareaAlternativa = "ready".equalsIgnoreCase(state)
                        && name.toLowerCase().contains("camino alternativo");

                return Map.of(
                        "requiereDecisionAlternativa", esTareaAlternativa,
                        "tareaActual", name
                );
            }
        } catch (Exception e) {
            log.warn("No se pudo verificar tarea activa en Bonita para caso {}: {}", caseId, e.getMessage());
        } finally {
            if (auth != null) {
                bonitaService.logout(auth);
            }
        }

        return Map.of("requiereDecisionAlternativa", false, "tareaActual", "");
    }

    @Transactional
    public EmergenciaDetalleDto procesarDecisionCoordinador(
            Long emergenciaId, String decisionRaw, String authHeader) throws Exception {

        if (decisionRaw == null) {
            throw new IllegalArgumentException("Debe indicar una decisión válida (reabrir, reformular o continuar).");
        }

        String decision = decisionRaw.trim().toLowerCase();
        if (!List.of("reabrir", "reformular", "continuar").contains(decision)) {
            throw new IllegalArgumentException("Decisión inválida: '" + decision + "'. Valores permitidos: reabrir, reformular, continuar.");
        }

        Emergencia emergencia = emergenciaRepository.findById(emergenciaId)
                .orElseThrow(() -> new IllegalArgumentException("Emergencia no encontrada: " + emergenciaId));

        String caseId = emergencia.getCaseId();
        if (caseId == null || caseId.isBlank()) {
            throw new IllegalStateException("La emergencia no tiene un caseId asociado en Bonita BPM.");
        }

        HttpHeaders auth = null;
        try {
            String[] creds = extraerCredencialesBonita(authHeader);
            auth = bonitaService.login(creds[0], creds[1]);

            bonitaService.actualizarVariableProceso(
                    auth,
                    caseId,
                    "decisionCoordinador",
                    decision,
                    "java.lang.String"
            );

            bonitaService.completarTarea(auth, caseId, TAREA_CAMINO_ALTERNATIVO, creds[0]);
        } finally {
            if (auth != null) {
                bonitaService.logout(auth);
            }
        }

        switch (decision) {
            case "reabrir" -> emergencia.setEstado(EstadoEmergencia.CON_LOTES);
            case "reformular" -> emergencia.setEstado(EstadoEmergencia.REGISTRADA);
            case "continuar" -> emergencia.setEstado(EstadoEmergencia.EVALUANDO);
        }

        emergenciaRepository.save(emergencia);
        return obtenerPorId(emergenciaId);
    }

    private String[] extraerCredencialesBonita(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String token = authHeader.substring(7);
                String u = jwtUtil.extractUsername(token);
                String p = jwtUtil.extractPassword(token);
                if (u != null && p != null) {
                    return new String[]{u, p};
                }
            } catch (Exception ignored) {
            }
        }
        return new String[]{"john.coord", "1234"};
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

    public OfertaParticipanteResponseDto mapearParticipanteADto(OfertaParticipante p) {
        Oferta oferta = p.getOferta();
        Lote lote = oferta.getLote();
        Emergencia emergencia = lote.getEmergencia();

        return new OfertaParticipanteResponseDto(
                p.getId(),
                oferta.getId(),
                lote.getId(),
                lote.getNombre(),
                lote.getUnidadMedida(),
                emergencia.getId(),
                emergencia.getZonaAfectada(),
                emergencia.getEstado(),
                oferta.getOngUsuario(),
                oferta.getOngNombre(),
                oferta.getRecursoOfrecido(),
                oferta.getCantidadOfrecida(),
                p.getOngUsuario(),
                p.getOngNombre(),
                p.getRecursoOfrecido(),
                p.getCantidadOfrecida(),
                p.getRecursoNacionalId(),
                p.getEsConsumible(),
                p.getEstado(),
                p.getFechaInvitacion()
        );
    }

    public OfertaResponseDto mapearOfertaADto(Oferta oferta) {
        String ongNombre = oferta.getOngNombre();
        if (oferta.esConsorcio()) {
            List<String> nombres = new ArrayList<>();
            nombres.add(oferta.getOngNombre());
            for (OfertaParticipante p : oferta.getParticipantes()) {
                if (p.getEstado() == EstadoParticipacion.ACEPTADA) {
                    nombres.add(p.getOngNombre());
                }
            }
            ongNombre = String.join(" + ", nombres) + " (Consorcio)";
        }

        List<OfertaParticipanteResponseDto> participantesDto = oferta.getParticipantes() != null
                ? oferta.getParticipantes().stream().map(this::mapearParticipanteADto).collect(Collectors.toList())
                : List.of();

        String tipoLote = null;
        String nivelHabilitacion = null;
        if (oferta.getNivelCompetencia() != null) {
            tipoLote = oferta.getNivelCompetencia() == 1 ? "PRINCIPAL" : "APOYO";
            nivelHabilitacion = "Nivel " + oferta.getNivelCompetencia()
                    + (oferta.getNivelRiesgo() != null ? " · Riesgo " + oferta.getNivelRiesgo() : "");
        }

        Lote lote = oferta.getLote();
        Emergencia emergencia = lote != null ? lote.getEmergencia() : null;

        return OfertaResponseDto.builder()
                .id(oferta.getId())
                .loteId(lote != null ? lote.getId() : null)
                .loteNombre(lote != null ? lote.getNombre() : null)
                .unidadMedida(lote != null ? lote.getUnidadMedida() : null)
                .emergenciaId(emergencia != null ? emergencia.getId() : null)
                .zonaAfectada(emergencia != null ? emergencia.getZonaAfectada() : null)
                .emergenciaEstado(emergencia != null ? emergencia.getEstado() : null)
                .ongUsuario(oferta.getOngUsuario())
                .ongNombre(ongNombre)
                .recursoOfrecido(oferta.getRecursoOfrecido())
                .cantidadOfrecida(oferta.getCantidadOfrecida())
                .observaciones(oferta.getObservaciones())
                .fechaCreacion(oferta.getFechaCreacion())
                .estado(oferta.getEstado())
                .recursoNacionalId(oferta.getRecursoNacionalId())
                .esConsumible(oferta.getEsConsumible())
                .fechaFinalizacion(oferta.getFechaFinalizacion())
                .esConsorcio(oferta.esConsorcio())
                .participantes(participantesDto)
                .nivelCompetencia(oferta.getNivelCompetencia())
                .nivelRiesgo(oferta.getNivelRiesgo())
                .habilitada(oferta.getHabilitada())
                .observacionesValidacion(oferta.getObservacionesValidacion())
                .tipoLote(tipoLote)
                .nivelHabilitacion(nivelHabilitacion)
                .build();
    }

    @Transactional
    public boolean evaluarYCerrarEmergenciaSiCorresponde(Emergencia emergencia) {
        if (emergencia == null || emergencia.getEstado() == EstadoEmergencia.FINALIZADA) {
            return emergencia != null && emergencia.getEstado() == EstadoEmergencia.FINALIZADA;
        }

        // Exigir que la emergencia haya sido adjudicada previamente
        if (emergencia.getEstado() != EstadoEmergencia.ADJUDICADA) {
            return false;
        }

        List<Oferta> ofertasEmergencia = new ArrayList<>();
        if (emergencia.getLotes() != null) {
            for (Lote lote : emergencia.getLotes()) {
                ofertasEmergencia.addAll(ofertaRepository.findByLoteId(lote.getId()));
            }
        }

        if (ofertasEmergencia.isEmpty()) {
            return false;
        }

        long finalizadas = ofertasEmergencia.stream()
                .filter(o -> o.getEstado() == OfertaEstado.FINALIZADA)
                .count();

        if (finalizadas == 0) {
            return false;
        }

        boolean hayEnEjecucionOAdjudicadas = ofertasEmergencia.stream()
                .anyMatch(o -> o.getEstado() == OfertaEstado.ADJUDICADA
                        || o.getEstado() == OfertaEstado.EN_EJECUCION);

        if (hayEnEjecucionOAdjudicadas) {
            return false;
        }

        emergencia.setEstado(EstadoEmergencia.FINALIZADA);
        emergencia.setFechaCierre(LocalDateTime.now());
        emergenciaRepository.save(emergencia);

        log.info("Emergencia ID {} cerrada automáticamente: todas las actividades concluyeron (estado = FINALIZADA).",
                emergencia.getId());
        return true;
    }

    public Map<String, Object> verificarEstadoMonitoreo(Long emergenciaId, String authHeader) {
        Emergencia emergencia = emergenciaRepository.findById(emergenciaId)
                .orElseThrow(() -> new IllegalArgumentException("Emergencia no encontrada: " + emergenciaId));

        String[] creds = extraerCredencialesBonita(authHeader);
        boolean pendiente = bonitaService.tieneTareaPendiente(
                emergencia.getCaseId(),
                "7. Monitorear Ejecución en Terreno",
                creds[0],
                creds[1]
        );
        return Map.of("monitoreoPendiente", pendiente);
    }

    @Transactional
    public EmergenciaDetalleDto completarMonitoreoTerreno(Long emergenciaId, String authHeader) throws Exception {
        Emergencia emergencia = emergenciaRepository.findById(emergenciaId)
                .orElseThrow(() -> new IllegalArgumentException("Emergencia no encontrada: " + emergenciaId));

        if (emergencia.getCaseId() == null || emergencia.getCaseId().isBlank()) {
            throw new IllegalStateException("La emergencia no tiene un caseId asociado en Bonita BPM.");
        }

        String[] creds = extraerCredencialesBonita(authHeader);
        bonitaService.completarMonitoreoTerreno(emergencia.getCaseId(), creds[0], creds[1]);

        if (emergencia.getLotes() != null) {
            for (Lote lote : emergencia.getLotes()) {
                for (Oferta oferta : ofertaRepository.findByLoteId(lote.getId())) {
                    if (oferta.getEstado() == OfertaEstado.ADJUDICADA) {
                        oferta.setEstado(OfertaEstado.EN_EJECUCION);
                        ofertaRepository.save(oferta);
                    }
                }
            }
        }

        return obtenerPorId(emergenciaId);
    }

    @Transactional
    public Emergencia finalizarEmergencia(Long emergenciaId) {
        Emergencia emergencia = emergenciaRepository.findById(emergenciaId)
                .orElseThrow(() -> new IllegalArgumentException("Emergencia no encontrada con ID: " + emergenciaId));

        if (emergencia.getEstado() == EstadoEmergencia.FINALIZADA) {
            return emergencia;
        }

        List<Oferta> ofertasEmergencia = new ArrayList<>();
        if (emergencia.getLotes() != null) {
            for (Lote lote : emergencia.getLotes()) {
                ofertasEmergencia.addAll(ofertaRepository.findByLoteId(lote.getId()));
            }
        }

        boolean hayActividadesPendientes = ofertasEmergencia.stream()
                .anyMatch(o -> o.getEstado() == OfertaEstado.ADJUDICADA
                        || o.getEstado() == OfertaEstado.EN_EJECUCION);

        if (hayActividadesPendientes) {
            throw new IllegalStateException(
                    "No se puede cerrar la emergencia porque aún existen ofertas adjudicadas o en ejecución sin finalizar."
            );
        }

        emergencia.setEstado(EstadoEmergencia.FINALIZADA);
        emergencia.setFechaCierre(LocalDateTime.now());
        log.info("Emergencia ID {} finalizada manualmente.", emergenciaId);
        return emergenciaRepository.save(emergencia);
    }

    @Transactional(readOnly = true)
    public List<OfertaResponseDto> obtenerOfertasValidadasPorEmergencia(Long emergenciaId) {
        Emergencia emergencia = emergenciaRepository.findById(emergenciaId)
                .orElseThrow(() -> new IllegalArgumentException("Emergencia no encontrada con ID: " + emergenciaId));

        List<OfertaResponseDto> resultado = new ArrayList<>();
        if (emergencia.getLotes() != null) {
            for (Lote lote : emergencia.getLotes()) {
                for (Oferta oferta : ofertaRepository.findByLoteIdAndHabilitadaTrue(lote.getId())) {
                    resultado.add(mapearOfertaADto(oferta));
                }
            }
        }
        return resultado;
    }

    @Transactional
    public EmergenciaDetalleDto adjudicarOfertas(Long emergenciaId, List<Long> ofertaIds, String authHeader) {
        if (ofertaIds == null || ofertaIds.isEmpty()) {
            throw new IllegalArgumentException("Debés seleccionar al menos una oferta para adjudicar.");
        }

        Emergencia emergencia = emergenciaRepository.findById(emergenciaId)
                .orElseThrow(() -> new IllegalArgumentException("Emergencia no encontrada con ID: " + emergenciaId));

        if (emergencia.getEstado() != EstadoEmergencia.EVALUANDO) {
            throw new IllegalStateException(
                    "Solo se pueden adjudicar ofertas cuando la emergencia está en estado EVALUANDO (estado actual: "
                            + emergencia.getEstado() + ")."
            );
        }

        List<Oferta> ofertasEmergencia = new ArrayList<>();
        if (emergencia.getLotes() != null) {
            for (Lote lote : emergencia.getLotes()) {
                ofertasEmergencia.addAll(ofertaRepository.findByLoteId(lote.getId()));
            }
        }

        List<Oferta> seleccionadas = ofertasEmergencia.stream()
                .filter(o -> ofertaIds.contains(o.getId()))
                .toList();

        if (seleccionadas.isEmpty()) {
            throw new IllegalArgumentException("Ninguna de las ofertas seleccionadas pertenece a la emergencia #" + emergenciaId);
        }

        for (Oferta oferta : seleccionadas) {
            if (Boolean.FALSE.equals(oferta.getHabilitada())) {
                throw new IllegalStateException("La oferta #" + oferta.getId() + " no está habilitada para adjudicación.");
            }
            oferta.setEstado(OfertaEstado.ADJUDICADA);
            ofertaRepository.save(oferta);
        }

        emergencia.setEstado(EstadoEmergencia.ADJUDICADA);
        emergenciaRepository.save(emergencia);

        if (emergencia.getCaseId() != null && !emergencia.getCaseId().isBlank()) {
            HttpHeaders auth = null;
            try {
                String[] creds = extraerCredencialesBonita(authHeader);
                auth = bonitaService.login(creds[0], creds[1]);
                bonitaService.completarTarea(
                        auth,
                        emergencia.getCaseId(),
                        "5. Adjudicar Ofertas Validadas",
                        creds[0]
                );
            } catch (Exception e) {
                throw new IllegalStateException(
                        "Error al completar la tarea '5. Adjudicar Ofertas Validadas' en Bonita (caseId "
                                + emergencia.getCaseId() + "): " + e.getMessage(), e
                );
            } finally {
                if (auth != null) {
                    bonitaService.logout(auth);
                }
            }
        }

        log.info("Emergencia ID {} adjudicada con {} oferta(s).", emergenciaId, seleccionadas.size());
        return obtenerPorId(emergenciaId);
    }
}