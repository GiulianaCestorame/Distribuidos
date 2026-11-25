package com.grupo6.trabajodssd.backend.service;

import com.grupo6.trabajodssd.backend.dto.OngNacionalDto;
import com.grupo6.trabajodssd.backend.models.EstadoOng;
import com.grupo6.trabajodssd.backend.models.OngNacional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ValidacionOngService {

    private final InventarioNacionalService inventarioNacionalService;

    public record ResultadoEvaluacion(
            Long recursoId,
            Integer nivelCompetencia,
            String nivelRiesgo,
            boolean habilitada,
            String observaciones
    ) {}

    public ResultadoEvaluacion evaluarOferta(
            OngNacional ong,
            Long loteId,
            String tipoRecurso,
            Integer cantidad
    ) {
        try {
            Long cloudOngId = resolverOngIdEnCloud(ong);
            var resp = inventarioNacionalService.validarOfertaEnCloud(
                    cloudOngId,
                    loteId,
                    tipoRecurso,
                    cantidad
            );

            if (resp != null) {
                int competencia = resp.nivelCompetencia() != null ? resp.nivelCompetencia() : 2;
                String riesgo = resp.nivelRiesgo() != null ? resp.nivelRiesgo() : "MEDIO";
                boolean habilitada = Boolean.TRUE.equals(resp.habilitada());
                String obs = resp.observaciones() != null && !resp.observaciones().isBlank()
                        ? resp.observaciones()
                        : "Evaluada por Sistema Nacional (Competencia nivel " + competencia + ", Riesgo " + riesgo + ").";

                return new ResultadoEvaluacion(resp.recursoId(), competencia, riesgo, habilitada, obs);
            }
        } catch (Exception e) {
            log.warn("Fallo al validar oferta en API Cloud para ONG '{}': {}. Se aplica evaluación de respaldo.",
                    ong.getNombre(), e.getMessage());
        }

        return evaluarRespaldoLocal(ong);
    }

    public ResultadoEvaluacion evaluarOng(OngNacional ong) {
        return evaluarOferta(ong, null, null, 1);
    }

    private Long resolverOngIdEnCloud(OngNacional ongLocal) {
        List<OngNacionalDto> ongsCloud = inventarioNacionalService.listarOngsHabilitadas();
        return ongsCloud.stream()
                .filter(c -> (ongLocal.getCuit() != null && ongLocal.getCuit().equalsIgnoreCase(c.cuit()))
                        || (ongLocal.getNombre() != null && ongLocal.getNombre().equalsIgnoreCase(c.nombre())))
                .map(OngNacionalDto::id)
                .findFirst()
                .orElse(ongLocal.getId());
    }

    private ResultadoEvaluacion evaluarRespaldoLocal(OngNacional ong) {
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

        String observaciones = "Evaluación de respaldo (" + certificacion + "). Nivel competencia " + nivelCompetencia;
        return new ResultadoEvaluacion(null, nivelCompetencia, nivelRiesgo, habilitada, observaciones);
    }
}