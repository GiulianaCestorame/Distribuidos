package com.grupo6.trabajodssd.backend.controller;

import com.grupo6.trabajodssd.backend.dto.OfertaRequestDto;
import com.grupo6.trabajodssd.backend.dto.OfertaResponseDto;
import com.grupo6.trabajodssd.backend.service.OfertaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.grupo6.trabajodssd.backend.dto.OfertaActualizacionRequestDto;

import java.util.List;

@RestController
@RequestMapping
@RequiredArgsConstructor
public class OfertaController {

    private final OfertaService ofertaService;

    @PostMapping("/lotes/{loteId}/ofertas")
    public ResponseEntity<?> registrarOferta(
            @PathVariable Long loteId,
            @Valid @RequestBody OfertaRequestDto dto) {
        try {
            OfertaResponseDto registrada = ofertaService.registrarOferta(loteId, dto);
            return ResponseEntity.status(HttpStatus.CREATED).body(registrada);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al registrar la oferta: " + e.getMessage());
        }
    }

    @GetMapping("/lotes/{loteId}/ofertas")
    public ResponseEntity<List<OfertaResponseDto>> obtenerOfertasPorLote(@PathVariable Long loteId) {
        return ResponseEntity.ok(ofertaService.obtenerOfertasPorLote(loteId));
    }

    @GetMapping("/ofertas")
    public ResponseEntity<List<OfertaResponseDto>> obtenerTodasLasOfertas() {
        return ResponseEntity.ok(ofertaService.obtenerTodas());
    }
	
	@PutMapping("/ofertas/{ofertaId}")
	public ResponseEntity<?> actualizarOferta(
			@PathVariable Long ofertaId,
			@Valid @RequestBody OfertaActualizacionRequestDto dto
	) {
		try {
			return ResponseEntity.ok(
					ofertaService.actualizarOferta(ofertaId, dto)
			);
		} catch (IllegalStateException e) {
			return ResponseEntity.status(HttpStatus.CONFLICT)
					.body(e.getMessage());
		} catch (IllegalArgumentException e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(e.getMessage());
		} catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body("Error al actualizar la oferta.");
		}
	}

	@GetMapping("/ofertas/{ofertaId}/historial")
	public ResponseEntity<?> obtenerHistorial(
			@PathVariable Long ofertaId
	) {
		try {
			return ResponseEntity.ok(
					ofertaService.obtenerHistorial(ofertaId)
			);
		} catch (IllegalArgumentException e) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body(e.getMessage());
		}
	}
}
