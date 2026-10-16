package com.grupo6.trabajodssd.api.cloud.controller;

import com.grupo6.trabajodssd.api.cloud.model.OngNacional;
import com.grupo6.trabajodssd.api.cloud.repository.RecursoNacionalRepository;
import com.grupo6.trabajodssd.api.cloud.service.OngService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ongs")
public class OngController {

    private final OngService ongService;
    private final RecursoNacionalRepository recursoRepository;

    public OngController(OngService ongService, RecursoNacionalRepository recursoRepository) {
        this.ongService = ongService;
        this.recursoRepository = recursoRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<OngNacional> register(@RequestBody OngRegisterRequest request) {
        OngNacional ong = ongService.register(request);
        return ResponseEntity.status(201).body(ong);
    }

    @PostMapping("/validar")
    public ResponseEntity<ValidarOfertaResponse> validar(@RequestBody ValidarOfertaRequest request) {
        // For simplicity, we just return a dummy response based on recursoId
        return ResponseEntity.ok(new ValidarOfertaResponse(
                1L,
                "EjemploTipoRecurso",
                2,
                "RiesgoMedio"
        ));
    }

    @GetMapping("/available")
    public ResponseEntity<List<OngNacional>> listAvailable() {
        List<OngNacional> list = ongService.findAllEnabled();
        return ResponseEntity.ok(list);
    }

    record OngRegisterRequest(String cuit, String nombre, String nivelCertificacion) {}
}