package com.grupo6.trabajodssd.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@Log4j2
public class BonitaService {

    @Value("${bonita.url:http://localhost:8080/bonita}")
    private String bonitaUrl;

    @Value("${bonita.technical.username:install}")
    private String technicalUsername;

    @Value("${bonita.technical.password:install}")
    private String technicalPassword;

    private final RestTemplate rest = new RestTemplate();
    private final ObjectMapper json = new ObjectMapper();

    public String getBonitaUrl() {
        return bonitaUrl;
    }

    public HttpHeaders login(String username, String password) throws Exception {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException("Credenciales de Bonita requeridas para autenticar la operación.");
        }
        ResponseEntity<String> response = rest.postForEntity(
                bonitaUrl + "/loginservice",
                crearBodyLogin(username, password),
                String.class
        );
        return extraerToken(response);
    }

    public HttpHeaders loginTecnico() throws Exception {
        return login(technicalUsername, technicalPassword);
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
            rest.exchange(bonitaUrl + "/logoutservice", HttpMethod.GET, new HttpEntity<>(auth), String.class);
        } catch (Exception e) {
            log.warn("No se pudo cerrar la sesión de Bonita: {}", e.getMessage());
        }
    }

    public void actualizarVariableProceso(HttpHeaders auth, String caseId, String nombreVariable, String valor, String tipoJava) throws Exception {
        String url = bonitaUrl + "/API/bpm/caseVariable/" + caseId + "/" + nombreVariable;
        String body = json.writeValueAsString(Map.of(
                "type", tipoJava,
                "value", valor
        ));
        rest.exchange(url, HttpMethod.PUT, new HttpEntity<>(body, auth), String.class);
    }

    // Exclusivo para callbacks automáticos sin sesión HTTP (ej. temporizador de Bonita)
    public void actualizarVariableComoSistema(String caseId, String nombreVariable, String valor, String tipoJava) throws Exception {
        if (caseId == null || caseId.isBlank()) return;
        HttpHeaders auth = null;
        try {
            auth = login(technicalUsername, technicalPassword);
            actualizarVariableProceso(auth, caseId, nombreVariable, valor, tipoJava);
        } finally {
            if (auth != null) logout(auth);
        }
    }

    public List<String> obtenerRolesUsuario(HttpHeaders auth, String username) throws Exception {
        String userId = buscarIdUsuario(auth, username);
        String url = bonitaUrl + "/API/identity/membership?p=0&c=50&f=user_id=" + userId + "&d=role_id";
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

    public void actualizarVariableYCompletarTarea(
            String username,
            String password,
            String caseId,
            String nombreVariable,
            String valor,
            String taskName
    ) throws Exception {
        if (caseId == null || caseId.isBlank()) return;

        HttpHeaders auth = null;
        try {
            auth = login(username, password);
            actualizarVariableProceso(auth, caseId, nombreVariable, valor, "java.lang.String");
            completarTarea(auth, caseId, taskName, username);
        } finally {
            if (auth != null) logout(auth);
        }
    }

    public void actualizarVariableCaso(
            String caseId,
            String nombreVariable,
            String valor,
            String tipoJava,
            String username,
            String password
    ) throws Exception {
        if (caseId == null || caseId.isBlank()) return;

        HttpHeaders auth = null;
        try {
            auth = login(username, password);
            actualizarVariableProceso(auth, caseId, nombreVariable, valor, tipoJava);
        } finally {
            if (auth != null) logout(auth);
        }
    }

    public void actualizarVariableBooleana(String caseId, String nombreVariable, boolean valor, String username, String password) {
        if (caseId == null || caseId.isBlank()) return;
        HttpHeaders auth = null;
        try {
            auth = login(username, password);
            actualizarVariableProceso(auth, caseId, nombreVariable, String.valueOf(valor), "java.lang.Boolean");
        } catch (Exception e) {
            log.warn("No se pudo actualizar '{}' en Bonita para caseId {}: {}", nombreVariable, caseId, e.getMessage());
        } finally {
            if (auth != null) logout(auth);
        }
    }

    public boolean tieneTareaPendiente(String caseId, String taskName, String username, String password) {
        if (caseId == null || caseId.isBlank()) return false;
        HttpHeaders auth = null;
        try {
            auth = login(username, password);
            buscarIdTareaExacta(auth, caseId, taskName, 1);
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            if (auth != null) logout(auth);
        }
    }

    public void completarMonitoreoTerreno(String caseId, String username, String password) throws Exception {
        HttpHeaders auth = null;
        try {
            auth = login(username, password);
            completarTarea(auth, caseId, "7. Monitorear Ejecución en Terreno", username);
            log.info("Tarea '7. Monitorear Ejecución en Terreno' completada en Bonita para caseId {} por {}", caseId, username);
        } finally {
            if (auth != null) logout(auth);
        }
    }

    public boolean completarTareaSiExiste(String caseId, String taskName, String username, String password) {
        if (caseId == null || caseId.isBlank()) return false;
        HttpHeaders auth = null;
        try {
            auth = login(username, password);
            String taskId = buscarIdTareaExacta(auth, caseId, taskName, 2);
            String userId = buscarIdUsuario(auth, username);
            asignarTarea(auth, taskId, userId);
            ejecutarTarea(auth, taskId);
            log.info("Tarea '{}' completada en Bonita para caseId {} por {}.", taskName, caseId, username);
            return true;
        } catch (Exception e) {
            log.debug("Tarea '{}' no pendiente o no disponible en caseId {}: {}", taskName, caseId, e.getMessage());
            return false;
        } finally {
            if (auth != null) logout(auth);
        }
    }

    public boolean estaOnline() {
        try {
            ResponseEntity<String> res = rest.getForEntity(bonitaUrl + "/login.jsp", String.class);
            return res.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            return false;
        }
    }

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
        String url = bonitaUrl + "/API/bpm/process?p=0&c=10&f=name=" + processName + "&f=activationState=ENABLED";
        ResponseEntity<String> res = rest.exchange(url, HttpMethod.GET, new HttpEntity<>(auth), String.class);
        JsonNode root = json.readTree(res.getBody());

        if (root == null || !root.isArray() || root.isEmpty()) {
            throw new Exception("No existe un proceso habilitado en Bonita con el nombre: " + processName + ".");
        }
        return root.get(0).get("id").asText();
    }

    private String instanciarProceso(HttpHeaders auth, String processId) throws Exception {
        String url = bonitaUrl + "/API/bpm/process/" + processId + "/instantiation";
        ResponseEntity<String> res = rest.postForEntity(url, new HttpEntity<>("{}", auth), String.class);
        return json.readTree(res.getBody()).get("caseId").asText();
    }

    private String buscarIdTarea(HttpHeaders auth, String caseId, String taskName) throws Exception {
        return buscarIdTareaExacta(auth, caseId, taskName, 5);
    }

    private String buscarIdTareaExacta(HttpHeaders auth, String caseId, String taskName, int intentos) throws Exception {
        String url = bonitaUrl + "/API/bpm/humanTask?f=rootCaseId=" + caseId;
        for (int i = 0; i < intentos; i++) {
            ResponseEntity<String> res = rest.exchange(url, HttpMethod.GET, new HttpEntity<>(auth), String.class);
            JsonNode root = json.readTree(res.getBody());

            for (JsonNode task : root) {
                if (!"ready".equalsIgnoreCase(task.path("state").asText())) {
                    continue;
                }

                String nombre = task.path("name").asText("");
                if (taskName == null || taskName.isBlank() || nombre.trim().equalsIgnoreCase(taskName.trim())) {
                    return task.get("id").asText();
                }
            }

            if (i < intentos - 1) {
                Thread.sleep(700);
            }
        }
        throw new Exception("Tarea '" + taskName + "' no encontrada o aún no disponible para caseId=" + caseId);
    }

    private String buscarIdUsuario(HttpHeaders auth, String username) throws Exception {
        try {
            ResponseEntity<String> sessionRes = rest.exchange(
                    bonitaUrl + "/API/system/session/unusedId",
                    HttpMethod.GET,
                    new HttpEntity<>(auth),
                    String.class
            );
            JsonNode sessionNode = json.readTree(sessionRes.getBody());
            if (sessionNode.hasNonNull("user_name")
                    && sessionNode.get("user_name").asText().equalsIgnoreCase(username)
                    && sessionNode.hasNonNull("user_id")) {
                return sessionNode.get("user_id").asText();
            }
        } catch (Exception ignored) {
        }

        String url = bonitaUrl + "/API/identity/user?f=userName=" + username;
        ResponseEntity<String> res = rest.exchange(url, HttpMethod.GET, new HttpEntity<>(auth), String.class);
        return json.readTree(res.getBody()).get(0).get("id").asText();
    }

    private void asignarTarea(HttpHeaders auth, String taskId, String userId) {
        String url = bonitaUrl + "/API/bpm/humanTask/" + taskId;
        rest.exchange(url, HttpMethod.PUT, new HttpEntity<>("{\"assigned_id\":\"" + userId + "\"}", auth), String.class);
    }

    private void ejecutarTarea(HttpHeaders auth, String taskId) {
        String url = bonitaUrl + "/API/bpm/userTask/" + taskId + "/execution";
        rest.postForEntity(url, new HttpEntity<>("{}", auth), String.class);
    }
}