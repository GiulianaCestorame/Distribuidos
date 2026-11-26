package com.grupo6.trabajodssd.backend.service;

import com.grupo6.trabajodssd.backend.dto.OngNacionalDto;
import com.grupo6.trabajodssd.backend.dto.RecursoInventarioDto;
import com.grupo6.trabajodssd.backend.models.OngNacional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class InventarioNacionalService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${api.cloud.url:http://localhost:8083}")
    private String apiCloudUrl;

    @Value("${api.cloud.username:admin}")
    private String username;

    @Value("${api.cloud.password:admin123}")
    private String password;

    public List<RecursoInventarioDto> listarRecursos() {
        try {
            String token = obtenerToken();

            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(token);

            var entity = new HttpEntity<>(headers);

            RecursoInventarioDto[] recursos = restTemplate.exchange(
                    apiCloudUrl + "/api/recursos",
                    HttpMethod.GET,
                    entity,
                    RecursoInventarioDto[].class
            ).getBody();

            return recursos != null ? Arrays.asList(recursos) : List.of();
        } catch (Exception e) {
            log.error("No se pudo obtener el inventario desde API Cloud ({}): {}", apiCloudUrl, e.getMessage());
            return List.of();
        }
    }

    public void validarDisponibilidadRecurso(Long recursoNacionalId, Integer cantidadSolicitada) {
        if (recursoNacionalId == null || cantidadSolicitada == null) {
            return;
        }

        List<RecursoInventarioDto> recursos;
        try {
            recursos = listarRecursos();
        } catch (Exception e) {
            log.warn("No se pudo validar stock en API Cloud (se continúa en modo tolerante a fallos): {}", e.getMessage());
            return;
        }

        RecursoInventarioDto recurso = recursos.stream()
                .filter(r -> r.id() != null && r.id().equals(recursoNacionalId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "El recurso nacional con ID " + recursoNacionalId + " no existe en el Sistema Nacional."
                ));

        if ("BLOQUEADO".equalsIgnoreCase(recurso.estado()) || "AGOTADO".equalsIgnoreCase(recurso.estado())) {
            throw new IllegalStateException(
                    "El recurso '" + recurso.tipoRecurso() + "' (" + recurso.ongNombre() + ") no se encuentra disponible (estado: " + recurso.estado() + ")."
            );
        }

        int disponible = recurso.cantidadDisponible() != null ? recurso.cantidadDisponible() : 0;
        if (disponible < cantidadSolicitada) {
            throw new IllegalStateException(
                    "Stock insuficiente en el Sistema Nacional para '" + recurso.tipoRecurso()
                            + "'. Disponible: " + disponible + ", ofrecido: " + cantidadSolicitada + "."
            );
        }
    }

    public List<OngNacionalDto> listarOngsHabilitadas() {
        try {
            String token = obtenerToken();
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(token);
            var entity = new HttpEntity<>(headers);

            OngNacionalDto[] ongs = restTemplate.exchange(
                    apiCloudUrl + "/api/ongs/available",
                    HttpMethod.GET,
                    entity,
                    OngNacionalDto[].class
            ).getBody();

            return ongs != null ? Arrays.asList(ongs) : List.of();
        } catch (Exception e) {
            log.warn("No se pudo obtener el listado de ONGs desde API Cloud: {}", e.getMessage());
            return List.of();
        }
    }

    public Map<?, ?> registrarOngEnCloud(String cuit, String nombre, String nivelCertificacion) {
        String token = obtenerToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);

        Map<String, String> body = Map.of(
                "cuit", cuit.trim(),
                "nombre", nombre.trim(),
                "nivelCertificacion", nivelCertificacion.trim().toUpperCase()
        );

        var entity = new HttpEntity<>(body, headers);

        return restTemplate.postForObject(
                apiCloudUrl + "/api/ongs/register",
                entity,
                Map.class
        );
    }

    public ValidacionOngService.ResultadoEvaluacion validarOngEnSistemaNacional(
            OngNacional ong,
            Long loteId,
            String tipoRecurso,
            Integer cantidad,
            ValidacionOngService fallbackService
    ) {
        try {
            String token = obtenerToken();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(token);

            List<OngNacionalDto> ongsCloud = listarOngsHabilitadas();
            Long ongCloudId = ongsCloud.stream()
                    .filter(o -> (o.cuit() != null && o.cuit().equalsIgnoreCase(ong.getCuit()))
                            || (o.nombre() != null && o.nombre().equalsIgnoreCase(ong.getNombre())))
                    .map(OngNacionalDto::id)
                    .findFirst()
                    .orElse(null);

            if (ongCloudId != null) {
                Map<String, Object> body = Map.of(
                        "ongId", ongCloudId,
                        "loteId", loteId != null ? loteId : 1L,
                        "tipoRecurso", tipoRecurso != null ? tipoRecurso : "GENERAL",
                        "cantidad", cantidad != null ? cantidad : 1
                );

                Map<?, ?> res = restTemplate.postForObject(
                        apiCloudUrl + "/api/ongs/validar",
                        new HttpEntity<>(body, headers),
                        Map.class
                );

                if (res != null) {
                    Integer competencia = res.get("nivelCompetencia") instanceof Number n ? n.intValue() : 1;
                    String riesgo = res.get("nivelRiesgo") != null ? res.get("nivelRiesgo").toString() : "BAJO";
                    boolean habilitada = Boolean.TRUE.equals(res.get("habilitada"));
                    String obs = res.get("observaciones") != null
                            ? res.get("observaciones").toString()
                            : "Validada por Sistema Nacional";
                    return new ValidacionOngService.ResultadoEvaluacion(competencia, riesgo, habilitada, obs);
                }
            }
        } catch (Exception e) {
            log.warn("API-Cloud no disponible para validar ONG '{}', usando evaluación local: {}",
                    ong.getNombre(), e.getMessage());
        }
        return fallbackService.evaluarOng(ong);
    }

    public void bloquearRecursoEnCloud(Long recursoId, Integer cantidad) {
        if (recursoId == null || cantidad == null || cantidad <= 0) {
            return;
        }

        String token = obtenerToken();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);

        Map<String, Object> body = Map.of(
                "recursoId", recursoId,
                "cantidad", cantidad
        );

        var entity = new HttpEntity<>(body, headers);

        restTemplate.postForEntity(
                apiCloudUrl + "/api/recursos/bloquear",
                entity,
                String.class
        );
        log.info("Recurso ID {} bloqueado en API Cloud (cantidad comprometida: {}).", recursoId, cantidad);
    }

    public void liberarRecursos(List<?> recursosALiberar) {
        if (recursosALiberar == null || recursosALiberar.isEmpty()) {
            return;
        }

        try {
            String token = obtenerToken();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(token);

            for (Object item : recursosALiberar) {
                var entity = new HttpEntity<>(item, headers);
                restTemplate.postForEntity(
                        apiCloudUrl + "/api/recursos/liberar",
                        entity,
                        String.class
                );
            }
            log.info("Recursos liberados individualmente en API Cloud: {}", recursosALiberar);
        } catch (Exception e) {
            log.warn("No se pudieron liberar recursos directamente en API Cloud: {}", e.getMessage());
        }
    }

    private String obtenerToken() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, String> body = Map.of(
                "username", username,
                "password", password
        );

        var entity = new HttpEntity<>(body, headers);

        Map<?, ?> response = restTemplate.postForObject(
                apiCloudUrl + "/api/auth/login",
                entity,
                Map.class
        );

        if (response == null || response.get("token") == null) {
            throw new IllegalStateException(
                    "La API nacional no devolvió un token de autenticación."
            );
        }

        return response.get("token").toString();
    }
}