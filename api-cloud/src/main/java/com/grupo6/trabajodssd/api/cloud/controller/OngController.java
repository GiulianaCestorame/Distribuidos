package com.grupo6.trabajodssd.api.cloud.controller;

import com.grupo6.trabajodssd.api.cloud.dto.OngRegisterRequest;
import com.grupo6.trabajodssd.api.cloud.dto.ValidarOfertaRequest;
import com.grupo6.trabajodssd.api.cloud.dto.ValidarOfertaResponse;
import com.grupo6.trabajodssd.api.cloud.model.OngNacional;
import com.grupo6.trabajodssd.api.cloud.repository.RecursoNacionalRepository;
import com.grupo6.trabajodssd.api.cloud.service.OngService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/ongs")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class OngController {

    private final OngService ongService;
    private final RecursoNacionalRepository recursoRepository;

    @PostMapping("/register")
    public ResponseEntity<OngNacional> register(@RequestBody OngRegisterRequest request) {
        OngNacional ong = ongService.register(request);
        return ResponseEntity.status(201).body(ong);
    }

    @PostMapping("/validar")
    public ValidarOfertaResponse validarOferta(@RequestBody ValidarOfertaRequest request) {
        return ongService.validar(request);
    }

    @GetMapping("/available")
    public ResponseEntity<List<OngNacional>> listAvailable() {
        List<OngNacional> list = ongService.findAllEnabled();
        return ResponseEntity.ok(list);
    }
}
