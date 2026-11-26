package com.grupo6.trabajodssd.backend.auth;

import com.grupo6.trabajodssd.backend.dto.JwtRequest;
import com.grupo6.trabajodssd.backend.dto.JwtResponse;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.models.Usuario;
import com.grupo6.trabajodssd.backend.models.enums.Rol;
import com.grupo6.trabajodssd.backend.repositories.UsuarioRepository;
import com.grupo6.trabajodssd.backend.service.BonitaService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = "http://localhost:5173")
public class AuthController {

    private final JwtUtil jwtUtil;
    private final BonitaService bonitaService;
    private final UsuarioRepository usuarioRepository;

    public AuthController(JwtUtil jwtUtil, BonitaService bonitaService, UsuarioRepository usuarioRepository) {
        this.jwtUtil = jwtUtil;
        this.bonitaService = bonitaService;
        this.usuarioRepository = usuarioRepository;
    }


    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody JwtRequest request) {
        if (request == null || request.username() == null || request.password() == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Debe ingresar usuario/email y contraseña.");
        }

        String identificador = request.username().trim();
        Usuario usuario = usuarioRepository
                .findByEmailIgnoreCaseOrUsuarioIgnoreCase(identificador, identificador)
                .orElse(null);

        if (usuario == null || !usuario.getContra().equals(request.password())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Credenciales inválidas.");
        }

        HttpHeaders auth = null;
        try {
            if (usuario.getRol() != Rol.DIRECTIVO) {
                auth = bonitaService.login(usuario.getUsuario(), usuario.getContra());
            }

            List<String> roles = List.of(usuario.getRol().name());
            String token = jwtUtil.generateToken(usuario.getUsuario(), usuario.getContra(), roles);

            return ResponseEntity.ok(new JwtResponse(
                    token,
                    usuario.getId(),
                    usuario.getUsuario(),
                    usuario.getNombre(),
                    usuario.getEmail(),
                    usuario.getRol().name(),
                    roles
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("No se pudo autenticar el usuario en Bonita BPM: " + e.getMessage());
        } finally {
            if (auth != null) {
                bonitaService.logout(auth);
            }
        }
    }

    @GetMapping("/bonita-status")
    public ResponseEntity<?> verificarEstadoBonita() {
        return ResponseEntity.ok(Map.of("online", bonitaService.estaOnline()));
    }

}