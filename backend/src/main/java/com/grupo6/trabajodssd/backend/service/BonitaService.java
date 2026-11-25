package com.grupo6.trabajodssd.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.log4j.Log4j2;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Service
@Log4j2
public class BonitaService {

    private final String BONITA_URL = "http://localhost:8080/bonita";
    private final RestTemplate rest = new RestTemplate();
    private final ObjectMapper json = new ObjectMapper();


    public HttpHeaders login(String username, String password) throws Exception {
        ResponseEntity<String> response = rest.postForEntity(BONITA_URL + "/loginservice", crearBodyLogin(username, password), String.class);
        return extraerToken(response);
    }

    public String iniciarProceso(HttpHeaders auth, String processName) throws Exception {
        String processId = obtenerIdProceso(auth, processName);
        return instanciarProceso(auth, processId);
    }

    public void completarTarea(HttpHeaders auth, String caseId, String taskName, String username) throws Exception {
        String taskId = buscarIdTarea(auth, caseId, taskName);
        String userId = buscarIdUsuario(auth, username);

        asignarTarea(auth, taskId, userId);
        ejecutarTarea(auth, taskId);
    }

    public void logout(HttpHeaders auth) {
        try {
            String url = BONITA_URL + "/logoutservice";
            rest.exchange(url, HttpMethod.GET, new HttpEntity<>(auth), String.class);
        } catch (Exception e) {
            System.out.println("No se pudo cerrar la sesión de Bonita: " + e.getMessage());
        }
    }

    public void actualizarVariableProceso(HttpHeaders auth, String caseId, String nombreVariable, String valor, String tipoJava) {
        String url = BONITA_URL + "/API/bpm/caseVariable/" + caseId + "/" + nombreVariable;

        String body = "{\"type\":\"" + tipoJava + "\", \"value\":\"" + valor + "\"}";

        rest.exchange(url, HttpMethod.PUT, new HttpEntity<>(body, auth), String.class);
    }


    public void actualizarVariableYCompletarTarea(
            String username,
            String password,
            String caseId,
            String nombreVariable,
            String valor,
            String taskName
    ) throws Exception {
        if (caseId == null || caseId.isBlank()) {
            log.warn("No se puede actualizar la variable '{}' ni avanzar la tarea '{}': caseId vacío.",
                    nombreVariable, taskName);
            return;
        }

        HttpHeaders auth = null;
        try {
            log.info("Autenticando en Bonita como '{}' para finalizar el caso {}", username, caseId);
            auth = login(username, password);
            actualizarVariableProceso(auth, caseId, nombreVariable, valor, "java.lang.String");
            completarTarea(auth, caseId, taskName, username);
            log.info("Variable '{}' actualizada y tarea '{}' completada en el caso {}.",
                    nombreVariable, taskName, caseId);
        } finally {
            if (auth != null) {
                logout(auth);
            }
        }
    }


    public void completarTareaCoordinador(String caseId, String taskName) throws Exception {
        if (caseId == null || caseId.trim().isEmpty()) {
            log.warn("No se puede avanzar la tarea '{}' en Bonita porque el caseId es nulo.", taskName);
            return;
        }

        HttpHeaders auth = null;
        try {
            log.info("Iniciando sesión en Bonita para avanzar la tarea '{}' en el caso {}", taskName, caseId);
            auth = login("john.coord", "1234");
            completarTarea(auth, caseId, taskName, "john.coord");
            log.info("Tarea '{}' completada exitosamente en Bonita para el caso {}", taskName, caseId);
        } finally {
            if (auth != null) {
                logout(auth);
            }
        }
    }

    public void finalizarActividadOferta(String caseId, String recursosJson) throws Exception {
        HttpHeaders authHeaders = null;
        try {
            authHeaders = login("carlos.ong", "1234");

            actualizarVariableProceso(
                    authHeaders,
                    caseId,
                    "recursosALiberarJson",
                    recursosJson,
                    "java.lang.String"
            );

            completarTarea(
                    authHeaders,
                    caseId,
                    "Marcar Actividades como Finalizadas",
                    "carlos.ong"
            );
        } finally {
            if (authHeaders != null) {
                logout(authHeaders);
            }
        }
    }

    public List<String> obtenerRolesUsuario(HttpHeaders auth, String username) throws Exception {
        String userId = buscarIdUsuario(auth, username);
        String url = BONITA_URL + "/API/identity/membership?p=0&c=50&f=user_id=" + userId + "&d=role_id";
        ResponseEntity<String> res = rest.exchange(url, HttpMethod.GET, new HttpEntity<>(auth), String.class);
        JsonNode root = json.readTree(res.getBody());

        List<String> roles = new ArrayList<>();
        if (root != null && root.isArray()) {
            for (JsonNode membership : root) {
                JsonNode roleNode = membership.get("role_id");
                if (roleNode != null && roleNode.hasNonNull("name")) {
                    roles.add(roleNode.get("name").asText());
                }
            }
        }
        return roles;
    }

    // =========================================================
    // MÉTODOS PRIVADOS
    // =========================================================

    private HttpEntity<MultiValueMap<String, String>> crearBodyLogin(String user, String pass) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("username", user);
        body.add("password", pass);
        body.add("redirect", "false");
        return new HttpEntity<>(body, headers);
    }

    private HttpHeaders extraerToken(ResponseEntity<String> response) throws Exception {
        if (response.getStatusCode() != HttpStatus.OK && response.getStatusCode() != HttpStatus.NO_CONTENT) {
            throw new Exception("Error de login en Bonita.");
        }
        String apiToken = "";
        List<String> cookies = response.getHeaders().get(HttpHeaders.SET_COOKIE);
        if (cookies != null) {
            for (String c : cookies) {
                if (c.contains("X-Bonita-API-Token")) {
                    apiToken = c.split(";")[0].split("=")[1];
                }
            }
        }
        HttpHeaders auth = new HttpHeaders();
        auth.setContentType(MediaType.APPLICATION_JSON);
        if (cookies != null) auth.addAll(HttpHeaders.COOKIE, cookies);
        auth.set("X-Bonita-API-Token", apiToken);
        return auth;
    }

    private String obtenerIdProceso(HttpHeaders auth, String processName) throws Exception {
        System.out.println(processName);
        String url = BONITA_URL + "/API/bpm/process?f=name=" + processName;
        ResponseEntity<String> res = rest.exchange(url, HttpMethod.GET, new HttpEntity<>(auth), String.class);
        JsonNode root = json.readTree(res.getBody());

        if (root == null)
            throw new Exception("No existe proceso en Bonita con el nombre: " + processName + ".");

        String rootId = root.get(0).get("id").asText();
        return rootId;
    }

    private String instanciarProceso(HttpHeaders auth, String processId) throws Exception {
        String url = BONITA_URL + "/API/bpm/process/" + processId + "/instantiation";
        ResponseEntity<String> res = rest.postForEntity(url, new HttpEntity<>("{}", auth), String.class);
        return json.readTree(res.getBody()).get("caseId").asText();
    }

    private String buscarIdTarea(HttpHeaders auth, String caseId, String taskName) throws Exception {
        String url = BONITA_URL + "/API/bpm/humanTask?f=caseId=" + caseId;
        for (int i = 0; i < 5; i++) {
            ResponseEntity<String> res = rest.exchange(url, HttpMethod.GET, new HttpEntity<>(auth), String.class);
            JsonNode root = json.readTree(res.getBody());

            JsonNode primeraDisponible = null;
            for (JsonNode task : root) {
                if (!"ready".equalsIgnoreCase(task.get("state").asText())) {
                    continue;
                }

                if (primeraDisponible == null) {
                    primeraDisponible = task;
                }

                String nombre = task.hasNonNull("name") ? task.get("name").asText() : "";
                if (taskName != null
                        && !taskName.isBlank()
                        && nombre.equalsIgnoreCase(taskName)) {
                    return task.get("id").asText();
                }
            }

            if (primeraDisponible != null) {
                return primeraDisponible.get("id").asText();
            }

            Thread.sleep(800);
        }
        throw new Exception("Tarea no encontrada");
    }

    private String buscarIdUsuario(HttpHeaders auth, String username) throws Exception {
        String url = BONITA_URL + "/API/identity/user?f=userName=" + username;
        ResponseEntity<String> res = rest.exchange(url, HttpMethod.GET, new HttpEntity<>(auth), String.class);
        return json.readTree(res.getBody()).get(0).get("id").asText();
    }

    private void asignarTarea(HttpHeaders auth, String taskId, String userId) {
        String url = BONITA_URL + "/API/bpm/humanTask/" + taskId;
        rest.exchange(url, HttpMethod.PUT, new HttpEntity<>("{\"assigned_id\":\"" + userId + "\"}", auth), String.class);
    }

    private void ejecutarTarea(HttpHeaders auth, String taskId) {
        String url = BONITA_URL + "/API/bpm/userTask/" + taskId + "/execution";
        rest.postForEntity(url, new HttpEntity<>("{}", auth), String.class);
    }
}