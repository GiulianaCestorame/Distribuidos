package com.grupo6.trabajodssd.backend.controller;

import com.grupo6.trabajodssd.backend.dto.EmergenciaDetalleDto;
import com.grupo6.trabajodssd.backend.dto.LoteRequestDto;
import com.grupo6.trabajodssd.backend.dto.LoteResponseDto;
import com.grupo6.trabajodssd.backend.models.Usuario;
import com.grupo6.trabajodssd.backend.models.enums.Rol;
import com.grupo6.trabajodssd.backend.service.AuthenticatedUserService;
import com.grupo6.trabajodssd.backend.service.LoteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/emergencias")
@RequiredArgsConstructor
public class LoteController {

    private final LoteService loteService;
    private final AuthenticatedUserService authenticatedUserService;

    @PostMapping("/{id}/lotes")
    public ResponseEntity<?> generarLotes(
            @PathVariable Long id,
            @Valid @RequestBody List<LoteRequestDto> lotesDto,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Usuario usuario = authenticatedUserService.requireUser(authHeader);
        authenticatedUserService.requireRole(usuario, Rol.CENTRO_COORDINADOR);
        try {
            List<LoteResponseDto> creados = loteService.generarLotes(id, lotesDto, authHeader, usuario);
            return ResponseEntity.status(HttpStatus.CREATED).body(creados);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al generar lotes de necesidades: " + e.getMessage());
        }
    }

    @PostMapping("/{id}/publicar-convocatoria")
    public ResponseEntity<?> publicarConvocatoria(@PathVariable Long id,
                                                  @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Usuario usuario = authenticatedUserService.requireUser(authHeader);
        authenticatedUserService.requireRole(usuario, Rol.CENTRO_COORDINADOR);
        try {
            EmergenciaDetalleDto actualizada = loteService.publicarConvocatoria(id, authHeader, usuario);
            return ResponseEntity.ok(actualizada);
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al publicar la convocatoria: " + e.getMessage());
        }
    }

    @GetMapping("/{id}/lotes")
    public ResponseEntity<List<LoteResponseDto>> obtenerLotes(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        Usuario usuario = authenticatedUserService.requireUser(authHeader);
        return ResponseEntity.ok(loteService.obtenerLotesPorEmergencia(id, usuario));
    }
}
