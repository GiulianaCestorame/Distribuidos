package com.grupo6.trabajodssd.backend.service;

import com.grupo6.trabajodssd.backend.models.EstadoOng;
import com.grupo6.trabajodssd.backend.models.OngNacional;
import org.springframework.stereotype.Service;

@Service
public class ValidacionOngService {

    public record ResultadoEvaluacion(
            Integer nivelCompetencia,
            String nivelRiesgo,
            boolean habilitada,
            String observaciones
    ) {}

    public ResultadoEvaluacion evaluarOng(OngNacional ong) {
        String certificacion = ong.getNivelCertificacion() != null
                ? ong.getNivelCertificacion().toUpperCase()
                : "LOCAL";

        String nivelRiesgo;
        Integer nivelCompetencia;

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

        boolean habilitada = ong.getEstado() == EstadoOng.HABILITADA;
        if (!habilitada) {
            nivelRiesgo = "CRITICO";
            nivelCompetencia = 3;
        }

        String observaciones = "ONG evaluada correctamente (" + certificacion
                + "). Asignada a nivel de competencia " + nivelCompetencia;

        return new ResultadoEvaluacion(nivelCompetencia, nivelRiesgo, habilitada, observaciones);
    }
}