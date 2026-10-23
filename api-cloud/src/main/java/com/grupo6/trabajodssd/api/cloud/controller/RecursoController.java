
package com.grupo6.trabajodssd.api.cloud.controller;

import com.grupo6.trabajodssd.api.cloud.dto.BloquearRequest;
import com.grupo6.trabajodssd.api.cloud.dto.LiberarRequest;
import com.grupo6.trabajodssd.api.cloud.dto.RecursoInventarioResponse;
import com.grupo6.trabajodssd.api.cloud.service.RecursoService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recursos")
@SecurityRequirement(name = "bearerAuth")
public class RecursoController {

    private final RecursoService recursoService;

    public RecursoController(RecursoService recursoService) {
        this.recursoService = recursoService;
    }

    @PostMapping("/bloquear")
    public ResponseEntity<Void> bloquear(@RequestBody BloquearRequest request) {
        recursoService.bloquearRecurso(request.recursoId(), request.cantidad());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/liberar")
    public ResponseEntity<Void> liberar(@RequestBody LiberarRequest request) {
        recursoService.liberarRecurso(
                request.recursoId(),
                request.cantidad(),
                request.esConsumible()
        );
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public ResponseEntity<List<RecursoInventarioResponse>> listarRecursos() {
        List<RecursoInventarioResponse> recursos =
                recursoService.listarDisponibles()
                        .stream()
                        .map(recurso -> new RecursoInventarioResponse(
                                recurso.getId(),
                                recurso.getOng() != null
                                        ? recurso.getOng().getId()
                                        : null,
                                recurso.getOng() != null
                                        ? recurso.getOng().getNombre()
                                        : null,
                                recurso.getTipoRecurso(),
                                recurso.getCantidadTotal(),
                                recurso.getCantidadComprometida(),
                                recurso.getCantidadDisponible(),
                                recurso.getEstado()
                        ))
                        .toList();

        return ResponseEntity.ok(recursos);
    }
}
