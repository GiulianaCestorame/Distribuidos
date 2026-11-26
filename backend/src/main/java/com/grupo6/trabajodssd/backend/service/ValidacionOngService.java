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

        int nivelCompetencia = switch (certificacion) {
            case "NACIONAL" -> 1;
            case "REGIONAL" -> 2;
            default -> 3;
        };

        String nivelRiesgo = switch (certificacion) {
            case "NACIONAL" -> "BAJO";
            case "REGIONAL" -> "MEDIO";
            default -> "ALTO";
        };

        boolean habilitada = ong.getEstado() == EstadoOng.HABILITADA;
        if (!habilitada) {
            nivelRiesgo = "CRITICO";
            nivelCompetencia = 3;
        }

        String observaciones = "Evaluación de respaldo (" + certificacion
                + "). Nivel competencia " + nivelCompetencia;

        return new ResultadoEvaluacion(nivelCompetencia, nivelRiesgo, habilitada, observaciones);
    }
}