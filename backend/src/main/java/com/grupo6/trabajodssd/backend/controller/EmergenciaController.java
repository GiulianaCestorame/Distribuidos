package com.grupo6.trabajodssd.backend.controller;

import com.grupo6.trabajodssd.backend.models.Emergencia;
import com.grupo6.trabajodssd.backend.repositories.EmergenciaRepository;
import com.grupo6.trabajodssd.backend.service.BonitaService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/emergencias")
public class EmergenciaController {

    private final BonitaService bonitaService;
    private final EmergenciaRepository emergenciaRepository;

    public EmergenciaController(BonitaService bonitaService, EmergenciaRepository emergenciaRepository) {
        this.bonitaService = bonitaService;
        this.emergenciaRepository = emergenciaRepository;

    }

    @PostMapping("/registrar")
    public ResponseEntity<?> registrarNuevaEmergencia(@RequestBody Emergencia emergencia) {
        HttpHeaders authHeaders = null;
        try {

            authHeaders = bonitaService.login("lucas.op", "1234");

            String caseId = bonitaService.iniciarProceso(authHeaders, "RescueSync_4lanes - 3.0 - 1.0");
            emergencia.setCaseId(caseId);
            Emergencia nuevaEmergencia = emergenciaRepository.save(emergencia);

            bonitaService.completarTarea(authHeaders, caseId, "1. Registrar Emergencia", "lucas.op");

            return ResponseEntity.ok("Emergencia registrada y derivada al Coordinador Regional.");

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
}