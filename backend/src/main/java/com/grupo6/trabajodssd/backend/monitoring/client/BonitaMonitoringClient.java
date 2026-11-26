package com.grupo6.trabajodssd.backend.monitoring.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.util.stream.Collectors;
import com.grupo6.trabajodssd.backend.monitoring.config.MonitoringProperties;
import com.grupo6.trabajodssd.backend.service.BonitaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Comparator;

@Slf4j
@Component
@RequiredArgsConstructor
public class BonitaMonitoringClient {

    private final BonitaService bonitaService;
    private final MonitoringProperties properties;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final DateTimeFormatter BONITA_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    private static final DateTimeFormatter BONITA_DATE_FORMATTER = new DateTimeFormatterBuilder()
            .appendPattern("yyyy-MM-dd HH:mm:ss")
            .appendOptional(new DateTimeFormatterBuilder()
                    .appendFraction(ChronoField.MILLI_OF_SECOND, 1, 3, true)
                    .toFormatter())
            .toFormatter();

    private LocalDateTime parseBonitaDateSafe(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return LocalDateTime.parse(raw.trim(), BONITA_DATE_FORMATTER);
        } catch (Exception e) {
            try {
                return java.time.OffsetDateTime.parse(raw.trim()).toLocalDateTime();
            } catch (Exception ignored) {
                return null;
            }
        }
    }

    public record BonitaLiveSnapshot(
            boolean connected,
            String statusMessage,
            Map<String, JsonNode> activeCasesById,
            Map<String, JsonNode> readyHumanTasksByCaseId,
            Map<String, JsonNode> waitingActivitiesByCaseId,
            List<CompletedActivityDuration> completedActivityDurations
    ) {
        public static BonitaLiveSnapshot disconnected(String reason) {
            return new BonitaLiveSnapshot(false, reason, Map.of(), Map.of(), Map.of(), List.of());
        }
    }

    public record ArchivedCaseSummary(
            String originalCaseId,
            LocalDateTime startDate,
            LocalDateTime endDate
    ) {}

    public record CaseProcessAnalytics(
            String caseId,
            LocalDateTime firstPublishDate,
            LocalDateTime adjudicationDate,
            int publishCount,
            int reopeningsCount
    ) {
        public boolean hadReopening() {
            return reopeningsCount > 0 || publishCount > 1;
        }
    }

    public record CompletedActivityDuration(
            String caseId,
            String activityName,
            double durationMinutes
    ) {}

    public record BonitaHistoricalSnapshot(
            boolean connected,
            Map<String, ArchivedCaseSummary> archivedCasesByOriginalId,
            Map<String, CaseProcessAnalytics> analyticsByCaseId
    ) {
        public static BonitaHistoricalSnapshot disconnected() {
            return new BonitaHistoricalSnapshot(false, Map.of(), Map.of());
        }
    }

    public BonitaLiveSnapshot fetchLiveSnapshot(String authHeader) {
        HttpHeaders bonitaHeaders = null;
        try {
            bonitaHeaders = bonitaService.loginTecnico();
            String baseUrl = properties.getBonita().getUrl();

            String processId = resolveProcessDefinitionId(bonitaHeaders, baseUrl);

            String caseUrl = processId != null
                    ? baseUrl + "/API/bpm/case?p=0&c=200&f=processDefinitionId=" + processId
                    : baseUrl + "/API/bpm/case?p=0&c=200";
            List<JsonNode> activeCases = getArray(bonitaHeaders, caseUrl);
            Map<String, JsonNode> casesById = indexByField(activeCases, "id");

            List<JsonNode> readyTasks = getArray(bonitaHeaders,
                    baseUrl + "/API/bpm/humanTask?p=0&c=200&f=state=ready");
            Map<String, JsonNode> tasksByCaseId = indexByField(readyTasks, "caseId");

            List<JsonNode> waitingActivities = getArray(bonitaHeaders,
                    baseUrl + "/API/bpm/activity?p=0&c=200&f=state=waiting");
            Map<String, JsonNode> waitingByCaseId = indexByField(waitingActivities, "caseId");

            List<JsonNode> allArchivedCompleted = getArray(bonitaHeaders,
                    baseUrl + "/API/bpm/archivedFlowNode?p=0&c=500&f=state=completed");

            Map<String, List<JsonNode>> nodesByRootCase = allArchivedCompleted.stream()
                    .collect(Collectors.groupingBy(n -> {
                        String rootId = textOrNull(n, "rootContainerId");
                        return (rootId != null && !rootId.isBlank()) ? rootId : n.path("caseId").asText("");
                    }));

            List<CompletedActivityDuration> activityDurations = new ArrayList<>();
            for (JsonNode activeCase : activeCases) {
                String cId = textOrNull(activeCase, "id");
                if (cId == null) continue;

                LocalDateTime caseStart = parseBonitaDateSafe(textOrNull(activeCase, "start"));
                List<JsonNode> caseNodes = nodesByRootCase.getOrDefault(cId, List.of());

                activityDurations.addAll(extractCaseActivityDurations(cId, caseStart, caseNodes));
            }

            log.info("BAM Bonita -> casos activos: {}, nodos archivados: {}, tareas humanas medidas: {}",
                    activeCases.size(), allArchivedCompleted.size(), activityDurations.size());

            return new BonitaLiveSnapshot(
                    true,
                    "Conectado a Bonita BPM (" + activeCases.size() + " casos activos)",
                    casesById,
                    tasksByCaseId,
                    waitingByCaseId,
                    activityDurations
            );
        } catch (Exception e) {
            log.warn("No se pudo consultar la API REST de Bonita para BAM: {}", e.getMessage());
            return BonitaLiveSnapshot.disconnected("Bonita BPM no disponible: " + e.getMessage());
        } finally {
            if (bonitaHeaders != null) {
                bonitaService.logout(bonitaHeaders);
            }
        }
    }

    private List<CompletedActivityDuration> extractCaseActivityDurations(
            String caseId, LocalDateTime caseStart, List<JsonNode> completedNodes) {

        List<JsonNode> sorted = new ArrayList<>(completedNodes);
        sorted.sort(Comparator
                .comparing((JsonNode n) -> parseBonitaDateSafe(textOrNull(n, "reached_state_date")),
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparingLong(n -> n.path("id").asLong(0L)));

        LocalDateTime cursor = caseStart;
        List<CompletedActivityDuration> results = new ArrayList<>();

        for (JsonNode node : sorted) {
            LocalDateTime end = parseBonitaDateSafe(textOrNull(node, "reached_state_date"));

            double durationMin = 0.0;
            if (cursor != null && end != null && !end.isBefore(cursor)) {
                durationMin = Duration.between(cursor, end).toMillis() / 60000.0;
            }

            if (end != null) {
                cursor = end;
            }

            String type = node.path("type").asText("");
            if (type.contains("USER_TASK") || type.contains("HUMAN_TASK")) {
                String nombre = node.path("displayName").asText(node.path("name").asText("Actividad"));
                results.add(new CompletedActivityDuration(caseId, nombre, durationMin));
            }
        }

        return results;
    }

    public LocalDateTime parseBonitaDate(String rawDate) {
        if (rawDate == null || rawDate.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(rawDate.trim(), BONITA_DATE_FORMAT);
        } catch (Exception ignored) {
            try {
                return OffsetDateTime.parse(rawDate.trim()).toLocalDateTime();
            } catch (Exception e) {
                return null;
            }
        }
    }

    public double calculateNodeDurationMinutes(JsonNode node) {
        LocalDateTime start = parseBonitaDate(textOrNull(node, "last_update_date"));
        LocalDateTime reached = parseBonitaDate(textOrNull(node, "reached_state_date"));
        if (start != null && reached != null && !reached.isBefore(start)) {
            return Math.max(0.1, Duration.between(start, reached).toSeconds() / 60.0);
        }
        return 1.0;
    }

    public BonitaHistoricalSnapshot fetchHistoricalSnapshot(String authHeader) {
        HttpHeaders bonitaHeaders = null;
        try {
            bonitaHeaders = bonitaService.loginTecnico();
            String baseUrl = properties.getBonita().getUrl();

            List<JsonNode> archivedCases = getArray(bonitaHeaders, baseUrl + "/API/bpm/archivedCase?p=0&c=500");
            Map<String, ArchivedCaseSummary> archivedMap = new HashMap<>();
            for (JsonNode ac : archivedCases) {
                String originalId = textOrNull(ac, "sourceObjectId");
                if (originalId != null) {
                    archivedMap.put(originalId, new ArchivedCaseSummary(
                            originalId,
                            parseBonitaDate(textOrNull(ac, "start")),
                            parseBonitaDate(textOrNull(ac, "end_date"))
                    ));
                }
            }

            List<JsonNode> completedNodes = getArray(bonitaHeaders,
                    baseUrl + "/API/bpm/archivedFlowNode?p=0&c=1000&f=state=completed");

            Map<String, List<JsonNode>> nodesByCase = new HashMap<>();
            for (JsonNode node : completedNodes) {
                String cId = textOrNull(node, "rootContainerId");
                if (cId == null) cId = textOrNull(node, "caseId");
                if (cId != null) {
                    nodesByCase.computeIfAbsent(cId, k -> new ArrayList<>()).add(node);
                }
            }

            String publishTaskName = properties.getBonita().getPublishTaskName().toLowerCase();
            String adjKeyword = properties.getBonita().getAdjudicationTaskKeyword().toLowerCase();

            Map<String, CaseProcessAnalytics> analyticsMap = new HashMap<>();
            for (Map.Entry<String, List<JsonNode>> entry : nodesByCase.entrySet()) {
                String cId = entry.getKey();
                LocalDateTime firstPublish = null;
                LocalDateTime adjudicationDate = null;
                int publishCount = 0;

                for (JsonNode n : entry.getValue()) {
                    String name = n.path("name").asText("").toLowerCase();
                    String display = n.path("displayName").asText("").toLowerCase();
                    LocalDateTime reached = parseBonitaDate(textOrNull(n, "reached_state_date"));

                    if (name.contains(publishTaskName) || display.contains(publishTaskName)) {
                        publishCount++;
                        if (reached != null && (firstPublish == null || reached.isBefore(firstPublish))) {
                            firstPublish = reached;
                        }
                    }
                    if (name.contains(adjKeyword) || display.contains(adjKeyword)) {
                        if (reached != null && (adjudicationDate == null || reached.isAfter(adjudicationDate))) {
                            adjudicationDate = reached;
                        }
                    }
                }

                int reopenings = Math.max(0, publishCount - 1);
                analyticsMap.put(cId, new CaseProcessAnalytics(
                        cId, firstPublish, adjudicationDate, publishCount, reopenings
                ));
            }

            return new BonitaHistoricalSnapshot(true, archivedMap, analyticsMap);
        } catch (Exception e) {
            log.warn("No se pudo obtener histórico de Bonita para BI: {}", e.getMessage());
            return BonitaHistoricalSnapshot.disconnected();
        } finally {
            if (bonitaHeaders != null) {
                bonitaService.logout(bonitaHeaders);
            }
        }
    }

    private String resolveProcessDefinitionId(HttpHeaders headers, String baseUrl) {
        try {
            String encodedName = URLEncoder.encode(properties.getBonita().getProcessName(), StandardCharsets.UTF_8);
            List<JsonNode> processes = getArray(headers, baseUrl + "/API/bpm/process?p=0&c=10&f=name=" + encodedName);
            if (!processes.isEmpty()) {
                return processes.get(0).path("id").asText(null);
            }
        } catch (Exception e) {
            log.debug("No se pudo filtrar por processDefinitionId: {}", e.getMessage());
        }
        return null;
    }

    private List<JsonNode> getArray(HttpHeaders headers, String url) throws Exception {
        ResponseEntity<String> res = restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), String.class);
        JsonNode root = objectMapper.readTree(res.getBody());
        List<JsonNode> list = new ArrayList<>();
        if (root != null && root.isArray()) {
            root.forEach(list::add);
        }
        return list;
    }

    private Map<String, JsonNode> indexByField(List<JsonNode> nodes, String fieldName) {
        Map<String, JsonNode> map = new HashMap<>();
        for (JsonNode node : nodes) {
            String key = textOrNull(node, fieldName);
            if (key != null) {
                map.putIfAbsent(key, node);
            }
        }
        return map;
    }

    private String textOrNull(JsonNode node, String field) {
        if (node == null || !node.hasNonNull(field)) return null;
        String val = node.get(field).asText();
        return val.isBlank() ? null : val;
    }
}