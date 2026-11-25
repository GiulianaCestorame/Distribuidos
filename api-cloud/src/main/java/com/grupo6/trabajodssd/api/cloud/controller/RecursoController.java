package com.grupo6.trabajodssd.api.cloud.controller;

import com.grupo6.trabajodssd.api.cloud.dto.BloquearRequest;
import com.grupo6.trabajodssd.api.cloud.dto.LiberarRecursosLoteRequestDto;
import com.grupo6.trabajodssd.api.cloud.dto.LiberarRequest;
import com.grupo6.trabajodssd.api.cloud.service.RecursoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.grupo6.trabajodssd.api.cloud.dto.RecursoInventarioResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import java.util.Map;

@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/recursos")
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
        recursoService.liberarRecurso(request.recursoId(), request.cantidad(), request.esConsumible());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/liberar-lote")
    public ResponseEntity<?> liberarRecursosEnLote(@Valid @RequestBody LiberarRecursosLoteRequestDto dto) {
        try {
            recursoService.liberarRecursosEnLote(dto.recursos());
            return ResponseEntity.ok(Map.of(
                    "mensaje", "Recursos liberados correctamente.",
                    "itemsProcesados", dto.recursos().size()
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        }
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