package com.grupo6.trabajodssd.backend.service;

import com.grupo6.trabajodssd.backend.dto.RecursoInventarioDto;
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
        String token = obtenerToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);

        HttpEntity<Void> entity = new HttpEntity<>(headers);

        RecursoInventarioDto[] recursos = restTemplate.exchange(
                apiCloudUrl + "/api/recursos",
                HttpMethod.GET,
                entity,
                RecursoInventarioDto[].class
        ).getBody();

        if (recursos == null) {
            return List.of();
        }

        return Arrays.asList(recursos);
    }

    private String obtenerToken() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, String> body = Map.of(
                "username", username,
                "password", password
        );

        HttpEntity<Map<String, String>> entity =
                new HttpEntity<>(body, headers);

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