package com.grupo6.trabajodssd.backend.controller;

import com.grupo6.trabajodssd.backend.dto.EmergenciaDetalleDto;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.models.Emergencia;
import com.grupo6.trabajodssd.backend.repositories.EmergenciaRepository;
import com.grupo6.trabajodssd.backend.service.BonitaService;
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
    private final EmergenciaRepository emergenciaRepository;
    private final EmergenciaService emergenciaService;
    private final JwtUtil jwtUtil;

    @PostMapping("/registrar")
    public ResponseEntity<?> registrarNuevaEmergencia(@RequestBody Emergencia emergencia, @RequestHeader("Authorization") String authHeader) {
        HttpHeaders authHeaders = null;
        try {

            String token = authHeader.replace("Bearer ", "");
            String username = jwtUtil.extractUsername(token);
            String password = jwtUtil.extractPassword(token);

            authHeaders = bonitaService.login(username, password);

            String caseId = bonitaService.iniciarProceso(authHeaders, "RescueSync - Orquestación de Emergencia");
            emergencia.setCaseId(caseId);
            Emergencia nuevaEmergencia = emergenciaRepository.save(emergencia);

            bonitaService.actualizarVariableProceso(
                    authHeaders,
                    caseId,
                    "emergenciaId",
                    nuevaEmergencia.getId().toString(),
                    "java.lang.Long"
            );

            bonitaService.completarTarea(authHeaders, caseId, "1. Registrar Emergencia", username);

            return ResponseEntity.ok("Emergencia registrada por " + username + " y derivada al Coordinador Regional.");

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al conectar con Bonita BPM: " + e.getMessage());
        } finally {
            if (authHeaders != null) {
                bonitaService.logout(authHeaders);
            }
        }
    }


    @Description("Listar todas las emergencias registradas (para Coordinador y Municipio)")
    @GetMapping
    public ResponseEntity<List<EmergenciaDetalleDto>> listarTodas() {
        return ResponseEntity.ok(emergenciaService.obtenerTodas());
    }


    @Description("Obtener el detalle de una emergencia por ID")
    @GetMapping("/{id}")
    public ResponseEntity<EmergenciaDetalleDto> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(emergenciaService.obtenerPorId(id));
    }


    @Description("Listar emergencias con Convocatoria Abierta (para que las ONGs consulten)")
    @GetMapping("/convocatorias")
    public ResponseEntity<List<EmergenciaDetalleDto>> listarConvocatoriasAbiertas() {
        return ResponseEntity.ok(emergenciaService.obtenerConvocatoriasAbiertas());
    }

    @Description("Endpoint para que Bonita consulte las ofertas consolidadas al vencer el temporizador de la convocatoria")
    @GetMapping("/by-case/{caseId}/ofertas-consolidadas")
    public ResponseEntity<EmergenciaDetalleDto> obtenerConsolidadoBonita(@PathVariable String caseId) {
        return ResponseEntity.ok(emergenciaService.obtenerConsolidadoPorCaseId(caseId));
    }
}