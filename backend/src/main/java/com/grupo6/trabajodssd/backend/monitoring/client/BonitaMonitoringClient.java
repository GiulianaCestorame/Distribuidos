package com.grupo6.trabajodssd.backend.monitoring.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.grupo6.trabajodssd.backend.auth.BonitaUserConnection;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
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
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class BonitaMonitoringClient {

    private final BonitaService bonitaService;
    private final JwtUtil jwtUtil;
    private final MonitoringProperties properties;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final DateTimeFormatter BONITA_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    public record BonitaLiveSnapshot(
            boolean connected,
            String statusMessage,
            Map<String, JsonNode> activeCasesById,
            Map<String, JsonNode> readyHumanTasksByCaseId,
            Map<String, JsonNode> waitingActivitiesByCaseId,
            List<JsonNode> completedFlowNodes
    ) {
        public static BonitaLiveSnapshot disconnected(String reason) {
            return new BonitaLiveSnapshot(false, reason, Map.of(), Map.of(), Map.of(), List.of());
        }
    }

    public BonitaLiveSnapshot fetchLiveSnapshot(String authHeader) {
        HttpHeaders bonitaHeaders = null;
        try {
            String[] creds = resolveCredentials(authHeader);
            bonitaHeaders = bonitaService.login(creds[0], creds[1]);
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

            List<JsonNode> completedNodes = getArray(bonitaHeaders,
                    baseUrl + "/API/bpm/archivedFlowNode?p=0&c=500&f=state=completed");

            return new BonitaLiveSnapshot(
                    true,
                    "Conectado a Bonita BPM (" + activeCases.size() + " casos activos)",
                    casesById,
                    tasksByCaseId,
                    waitingByCaseId,
                    completedNodes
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

    private String[] resolveCredentials(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String token = authHeader.substring(7);
                String user = jwtUtil.extractUsername(token);
                String pass = jwtUtil.extractPassword(token);
                if (user != null && pass != null) {
                    return new String[]{user, pass};
                }
            } catch (Exception ignored) {
            }
        }
        return BonitaUserConnection.getBonitaUser("admin");
    }
}