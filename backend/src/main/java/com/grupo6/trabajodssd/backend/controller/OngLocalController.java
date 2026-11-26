
package com.grupo6.trabajodssd.backend.controller;

import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.repositories.OngNacionalRepository;
import lombok.RequiredArgsConstructor;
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
                System.out.println("ERROR: No se recibió un token Bearer");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body("Token no proporcionado");
            }

            String token = authHeader.substring(7);
            String username = jwtUtil.extractUsername(token);

            System.out.println("Usuario extraído del JWT: " + username);

            return ongNacionalRepository.findByUsernameResponsable(username)
                    .map(ong -> {
                        System.out.println("ONG encontrada: " + ong.getNombre());
                        return ResponseEntity.ok(ong.getNombre());
                    })
                    .orElseGet(() -> {
                        System.out.println("No se encontró ONG para: " + username);
                        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                                .body("Sin ONG asignada");
                    });

        } catch (Exception e) {
            System.out.println("ERROR al consultar ONG vinculada:");
            e.printStackTrace();

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Token inválido");
        }
    }
}
