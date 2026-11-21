package com.grupo6.trabajodssd.backend.monitoring.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Slf4j
@Component
public class CloudMonitoringClient {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${api.cloud.url:http://localhost:8083}")
    private String apiCloudUrl;

    @Value("${api.cloud.username:admin}")
    private String username;

    @Value("${api.cloud.password:admin123}")
    private String password;

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CloudRecurso(
            Long id,
            Long ongId,
            String ongNombre,
            String tipoRecurso,
            Integer cantidadTotal,
            Integer cantidadComprometida,
            Integer cantidadDisponible,
            String estado
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CloudOng(
            Long id,
            String cuit,
            String nombre,
            String nivelCertificacion,
            String estado
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CloudValidacion(
            Long recursoId,
            String tipoRecurso,
            Integer nivelCompetencia,
            String nivelRiesgo,
            boolean habilitada,
            String observaciones
    ) {}

    public record CloudSnapshot(
            boolean connected,
            List<CloudRecurso> recursos,
            Map<Long, CloudValidacion> validacionesPorOngId,
            Map<String, Long> comprometidoPorOngNombre
    ) {
        public static CloudSnapshot disconnected() {
            return new CloudSnapshot(false, List.of(), Map.of(), Map.of());
        }
    }

    public CloudSnapshot fetchCloudSnapshot() {
        try {
            String token = loginCloud();
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(token);
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Void> getEntity = new HttpEntity<>(headers);

            // 1. Obtener todos los recursos nacionales
            CloudRecurso[] recursosArr = restTemplate.exchange(
                    apiCloudUrl + "/api/recursos",
                    HttpMethod.GET,
                    getEntity,
                    CloudRecurso[].class
            ).getBody();
            List<CloudRecurso> recursos = recursosArr != null ? Arrays.asList(recursosArr) : List.of();

            // 2. Obtener ONGs habilitadas
            CloudOng[] ongsArr = restTemplate.exchange(
                    apiCloudUrl + "/api/ongs/available",
                    HttpMethod.GET,
                    getEntity,
                    CloudOng[].class
            ).getBody();
            List<CloudOng> ongs = ongsArr != null ? Arrays.asList(ongsArr) : List.of();

            // 3. Reunir todos los ongId únicos (de ONGs disponibles + recursos) y validar cada uno
            Set<Long> ongIds = new LinkedHashSet<>();
            ongs.forEach(o -> { if (o.id() != null) ongIds.add(o.id()); });
            recursos.forEach(r -> { if (r.ongId() != null) ongIds.add(r.ongId()); });

            Map<Long, CloudValidacion> validaciones = new HashMap<>();
            for (Long ongId : ongIds) {
                try {
                    Map<String, Object> reqBody = Map.of(
                            "ongId", ongId,
                            "loteId", 1L,
                            "tipoRecurso", "GENERAL",
                            "cantidad", 1
                    );
                    CloudValidacion val = restTemplate.postForObject(
                            apiCloudUrl + "/api/ongs/validar",
                            new HttpEntity<>(reqBody, headers),
                            CloudValidacion.class
                    );
                    if (val != null) {
                        validaciones.put(ongId, val);
                    }
                } catch (Exception ex) {
                    log.debug("No se pudo validar ONG ID {} en API-Cloud: {}", ongId, ex.getMessage());
                }
            }

            // 4. Sumar cantidad comprometida por ONG para cruzar con KPI 3
            Map<String, Long> comprometidoPorOng = new HashMap<>();
            for (CloudRecurso r : recursos) {
                if (r.ongNombre() != null && r.cantidadComprometida() != null) {
                    comprometidoPorOng.merge(r.ongNombre(), r.cantidadComprometida().longValue(), Long::sum);
                }
            }

            return new CloudSnapshot(true, recursos, validaciones, comprometidoPorOng);
        } catch (Exception e) {
            log.warn("API-Cloud (puerto 8083) no disponible para métricas BI: {}", e.getMessage());
            return CloudSnapshot.disconnected();
        }
    }

    private String loginCloud() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<String, String> body = Map.of("username", username, "password", password);
        Map<?, ?> response = restTemplate.postForObject(
                apiCloudUrl + "/api/auth/login",
                new HttpEntity<>(body, headers),
                Map.class
        );
        if (response == null || response.get("token") == null) {
            throw new IllegalStateException("API-Cloud no devolvió token JWT");
        }
        return response.get("token").toString();
    }
}