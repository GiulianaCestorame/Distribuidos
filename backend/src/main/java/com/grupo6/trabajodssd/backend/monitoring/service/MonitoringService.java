package com.grupo6.trabajodssd.backend.monitoring.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.grupo6.trabajodssd.backend.models.Emergencia;
import com.grupo6.trabajodssd.backend.models.Lote;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.monitoring.client.BonitaMonitoringClient;
import com.grupo6.trabajodssd.backend.monitoring.client.BonitaMonitoringClient.BonitaLiveSnapshot;
import com.grupo6.trabajodssd.backend.monitoring.config.MonitoringProperties;
import com.grupo6.trabajodssd.backend.monitoring.dto.ActiveCaseBamDto;
import com.grupo6.trabajodssd.backend.monitoring.dto.ActivityMetricBamDto;
import com.grupo6.trabajodssd.backend.monitoring.dto.BamDashboardDto;
import com.grupo6.trabajodssd.backend.monitoring.dto.BamSummaryDto;
import com.grupo6.trabajodssd.backend.repositories.EmergenciaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MonitoringService {

    private final EmergenciaRepository emergenciaRepository;
    private final BonitaMonitoringClient bonitaClient;
    private final MonitoringProperties properties;

    private record CacheEntry<T>(T payload, Instant expiresAt) {
        boolean isValid() {
            return Instant.now().isBefore(expiresAt);
        }
    }

    private final Map<String, CacheEntry<BamDashboardDto>> bamCache = new ConcurrentHashMap<>();

    @Transactional(readOnly = true)
    public BamDashboardDto obtenerMetricasBam(String authHeader, boolean forceRefresh) {
        String cacheKey = "BAM_GLOBAL";
        if (!forceRefresh) {
            CacheEntry<BamDashboardDto> cached = bamCache.get(cacheKey);
            if (cached != null && cached.isValid()) {
                return cached.payload();
            }
        }

        LocalDateTime ahora = LocalDateTime.now();
        BonitaLiveSnapshot bonita = bonitaClient.fetchLiveSnapshot(authHeader);

        List<Emergencia> activas = emergenciaRepository.findAll().stream()
                .filter(e -> e.getEstado() != EstadoEmergencia.FINALIZADA)
                .sorted(Comparator.comparing(Emergencia::getId).reversed())
                .toList();

        Set<String> activeCaseIds = activas.stream()
                .map(Emergencia::getCaseId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        List<ActiveCaseBamDto> casosBam = new ArrayList<>();
        int tareasPendientesCount = 0;
        int cuellosBotellaCount = 0;

        for (Emergencia em : activas) {
            String caseId = em.getCaseId();
            JsonNode humanTask = caseId != null ? bonita.readyHumanTasksByCaseId().get(caseId) : null;
            JsonNode waitingNode = caseId != null ? bonita.waitingActivitiesByCaseId().get(caseId) : null;

            String tareaActual;
            String rolResponsable;
            LocalDateTime inicioEstado = em.getFechaCreacion();

            if (humanTask != null) {
                tareasPendientesCount++;
                tareaActual = humanTask.path("displayName").asText(humanTask.path("name").asText("Tarea humana pendiente"));
                rolResponsable = inferirRolPorTarea(tareaActual, em.getEstado());
                LocalDateTime taskDate = bonitaClient.parseBonitaDate(humanTask.path("reached_state_date").asText(null));
                if (taskDate != null) inicioEstado = taskDate;
            } else if (waitingNode != null) {
                tareaActual = "Espera de evento/temporizador (" + waitingNode.path("name").asText("Timer") + ")";
                rolResponsable = "SISTEMA / ONGs";
                LocalDateTime waitDate = bonitaClient.parseBonitaDate(waitingNode.path("reached_state_date").asText(null));
                if (waitDate != null) inicioEstado = waitDate;
            } else if (!bonita.connected()) {
                tareaActual = inferirTareaPorEstadoLocal(em.getEstado()) + " (Modo Offline Bonita)";
                rolResponsable = inferirRolPorEstadoLocal(em.getEstado());
            } else {
                tareaActual = inferirTareaPorEstadoLocal(em.getEstado());
                rolResponsable = inferirRolPorEstadoLocal(em.getEstado());
            }

            long minutosEspera = inicioEstado != null
                    ? Math.max(0, Duration.between(inicioEstado, ahora).toMinutes())
                    : 0;

            boolean esCuelloBotella = minutosEspera >= properties.getBottleneckThresholdMinutes();
            if (esCuelloBotella) {
                cuellosBotellaCount++;
            }

            casosBam.add(new ActiveCaseBamDto(
                    em.getId(),
                    caseId,
                    em.getZonaAfectada(),
                    em.getNivelGravedad().name(),
                    em.getEstado().name(),
                    tareaActual,
                    rolResponsable,
                    minutosEspera,
                    esCuelloBotella,
                    calcularPorcentajeCobertura(em)
            ));
        }

        List<ActivityMetricBamDto> metricasActividades = calcularPromediosActividadesActivas(bonita, activeCaseIds);

        double tiempoMedioGlobal = metricasActividades.isEmpty()
                ? 0.0
                : redondear(metricasActividades.stream()
                        .mapToDouble(ActivityMetricBamDto::tiempoPromedioMinutos)
                        .average()
                        .orElse(0.0));

        BamSummaryDto resumen = new BamSummaryDto(
                activas.size(),
                tareasPendientesCount,
                cuellosBotellaCount,
                tiempoMedioGlobal
        );

        BamDashboardDto result = new BamDashboardDto(
                ahora,
                bonita.connected(),
                bonita.statusMessage(),
                resumen,
                casosBam,
                metricasActividades
        );

        bamCache.put(cacheKey, new CacheEntry<>(result, Instant.now().plusSeconds(properties.getCacheTtlBamSeconds())));
        return result;
    }

    private List<ActivityMetricBamDto> calcularPromediosActividadesActivas(
            BonitaLiveSnapshot bonita, Set<String> activeCaseIds) {
        if (!bonita.connected() || bonita.completedFlowNodes().isEmpty()) {
            return List.of();
        }

        // Priorizamos nodos pertenecientes a casos activos; si aún no tienen tareas cerradas, usamos todos los recientes
        List<JsonNode> relevantes = bonita.completedFlowNodes().stream()
                .filter(n -> activeCaseIds.contains(n.path("caseId").asText("")))
                .toList();

        if (relevantes.isEmpty()) {
            relevantes = bonita.completedFlowNodes();
        }

        Map<String, List<Double>> duracionesPorActividad = new LinkedHashMap<>();
        for (JsonNode node : relevantes) {
            String type = node.path("type").asText("");
            if (!type.contains("USER_TASK") && !type.contains("HUMAN_TASK") && !type.isEmpty()) {
                continue;
            }
            String nombre = node.path("displayName").asText(node.path("name").asText("Actividad"));
            double duracionMin = bonitaClient.calculateNodeDurationMinutes(node);
            duracionesPorActividad.computeIfAbsent(nombre, k -> new ArrayList<>()).add(duracionMin);
        }

        return duracionesPorActividad.entrySet().stream()
                .map(entry -> new ActivityMetricBamDto(
                        entry.getKey(),
                        entry.getValue().size(),
                        redondear(entry.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0.0))
                ))
                .toList();
    }

    private double calcularPorcentajeCobertura(Emergencia em) {
        if (em.getLotes() == null || em.getLotes().isEmpty()) {
            return 0.0;
        }
        double totalReq = 0;
        double totalCub = 0;
        for (Lote l : em.getLotes()) {
            int req = l.getCantidadRequerida() != null ? l.getCantidadRequerida() : 0;
            int cub = l.getCantidadCubierta() != null ? l.getCantidadCubierta() : 0;
            totalReq += req;
            totalCub += Math.min(req, cub);
        }
        return totalReq == 0 ? 0.0 : redondear((totalCub / totalReq) * 100.0);
    }

    private String inferirRolPorTarea(String nombreTarea, EstadoEmergencia estado) {
        String lower = nombreTarea.toLowerCase();
        if (lower.contains("registrar")) return "OPERADOR_MUNICIPAL";
        if (lower.contains("lote") || lower.contains("convocatoria")) return "CENTRO_COORDINADOR";
        if (lower.contains("adjudic")) return "OPERADOR_MUNICIPAL";
        return inferirRolPorEstadoLocal(estado);
    }

    private String inferirRolPorEstadoLocal(EstadoEmergencia estado) {
        return switch (estado) {
            case REGISTRADA, CON_LOTES -> "CENTRO_COORDINADOR";
            case CONVOCATORIA_ABIERTA -> "REPRESENTANTE_ONG";
            case EVALUANDO, ADJUDICADA -> "OPERADOR_MUNICIPAL";
            case FINALIZADA -> "COMPLETADO";
        };
    }

    private String inferirTareaPorEstadoLocal(EstadoEmergencia estado) {
        return switch (estado) {
            case REGISTRADA -> "2. Generar Lotes de Necesidades";
            case CON_LOTES -> "3. Publicar Convocatoria Oficial";
            case CONVOCATORIA_ABIERTA -> "Recepción de Ofertas ONG";
            case EVALUANDO -> "Evaluación y Adjudicación Municipal";
            case ADJUDICADA -> "Ejecución y Cierre de Emergencia";
            case FINALIZADA -> "Caso Finalizado";
        };
    }

    private double redondear(double valor) {
        return Math.round(valor * 10.0) / 10.0;
    }
}