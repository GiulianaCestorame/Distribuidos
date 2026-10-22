package com.grupo6.trabajodssd.backend.auth;

import com.grupo6.trabajodssd.backend.dto.JwtRequest;
import com.grupo6.trabajodssd.backend.dto.JwtResponse;
import com.grupo6.trabajodssd.backend.dto.UsuarioResponse;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.models.Usuario;
import com.grupo6.trabajodssd.backend.repositories.UsuarioRepository;
import com.grupo6.trabajodssd.backend.service.BonitaService;
import com.grupo6.trabajodssd.backend.service.BonitaSessionStore;
import io.jsonwebtoken.JwtException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "http://localhost:5173")
public class AuthController {

    private final JwtUtil jwtUtil;
    private final BonitaService bonitaService;
    private final UsuarioRepository usuarioRepository;
    private final BonitaSessionStore bonitaSessionStore;
    private final PasswordEncoder passwordEncoder;

    public AuthController(
            JwtUtil jwtUtil,
            BonitaService bonitaService,
            UsuarioRepository usuarioRepository,
            BonitaSessionStore bonitaSessionStore,
            PasswordEncoder passwordEncoder) {
        this.jwtUtil = jwtUtil;
        this.bonitaService = bonitaService;
        this.usuarioRepository = usuarioRepository;
        this.bonitaSessionStore = bonitaSessionStore;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody JwtRequest request) {
        HttpHeaders bonitaSession = null;
        try {
            if (request.username() == null || request.password() == null) {
                throw new IllegalArgumentException("Email y contraseña son obligatorios.");
            }
            String rawUser = request.username().trim();
            String[] emailParts = rawUser.split("@", 2);
            if (emailParts.length != 2 || emailParts[1].isBlank()) {
                throw new IllegalArgumentException("El email debe incluir un dominio.");
            }
            String domainName = emailParts[1].split("\\.", 2)[0].toLowerCase(Locale.ROOT);
            if (domainName.isBlank()) {
                throw new IllegalArgumentException("El email debe incluir un nombre de dominio.");
            }
            Usuario usuario = usuarioRepository.findByEmailIgnoreCase(rawUser)
                    .orElseThrow(() -> new IllegalArgumentException("Usuario local no encontrado."));
            if (!verifyAndUpgradePassword(usuario, request.password())) {
                throw new IllegalArgumentException("Credenciales locales inválidas.");
            }

            BonitaUserConnection.Credentials bonitaCredentials =
                    BonitaUserConnection.getBonitaUser(domainName);

            bonitaSession = bonitaService.login(
                    bonitaCredentials.username(),
                    bonitaCredentials.password());

            String sessionId = UUID.randomUUID().toString();
            String token = jwtUtil.generateToken(
                    usuario.getId(),
                    bonitaCredentials.username(),
                    sessionId);
            bonitaSessionStore.register(sessionId, bonitaSession, jwtUtil.extractExpiration(token));
            bonitaSession = null;
            return ResponseEntity.ok(new JwtResponse(token));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Credenciales inválidas");
        } finally {
            if (bonitaSession != null) {
                bonitaService.logout(bonitaSession);
            }
        }
    }

    private boolean verifyAndUpgradePassword(Usuario usuario, String rawPassword) {
        String storedPassword = usuario.getContra();
        if (storedPassword == null) {
            return false;
        }

        if (storedPassword.startsWith("$2")) {
            return passwordEncoder.matches(rawPassword, storedPassword);
        }
        if (storedPassword.startsWith("$") || storedPassword.startsWith("{")) {
            return false;
        }

        boolean legacyPasswordMatches = MessageDigest.isEqual(
                rawPassword.getBytes(StandardCharsets.UTF_8),
                storedPassword.getBytes(StandardCharsets.UTF_8));
        if (legacyPasswordMatches) {
            usuario.setContra(passwordEncoder.encode(rawPassword));
            usuarioRepository.save(usuario);
        }
        return legacyPasswordMatches;
    }

    @GetMapping("/me")
    public ResponseEntity<?> currentUser(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader) {
        try {
            String token = jwtUtil.extractToken(authorizationHeader);
            Long userId = jwtUtil.extractUserId(token);
            return usuarioRepository.findById(userId)
                    .<ResponseEntity<?>>map(usuario -> ResponseEntity.ok(
                            new UsuarioResponse(usuario.getId(), usuario.getEmail(), usuario.getRol())))
                    .orElseGet(() -> ResponseEntity.notFound().build());
        } catch (JwtException | IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Token inválido o expirado");
        }
    }
}