package com.grupo6.trabajodssd.backend.auth;

import com.grupo6.trabajodssd.backend.dto.JwtRequest;
import com.grupo6.trabajodssd.backend.dto.JwtResponse;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.service.BonitaService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "http://localhost:5173")
public class AuthController {

    private final JwtUtil jwtUtil;
    private final BonitaService bonitaService;

    public AuthController(JwtUtil jwtUtil, BonitaService bonitaService) {
        this.jwtUtil = jwtUtil;
        this.bonitaService = bonitaService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody JwtRequest request) {
        HttpHeaders auth = null;
        try {
            String rawUser = request.username();
            String bonitaUser = rawUser.contains("@") ? rawUser.split("@")[0] : rawUser;

            auth = bonitaService.login(bonitaUser, request.password());
            List<String> roles = bonitaService.obtenerRolesUsuario(auth, bonitaUser);

            String token = jwtUtil.generateToken(bonitaUser, request.password(), roles);
            return ResponseEntity.ok(new JwtResponse(token, bonitaUser, roles));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Credenciales inválidas");
        } finally {
            if (auth != null) {
                bonitaService.logout(auth);
            }
        }
    }
}