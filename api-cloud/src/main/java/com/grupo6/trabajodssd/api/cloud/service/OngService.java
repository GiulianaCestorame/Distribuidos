package com.grupo6.trabajodssd.api.cloud.service;

import com.grupo6.trabajodssd.api.cloud.dto.OngRegisterRequest;
import com.grupo6.trabajodssd.api.cloud.dto.ValidarOfertaRequest;
import com.grupo6.trabajodssd.api.cloud.dto.ValidarOfertaResponse;
import com.grupo6.trabajodssd.api.cloud.model.OngNacional;
import com.grupo6.trabajodssd.api.cloud.model.EstadoOng;
import com.grupo6.trabajodssd.api.cloud.repository.OngNacionalRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class OngService {

    private final OngNacionalRepository ongRepository;

    public OngService(OngNacionalRepository ongRepository) {
        this.ongRepository = ongRepository;
    }

    public OngNacional register(OngRegisterRequest request) {
        OngNacional ong = OngNacional.builder()
                .cuit(request.cuit())
                .nombre(request.nombre())
                .nivelCertificacion(request.nivelCertificacion())
                .estado(EstadoOng.HABILITADA)
                .build();
        return ongRepository.save(ong);
    }

    public List<OngNacional> findAllEnabled() {
        return ongRepository.findAll().stream()
                .filter(ong -> ong.getEstado() == EstadoOng.HABILITADA)
                .collect(Collectors.toList());
    }

    public ValidarOfertaResponse validar(ValidarOfertaRequest request) {
        OngNacional ong = ongRepository.findById(request.getOngId())
                .orElseThrow(() -> new RuntimeException("ONG no registrada en el Sistema Nacional"));

        String nivelRiesgo = "BAJO";
        Integer nivelCompetencia = 1; // Habilitado para Lote Principal

        String certificacion = ong.getNivelCertificacion() != null ? ong.getNivelCertificacion().toUpperCase() : "LOCAL";

        switch (certificacion) {
            case "LOCAL":
                nivelRiesgo = "ALTO";
                nivelCompetencia = 3; // Nivel 3: Apoyo Secundario / Supervisado
                break;
            case "REGIONAL":
                nivelRiesgo = "MEDIO";
                nivelCompetencia = 2; // Nivel 2: Apoyo General
                break;
            case "NACIONAL":
            default:
                nivelRiesgo = "BAJO";
                nivelCompetencia = 1; // Nivel 1: Lote Principal
                break;
        }

        // Verificar si la ONG está inhabilitada a nivel administrativo sin aplicar un rechazo binario directo
        boolean habilitada = ong.getEstado() == EstadoOng.HABILITADA;
        if (!habilitada) {
            nivelRiesgo = "CRITICO";
            nivelCompetencia = 3;
        }

        return new ValidarOfertaResponse(
                request.getLoteId(),
                request.getTipoRecurso(),
                nivelCompetencia,
                nivelRiesgo,
                habilitada,
                "ONG evaluada correctamente (" + certificacion + "). Asignada a nivel de competencia " + nivelCompetencia
        );
    }
}