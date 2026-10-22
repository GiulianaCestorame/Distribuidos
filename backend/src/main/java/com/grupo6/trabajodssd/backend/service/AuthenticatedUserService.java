package com.grupo6.trabajodssd.backend.service;

import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.models.Emergencia;
import com.grupo6.trabajodssd.backend.models.Usuario;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.models.enums.Rol;
import com.grupo6.trabajodssd.backend.repositories.UsuarioRepository;
import io.jsonwebtoken.JwtException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;

@Service
public class AuthenticatedUserService {

    private final JwtUtil jwtUtil;
    private final UsuarioRepository usuarioRepository;

    public AuthenticatedUserService(JwtUtil jwtUtil, UsuarioRepository usuarioRepository) {
        this.jwtUtil = jwtUtil;
        this.usuarioRepository = usuarioRepository;
    }

    public Usuario requireUser(String authorizationHeader) {
        try {
            String token = jwtUtil.extractToken(authorizationHeader);
            Long userId = jwtUtil.extractUserId(token);
            return usuarioRepository.findById(userId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.UNAUTHORIZED, "El usuario del token ya no existe."));
        } catch (JwtException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token inválido o expirado.");
        }
    }

    public void requireRole(Usuario usuario, Rol... allowedRoles) {
        if (Arrays.stream(allowedRoles).noneMatch(role -> role == usuario.getRol())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tiene permisos para esta operación.");
        }
    }

    public boolean canViewEmergency(Usuario usuario, Emergencia emergencia) {
        if (usuario.getRol() == Rol.CENTRO_COORDINADOR) {
            return true;
        }
        if (emergencia.getUsuario() != null
                && emergencia.getUsuario().getId().equals(usuario.getId())) {
            return true;
        }
        return usuario.getRol() == Rol.REPRESENTANTE_ONG
                && emergencia.getEstado() == EstadoEmergencia.CONVOCATORIA_ABIERTA;
    }

    public void requireEmergencyAccess(Usuario usuario, Emergencia emergencia) {
        if (!canViewEmergency(usuario, emergencia)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Emergencia no encontrada.");
        }
    }
}
