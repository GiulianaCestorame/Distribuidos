package com.grupo6.trabajodssd.backend.controller;

import com.grupo6.trabajodssd.backend.dto.OfertaInvitacionRequestDto;
import com.grupo6.trabajodssd.backend.dto.OfertaRequestDto;
import com.grupo6.trabajodssd.backend.dto.OfertaRespuestaInvitacionDto;
import com.grupo6.trabajodssd.backend.dto.OfertaResponseDto;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.models.OfertaParticipante;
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
    private final JwtUtil jwtUtil;

    @PostMapping("/lotes/{loteId}/ofertas")
    public ResponseEntity<?> registrarOferta(
            @PathVariable Long loteId,
            @Valid @RequestBody OfertaRequestDto dto,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        try {
            OfertaResponseDto registrada = ofertaService.registrarOferta(
                    loteId,
                    dto,
                    obtenerUsuario(authHeader)
            );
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

    @GetMapping("/ofertas/mias")
    public ResponseEntity<?> obtenerMisOfertas(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String ongUsuario = obtenerUsuario(authHeader);

        if (ongUsuario == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Se requiere autenticación para consultar las ofertas de la ONG.");
        }

        return ResponseEntity.ok(ofertaService.obtenerOfertasPorUsuario(ongUsuario));
    }

	@PutMapping("/ofertas/{ofertaId}")
	public ResponseEntity<?> actualizarOferta(
			@PathVariable Long ofertaId,
			@Valid @RequestBody OfertaActualizacionRequestDto dto,
			@RequestHeader(value = "Authorization", required = false) String authHeader
	) {
		try {
			return ResponseEntity.ok(
					ofertaService.actualizarOferta(
							ofertaId,
							dto,
							obtenerUsuario(authHeader)
					)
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

	@PatchMapping("/ofertas/{ofertaId}/finalizar")
    public ResponseEntity<?> finalizarOferta(
            @PathVariable Long ofertaId,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        try {
            return ResponseEntity.ok(ofertaService.finalizarOferta(ofertaId, obtenerUsuario(authHeader)));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al finalizar la oferta: " + e.getMessage());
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

	@PostMapping("/ofertas/{ofertaId}/invitar")
    public ResponseEntity<?> invitarOferta(
            @PathVariable Long ofertaId,
            @Valid @RequestBody OfertaInvitacionRequestDto dto,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        try {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ofertaService.invitarOferta(ofertaId, authHeader, dto));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al invitar participante: " + e.getMessage());
        }
    }

    @GetMapping("/ofertas/invitaciones/mias")
    public ResponseEntity<?> obtenerMisInvitaciones(
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        String ongUsuario = obtenerUsuario(authHeader);

        if (ongUsuario == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Se requiere autenticación para consultar las invitaciones.");
        }

        return ResponseEntity.ok(ofertaService.misInvitacionesPendientes(ongUsuario));
    }

    @PostMapping("/ofertas/invitaciones/{participanteId}/responder")
    public ResponseEntity<?> responderInvitacion(
            @PathVariable Long participanteId,
            @Valid @RequestBody OfertaRespuestaInvitacionDto dto,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        try {
            return ResponseEntity.ok(ofertaService.responderInvitacion(participanteId, authHeader, dto));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error al responder la invitación: " + e.getMessage());
        }
    }

	private String obtenerUsuario(String authHeader) {
		if (authHeader == null || !authHeader.startsWith("Bearer ")) {
			return null;
		}

		try {
			return jwtUtil.extractUsername(authHeader.replace("Bearer ", ""));
		} catch (Exception e) {
			return null;
		}
	}

    @GetMapping("/ofertas/validadas")
    public ResponseEntity<List<OfertaResponseDto>> obtenerOfertasValidadas() {
        return ResponseEntity.ok(ofertaService.obtenerOfertasValidadas());
    }

    @GetMapping("/lotes/{loteId}/ofertas/validadas")
    public ResponseEntity<List<OfertaResponseDto>> obtenerOfertasValidadasPorLote(@PathVariable Long loteId) {
        return ResponseEntity.ok(ofertaService.obtenerOfertasValidadasPorLote(loteId));
    }

    @GetMapping("/ofertas/mias/adjudicadas")
    public ResponseEntity<?> obtenerMisOfertasAdjudicadas(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String ongUsuario = obtenerUsuario(authHeader);

        if (ongUsuario == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Se requiere autenticación para consultar las adjudicaciones de la ONG.");
        }

        return ResponseEntity.ok(ofertaService.obtenerMisOfertasAdjudicadas(ongUsuario));
    }

}
