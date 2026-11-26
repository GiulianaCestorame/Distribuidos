package com.grupo6.trabajodssd.backend.controller;

import com.grupo6.trabajodssd.backend.dto.*;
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
import java.util.Map;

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


    @Description("Monitoreo y estado de cierre por caseId ")
    @GetMapping("/by-case/{caseId}/monitoreo")
    public ResponseEntity<?> monitorearPorCaseId(@PathVariable String caseId) {
        return emergenciaRepository.findByCaseId(caseId)
                .map(e -> ResponseEntity.ok(emergenciaService.obtenerMonitoreoYEstadoCierre(e)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/estado-camino-alternativo")
    public ResponseEntity<?> consultarCaminoAlternativo(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        return ResponseEntity.ok(emergenciaService.verificarEstadoCaminoAlternativo(id, authHeader));
    }

    @PostMapping("/{id}/decision-coordinador")
    public ResponseEntity<?> registrarDecisionCoordinador(
            @PathVariable Long id,
            @RequestBody DecisionCoordinadorRequestDto request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            EmergenciaDetalleDto actualizada = emergenciaService.procesarDecisionCoordinador(
                    id, request.decision(), authHeader
            );
            return ResponseEntity.ok(actualizada);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al procesar la decisión del coordinador en Bonita BPM: " + e.getMessage());
        }
    }

    @GetMapping("/{id}/ofertas-validadas")
    public ResponseEntity<List<OfertaResponseDto>> listarOfertasValidadasPorEmergencia(@PathVariable Long id) {
        return ResponseEntity.ok(emergenciaService.obtenerOfertasValidadasPorEmergencia(id));
    }

    @PostMapping("/{id}/adjudicar")
    public ResponseEntity<?> adjudicarOfertas(
            @PathVariable Long id,
            @RequestBody AdjudicarOfertasRequestDto request,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            EmergenciaDetalleDto actualizada = emergenciaService.adjudicarOfertas(
                    id, request.ofertaIds(), authHeader
            );
            return ResponseEntity.ok(actualizada);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al adjudicar ofertas: " + e.getMessage());
        }
    }

    @PatchMapping("/{id}/finalizar")
    public ResponseEntity<?> finalizarEmergencia(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            Emergencia cerrada = emergenciaService.finalizarEmergencia(id, authHeader);
            return ResponseEntity.ok(Map.of(
                    "id", cerrada.getId(),
                    "estado", cerrada.getEstado(),
                    "fechaCierre", cerrada.getFechaCierre(),
                    "mensaje", "Emergencia marcada como FINALIZADA correctamente en la web y en Bonita BPM."
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        }
    }

    @GetMapping("/{id}/estado-monitoreo")
    public ResponseEntity<?> consultarEstadoMonitoreo(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        return ResponseEntity.ok(emergenciaService.verificarEstadoMonitoreo(id, authHeader));
    }

    @PostMapping("/{id}/completar-monitoreo")
    public ResponseEntity<?> completarMonitoreo(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            return ResponseEntity.ok(emergenciaService.completarMonitoreoTerreno(id, authHeader));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al completar monitoreo en Bonita BPM: " + e.getMessage());
        }
    }

    @Description("Endpoint de callback para que Bonita persista la evaluación de ofertas devuelta por la API Cloud")
    @PostMapping("/by-case/{caseId}/resultado-validacion")
    public ResponseEntity<EmergenciaDetalleDto> guardarResultadoValidacionBonita(
            @PathVariable String caseId,
            @RequestBody ResultadoValidacionRequestDto request) {
        return ResponseEntity.ok(emergenciaService.procesarResultadoValidacion(caseId, request));
    }

}