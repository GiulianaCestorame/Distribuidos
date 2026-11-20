package com.grupo6.trabajodssd.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grupo6.trabajodssd.backend.dto.EmergenciaDetalleDto;
import com.grupo6.trabajodssd.backend.dto.LoteResponseDto;
import com.grupo6.trabajodssd.backend.dto.OfertaResponseDto;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.models.Emergencia;
import com.grupo6.trabajodssd.backend.models.Lote;
import com.grupo6.trabajodssd.backend.models.Oferta;
import com.grupo6.trabajodssd.backend.models.OfertaParticipante;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.repositories.EmergenciaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmergenciaService {

    private final EmergenciaRepository emergenciaRepository;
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

        boolean todosCubiertos = em.getLotes() != null && !em.getLotes().isEmpty()
                && em.getLotes().stream().allMatch(l ->
                    (l.getCantidadCubierta() != null ? l.getCantidadCubierta() : 0) >= l.getCantidadRequerida()
                );

        em.setEstado(EstadoEmergencia.EVALUANDO);
        emergenciaRepository.save(em);

        // Sincronizar la variable booleana lotesCompletos en Bonita antes de que evalúe la compuerta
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