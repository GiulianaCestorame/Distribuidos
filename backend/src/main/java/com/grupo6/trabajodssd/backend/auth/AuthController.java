package com.grupo6.trabajodssd.backend.auth;

import com.grupo6.trabajodssd.backend.dto.JwtRequest;
import com.grupo6.trabajodssd.backend.dto.JwtResponse;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.service.BonitaService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
        try {
            String rawUser = request.username();
            // Si en Vue escribe "lucas.op@mun", saca "lucas.op". Si escribe "lucas.op", lo deja igual.
            String bonitaUser = rawUser.contains("@") ? rawUser.split("@")[0] : rawUser;
            String userEmailDomain = rawUser.contains("@") ? rawUser.split("@")[1] : "";

            System.out.println("Intentando login con usuario: " + bonitaUser + " y dominio: " + userEmailDomain);

            // Prueba en Bonita que el usuario y clave sean reales
            String[] bonitaUserData = BonitaUserConnection.getBonitaUser(userEmailDomain);
            HttpHeaders auth = bonitaService.login(bonitaUserData[0], bonitaUserData[1]);
            bonitaService.logout(auth);

            // Genera el token con el usuario y su contraseña
            String token = jwtUtil.generateToken(bonitaUser, request.password());
            return ResponseEntity.ok(new JwtResponse(token));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Credenciales inválidas");
        }
    }
}