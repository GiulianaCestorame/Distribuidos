package com.grupo6.trabajodssd.backend.controller;

import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.models.EstadoOng;
import com.grupo6.trabajodssd.backend.repositories.OngNacionalRepository;
import com.grupo6.trabajodssd.backend.dto.OngNacionalDto;
import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/ongs")
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:5173")
public class OngLocalController {

    private final OngNacionalRepository ongNacionalRepository;
    private final JwtUtil jwtUtil;

    @GetMapping("/mi-ong")
    public ResponseEntity<String> obtenerMiOng(
            @RequestHeader(value = "Authorization", required = false)
            String authHeader) {

        try {
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body("Token no proporcionado");
            }

            String token = authHeader.substring(7);
            String username = jwtUtil.extractUsername(token);

            return ongNacionalRepository.findByUsernameResponsable(username)
                    .map(ong -> ResponseEntity.ok(ong.getNombre()))
                    .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                            .body("Sin ONG asignada"));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Token inválido");
        }
    }

    @GetMapping("/habilitadas")
    public ResponseEntity<List<OngNacionalDto>> listarOngsHabilitadas() {
        List<OngNacionalDto> ongs = ongNacionalRepository
                .findByEstado(EstadoOng.HABILITADA)
                .stream()
                .map(ong -> new OngNacionalDto(
                        ong.getId(),
                        ong.getCuit(),
                        ong.getNombre(),
                        ong.getNivelCertificacion(),
                        ong.getEstado().name(),
                        ong.getUsernameResponsable()
                ))
                .toList();
        return ResponseEntity.ok(ongs);
    }
}
