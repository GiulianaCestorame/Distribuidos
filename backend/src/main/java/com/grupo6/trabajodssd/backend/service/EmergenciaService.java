package com.grupo6.trabajodssd.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grupo6.trabajodssd.backend.dto.EmergenciaDetalleDto;
import com.grupo6.trabajodssd.backend.dto.LoteResponseDto;
import com.grupo6.trabajodssd.backend.dto.MonitoreoEmergenciaResponseDto;
import com.grupo6.trabajodssd.backend.dto.MonitoreoOfertaItemDto;
import com.grupo6.trabajodssd.backend.dto.OfertaParticipanteResponseDto;
import com.grupo6.trabajodssd.backend.dto.OfertaResponseDto;
import com.grupo6.trabajodssd.backend.dto.RecursoLiberarDto;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.models.Emergencia;
import com.grupo6.trabajodssd.backend.models.Lote;
import com.grupo6.trabajodssd.backend.models.Oferta;
import com.grupo6.trabajodssd.backend.models.OfertaParticipante;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.models.enums.EstadoParticipacion;
import com.grupo6.trabajodssd.backend.models.enums.OfertaEstado;
import com.grupo6.trabajodssd.backend.repositories.EmergenciaRepository;
import com.grupo6.trabajodssd.backend.repositories.LoteRepository;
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
    private final BonitaService bonitaService;
    private final JwtUtil jwtUtil;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OngNacionalRepository ongNacionalRepository;
    private final InventarioNacionalService inventarioNacionalService;
    private final ValidacionOngService validacionOngService;
    private final LoteRepository loteRepository;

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
                if (lote.getOfertas() != null) {
                    for (Oferta oferta : lote.getOfertas()) {
                        var ongOpt = oferta.getOngUsuario() != null
                                ? ongNacionalRepository.findByUsernameResponsable(oferta.getOngUsuario())
                                : java.util.Optional.<com.grupo6.trabajodssd.backend.models.OngNacional>empty();

                        if (ongOpt.isPresent()) {
                            var eval = inventarioNacionalService.validarOngEnSistemaNacional(
                                    ongOpt.get(),
                                    lote.getId(),
                                    lote.getCategoria(),
                                    oferta.getCantidadTitular(),
                                    validacionOngService
                            );

                            boolean habilitadaTotal = eval.habilitada();
                            int competenciaMax = eval.nivelCompetencia();
                            String riesgoMax = eval.nivelRiesgo();
                            List<String> obsList = new ArrayList<>();
                            obsList.add(eval.observaciones());

                            if (oferta.getParticipantes() != null) {
                                for (OfertaParticipante p : oferta.getParticipantes()) {
                                    if (p.getEstado() != EstadoParticipacion.ACEPTADA) continue;
                                    var socioOpt = ongNacionalRepository.findByUsernameResponsable(p.getOngUsuario());
                                    if (socioOpt.isPresent()) {
                                        var evalSocio = inventarioNacionalService.validarOngEnSistemaNacional(
                                                socioOpt.get(),
                                                lote.getId(),
                                                lote.getCategoria(),
                                                p.getCantidadOfrecida(),
                                                validacionOngService
                                        );
                                        if (!evalSocio.habilitada()) {
                                            habilitadaTotal = false;
                                            riesgoMax = "CRITICO";
                                        }
                                        competenciaMax = Math.max(competenciaMax, evalSocio.nivelCompetencia());
                                        obsList.add(p.getOngNombre() + ": " + evalSocio.observaciones());
                                    }
                                }
                            }

                            oferta.setNivelCompetencia(competenciaMax);
                            oferta.setNivelRiesgo(riesgoMax);
                            oferta.setHabilitada(habilitadaTotal);
                            oferta.setObservacionesValidacion(String.join(" | ", obsList));
                            ofertaRepository.save(oferta);
                        }

                        if (Boolean.TRUE.equals(oferta.getHabilitada())) {
                            cubiertaValida += oferta.getCantidadTotalConsorcio();
                        }
                    }
                }
                lote.setCantidadCubierta(cubiertaValida);
                loteRepository.save(lote);
            }
        }

        boolean todosCubiertos = em.getLotes() != null && !em.getLotes().isEmpty()
                && em.getLotes().stream().allMatch(l ->
                (l.getCantidadCubierta() != null ? l.getCantidadCubierta() : 0) >= l.getCantidadRequerida()
        );

        em.setEstado(EstadoEmergencia.EVALUANDO);
        emergenciaRepository.save(em);

        try {
            bonitaService.actualizarVariableComoSistema(
                    caseId,
                    "lotesCompletos",
                    String.valueOf(todosCubiertos),
                    "java.lang.Boolean"
            );
        } catch (Exception e) {
            log.warn("No se pudo actualizar lotesCompletos en Bonita para caso {}: {}", caseId, e.getMessage());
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

            String url = bonitaService.getBonitaUrl() + "/API/bpm/humanTask?f=caseId=" + caseId;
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
                if (u != null && !u.isBlank() && p != null && !p.isBlank()) {
                    return new String[]{u, p};
                }
            } catch (Exception ignored) {
            }
        }
        throw new IllegalStateException("Se requiere iniciar sesión con un token JWT válido para operar con Bonita BPM.");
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
                oferta.getCantidadTotalConsorcio(),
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
        String detalleConsorcio = null;

        if (oferta.esConsorcio()) {
            List<String> nombres = new ArrayList<>();
            List<String> detalles = new ArrayList<>();
            nombres.add(oferta.getOngNombre());
            detalles.add(oferta.getOngNombre() + ": " + oferta.getRecursoOfrecido() + " (" + oferta.getCantidadTitular() + ")");

            for (OfertaParticipante p : oferta.getParticipantes()) {
                if (p.getEstado() == EstadoParticipacion.ACEPTADA) {
                    nombres.add(p.getOngNombre());
                    detalles.add(p.getOngNombre() + ": " + p.getRecursoOfrecido() + " (" + p.getCantidadOfrecida() + ")");
                }
            }
            ongNombre = String.join(" + ", nombres) + " (Consorcio)";
            detalleConsorcio = String.join(" + ", detalles);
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
                .cantidadOfrecida(oferta.getCantidadTotalConsorcio())
                .cantidadTitular(oferta.getCantidadTitular())
                .detalleRecursosConsorcio(detalleConsorcio)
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
    public MonitoreoEmergenciaResponseDto obtenerMonitoreoYEstadoCierre(Emergencia emergencia) {
        List<MonitoreoOfertaItemDto> detalle = new ArrayList<>();
        List<RecursoLiberarDto> aLiberar = new ArrayList<>();
        int totalAdjudicadas = 0;
        int finalizadasCount = 0;

        if (emergencia.getLotes() != null) {
            for (Lote lote : emergencia.getLotes()) {
                if (lote.getOfertas() == null) {
                    continue;
                }
                for (Oferta o : lote.getOfertas()) {
                    if (o.getEstado() != OfertaEstado.ADJUDICADA
                            && o.getEstado() != OfertaEstado.EN_EJECUCION
                            && o.getEstado() != OfertaEstado.FINALIZADA) {
                        continue;
                    }

                    totalAdjudicadas++;
                    boolean estaFinalizada = (o.getEstado() == OfertaEstado.FINALIZADA);
                    if (estaFinalizada) {
                        finalizadasCount++;
                    }

                    detalle.add(new MonitoreoOfertaItemDto(
                            o.getId(),
                            lote.getNombre(),
                            o.getOngNombre(),
                            o.getRecursoOfrecido(),
                            o.getCantidadTotalConsorcio(),
                            estaFinalizada ? "FINALIZADA" : "EN_CURSO",
                            o.getFechaFinalizacion()
                    ));

                    if (o.getRecursoNacionalId() != null && o.getCantidadTitular() > 0) {
                        aLiberar.add(new RecursoLiberarDto(
                                o.getRecursoNacionalId(),
                                o.getCantidadTitular(),
                                Boolean.TRUE.equals(o.getEsConsumible())
                        ));
                    }

                    if (o.getParticipantes() != null) {
                        for (OfertaParticipante p : o.getParticipantes()) {
                            if (p.getEstado() == EstadoParticipacion.ACEPTADA
                                    && p.getRecursoNacionalId() != null
                                    && p.getCantidadOfrecida() != null
                                    && p.getCantidadOfrecida() > 0) {
                                aLiberar.add(new RecursoLiberarDto(
                                        p.getRecursoNacionalId(),
                                        p.getCantidadOfrecida(),
                                        Boolean.TRUE.equals(p.getEsConsumible())
                                ));
                            }
                        }
                    }
                }
            }
        }

        boolean todasFinalizadas = (totalAdjudicadas > 0) && (totalAdjudicadas == finalizadasCount);

        if (todasFinalizadas && emergencia.getEstado() != EstadoEmergencia.FINALIZADA) {
            emergencia.setEstado(EstadoEmergencia.FINALIZADA);
            emergencia.setFechaCierre(LocalDateTime.now());
            emergenciaRepository.save(emergencia);
        }

        if (emergencia.getCaseId() != null && !emergencia.getCaseId().isBlank()) {
            try {
                bonitaService.actualizarVariableComoSistema(
                        emergencia.getCaseId(),
                        "ofertasFinalizadas",
                        String.valueOf(todasFinalizadas),
                        "java.lang.Boolean"
                );
            } catch (Exception e) {
                log.warn("No se pudo actualizar ofertasFinalizadas en Bonita para caseId {}: {}",
                        emergencia.getCaseId(), e.getMessage());
            }
        }

        return new MonitoreoEmergenciaResponseDto(
                emergencia.getId(),
                emergencia.getCaseId(),
                emergencia.getZonaAfectada(),
                emergencia.getEstado(),
                totalAdjudicadas,
                finalizadasCount,
                todasFinalizadas,
                detalle,
                aLiberar
        );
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

        List<Oferta> ofertas = new ArrayList<>();
        if (emergencia.getLotes() != null) {
            for (Lote lote : emergencia.getLotes()) {
                for (Oferta oferta : ofertaRepository.findByLoteId(lote.getId())) {
                    if (oferta.getEstado() == OfertaEstado.ADJUDICADA) {
                        oferta.setEstado(OfertaEstado.EN_EJECUCION);
                        ofertaRepository.save(oferta);
                    }
                    ofertas.add(oferta);
                }
            }
        }

        // Si las ONGs ya habían finalizado todas sus actividades antes del monitoreo, cerrar directamente
        List<Oferta> comprometidas = ofertas.stream()
                .filter(o -> o.getEstado() == OfertaEstado.EN_EJECUCION || o.getEstado() == OfertaEstado.FINALIZADA)
                .toList();

        if (!comprometidas.isEmpty() && comprometidas.stream().allMatch(o -> o.getEstado() == OfertaEstado.FINALIZADA)) {
            finalizarEmergencia(emergenciaId, authHeader);
        }

        return obtenerPorId(emergenciaId);
    }

    @Transactional
    public Emergencia finalizarEmergencia(Long emergenciaId, String authHeader) {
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

        String caseId = emergencia.getCaseId();
        String[] creds = extraerCredencialesBonita(authHeader);

        if (caseId != null && !caseId.isBlank()) {
            // 1. Marcar ofertasFinalizadas = true en Bonita con el usuario logueado
            bonitaService.actualizarVariableBooleana(caseId, "ofertasFinalizadas", true, creds[0], creds[1]);

            // 2. Completar la tarea del Coordinador si seguía abierta
            bonitaService.completarTareaSiExiste(caseId, "7. Monitorear Ejecución en Terreno", creds[0], creds[1]);
        }

        // 3. Liberar recursos comprometidos en API-Cloud
        MonitoreoEmergenciaResponseDto monitoreo = obtenerMonitoreoYEstadoCierre(emergencia);
        if (monitoreo.recursosALiberar() != null && !monitoreo.recursosALiberar().isEmpty()) {
            List<Map<String, Object>> payloadLiberacion = monitoreo.recursosALiberar().stream()
                    .map(r -> Map.<String, Object>of(
                            "recursoId", r.recursoId(),
                            "cantidad", r.cantidad(),
                            "esConsumible", r.esConsumible()
                    ))
                    .toList();
            inventarioNacionalService.liberarRecursos(payloadLiberacion);
        }

        for (Oferta oferta : ofertasEmergencia) {
            if (oferta.getEstado() == OfertaEstado.REGISTRADA) {
                oferta.setEstado(OfertaEstado.RECHAZADA);
                ofertaRepository.save(oferta);
            }
        }

        emergencia.setEstado(EstadoEmergencia.FINALIZADA);
        
        if (emergencia.getFechaCierre() == null) {
            emergencia.setFechaCierre(LocalDateTime.now());
        }
        log.info("Emergencia ID {} (caseId {}) finalizada completamente en Web y Bonita BPM.", emergenciaId, caseId);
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

    private record ItemBloqueo(Long recursoId, Integer cantidad) {}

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

        List<ItemBloqueo> itemsABloquear = new ArrayList<>();

        for (Oferta oferta : seleccionadas) {
            if (!Boolean.TRUE.equals(oferta.getHabilitada())) {
                throw new IllegalStateException("La oferta #" + oferta.getId() + " no está habilitada por el Sistema Nacional.");
            }

            if (oferta.getRecursoNacionalId() != null && oferta.getCantidadTitular() > 0) {
                itemsABloquear.add(new ItemBloqueo(oferta.getRecursoNacionalId(), oferta.getCantidadTitular()));
            }

            if (oferta.getParticipantes() != null) {
                for (OfertaParticipante p : oferta.getParticipantes()) {
                    if (p.getEstado() == EstadoParticipacion.ACEPTADA
                            && p.getRecursoNacionalId() != null
                            && p.getCantidadOfrecida() != null
                            && p.getCantidadOfrecida() > 0) {
                        itemsABloquear.add(new ItemBloqueo(p.getRecursoNacionalId(), p.getCantidadOfrecida()));
                    }
                }
            }
        }

        List<RecursoLiberarDto> bloqueadosEnCloud = new ArrayList<>();
        try {
            for (ItemBloqueo item : itemsABloquear) {
                inventarioNacionalService.validarDisponibilidadRecurso(item.recursoId(), item.cantidad());
                inventarioNacionalService.bloquearRecursoEnCloud(item.recursoId(), item.cantidad());
                bloqueadosEnCloud.add(new RecursoLiberarDto(item.recursoId(), item.cantidad(), false));
            }

            for (Oferta oferta : seleccionadas) {
                oferta.setEstado(OfertaEstado.ADJUDICADA);
                ofertaRepository.save(oferta);
            }

            for (Oferta oferta : ofertasEmergencia) {
                if (!ofertaIds.contains(oferta.getId()) && oferta.getEstado() == OfertaEstado.REGISTRADA) {
                    oferta.setEstado(OfertaEstado.RECHAZADA);
                    ofertaRepository.save(oferta);
                }
            }

            // Recalcular cantidadCubierta de cada lote según lo efectivamente adjudicado
            if (emergencia.getLotes() != null) {
                for (Lote lote : emergencia.getLotes()) {
                    int cubiertoAdjudicado = ofertaRepository.findByLoteId(lote.getId()).stream()
                            .filter(o -> o.getEstado() == OfertaEstado.ADJUDICADA)
                            .mapToInt(Oferta::getCantidadTotalConsorcio)
                            .sum();
                    lote.setCantidadCubierta(cubiertoAdjudicado);
                    loteRepository.save(lote);
                }
            }

            emergencia.setEstado(EstadoEmergencia.ADJUDICADA);
            emergencia.setFechaAdjudicacion(LocalDateTime.now());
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
                } finally {
                    if (auth != null) {
                        bonitaService.logout(auth);
                    }
                }
            }
        } catch (Exception e) {
            if (!bloqueadosEnCloud.isEmpty()) {
                inventarioNacionalService.liberarRecursos(bloqueadosEnCloud);
            }
            if (e instanceof RuntimeException re) {
                throw re;
            }
            throw new IllegalStateException(
                    "Error al adjudicar ofertas y comprometer recursos: " + e.getMessage(), e
            );
        }

        return obtenerPorId(emergenciaId);
    }
}