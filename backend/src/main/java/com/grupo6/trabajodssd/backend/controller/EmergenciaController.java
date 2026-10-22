package com.grupo6.trabajodssd.backend.controller;

import com.grupo6.trabajodssd.backend.dto.EmergenciaDetalleDto;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.models.Emergencia;
import com.grupo6.trabajodssd.backend.models.Usuario;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.models.enums.Rol;
import com.grupo6.trabajodssd.backend.repositories.EmergenciaRepository;
import com.grupo6.trabajodssd.backend.service.AuthenticatedUserService;
import com.grupo6.trabajodssd.backend.service.BonitaService;
import com.grupo6.trabajodssd.backend.service.BonitaSessionStore;
import com.grupo6.trabajodssd.backend.service.EmergenciaService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Description;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/emergencias")
public class EmergenciaController {

    private final BonitaService bonitaService;
    private final BonitaSessionStore bonitaSessionStore;
    private final EmergenciaRepository emergenciaRepository;
    private final EmergenciaService emergenciaService;
    private final JwtUtil jwtUtil;
    private final AuthenticatedUserService authenticatedUserService;

    @PostMapping("/registrar")
    public ResponseEntity<?> registrarNuevaEmergencia(
            @RequestBody Emergencia emergencia,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Usuario usuario = authenticatedUserService.requireUser(authHeader);
        authenticatedUserService.requireRole(usuario, Rol.OPERADOR_MUNICIPAL, Rol.DIRECTIVO);
        HttpHeaders authHeaders = null;
        try {

            String token = jwtUtil.extractToken(authHeader);
            String username = jwtUtil.extractUsername(token);
            authHeaders = bonitaSessionStore.getSessionForToken(authHeader);

            String caseId = bonitaService.iniciarProceso(authHeaders, "RescueSync - Orquestación de Emergencia");
            emergencia.setId(null);
            emergencia.setCaseId(caseId);
            emergencia.setEstado(EstadoEmergencia.REGISTRADA);
            emergencia.setUsuario(usuario);
            Emergencia nuevaEmergencia = emergenciaRepository.save(emergencia);

            bonitaService.actualizarVariableProceso(
                    authHeaders,
                    caseId,
                    "emergenciaId",
                    nuevaEmergencia.getId().toString(),
                    "java.lang.Long"
            );

            bonitaService.completarTarea(authHeaders, caseId, "1. Registrar Emergencia", username);

            return ResponseEntity.ok("Emergencia registrada por" + username + "y derivada al Coordinador Regional.");

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al conectar con Bonita BPM: " + e.getMessage());
        }
    }


    @Description("Listar todas las emergencias registradas (para Coordinador y Municipio)")
    @GetMapping
    public ResponseEntity<List<EmergenciaDetalleDto>> listarTodas(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Usuario usuario = authenticatedUserService.requireUser(authHeader);
        return ResponseEntity.ok(emergenciaService.obtenerTodas(usuario));
    }


    @Description("Obtener el detalle de una emergencia por ID")
    @GetMapping("/{id}")
    public ResponseEntity<EmergenciaDetalleDto> obtenerPorId(
            @PathVariable Long id,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Usuario usuario = authenticatedUserService.requireUser(authHeader);
        return ResponseEntity.ok(emergenciaService.obtenerPorId(id, usuario));
    }


    @Description("Listar emergencias con Convocatoria Abierta (para que las ONGs consulten)")
    @GetMapping("/convocatorias")
    public ResponseEntity<List<EmergenciaDetalleDto>> listarConvocatoriasAbiertas(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Usuario usuario = authenticatedUserService.requireUser(authHeader);
        return ResponseEntity.ok(emergenciaService.obtenerConvocatoriasAbiertas(usuario));
    }

    @Description("Endpoint para que Bonita consulte las ofertas consolidadas al vencer el temporizador de la convocatoria")
    @GetMapping("/by-case/{caseId}/ofertas-consolidadas")
    public ResponseEntity<EmergenciaDetalleDto> obtenerConsolidadoBonita(@PathVariable String caseId) {
        return ResponseEntity.ok(emergenciaService.obtenerConsolidadoPorCaseId(caseId));
    }
}