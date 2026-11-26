package com.grupo6.trabajodssd.backend.monitoring.service;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class MonitoringMockFallbackProvider {

    public record LoteAnalitico(
            String categoria,
            int cantidadRequerida,
            int cantidadCubierta
    ) {}

    public record OfertaAnalitica(
            String ongNombre,
            long cantidadAsignada,
            double minutosRespuestaConvocatoria
    ) {}

    public record EmergenciaAnalitica(
            Long id,
            String caseId,
            String zonaAfectada,
            String nivelGravedad,
            String estado,
            LocalDateTime fechaCreacion,
            boolean esSimulada,
            boolean tuvoConvocatoria,
            int cantidadReaperturas,
            Double horasHastaAdjudicacion,
            Double horasResolucionTotal,
            List<LoteAnalitico> lotes,
            List<OfertaAnalitica> ofertas
    ) {
        public boolean estaFinalizada() {
            return "FINALIZADA".equals(estado);
        }

        public boolean estaFinalizadaOAdjudicada() {
            return "ADJUDICADA".equals(estado) || this.estaFinalizada();
        }

        public double porcentajeCobertura() {
            if (lotes == null || lotes.isEmpty()) return 0.0;
            double req = lotes.stream().mapToDouble(LoteAnalitico::cantidadRequerida).sum();
            double cub = lotes.stream().mapToDouble(l -> Math.min(l.cantidadRequerida(), l.cantidadCubierta())).sum();
            return req == 0 ? 0.0 : (cub / req) * 100.0;
        }

        public boolean tieneCoberturaTotal() {
            return lotes != null && !lotes.isEmpty()
                    && lotes.stream().allMatch(l -> l.cantidadCubierta() >= l.cantidadRequerida());
        }
    }

    public List<EmergenciaAnalitica> generarCasosHistoricosSimulados() {
        LocalDateTime base = LocalDateTime.now();
        List<EmergenciaAnalitica> mock = new ArrayList<>();

        mock.add(new EmergenciaAnalitica(
                9001L, "SIM-101", "Ensenada - Zona Ribereña", "ALTA", "FINALIZADA",
                base.minusDays(45), true, true, 0, 11.5, 19.0,
                List.of(new LoteAnalitico("ALIMENTOS", 500, 500), new LoteAnalitico("SALUD", 120, 120)),
                List.of(new OfertaAnalitica("Cruz Roja Argentina", 420, 22.0), new OfertaAnalitica("Cáritas La Plata", 200, 35.0))
        ));

        mock.add(new EmergenciaAnalitica(
                9002L, "SIM-102", "Berisso - Los Talas", "ALTA", "FINALIZADA",
                base.minusDays(32), true, true, 1, 18.2, 28.5,
                List.of(new LoteAnalitico("LOGISTICA", 80, 60), new LoteAnalitico("REFUGIO", 200, 200)),
                List.of(new OfertaAnalitica("Cascos Blancos", 160, 48.0), new OfertaAnalitica("Fundación Sí", 100, 31.0))
        ));

        mock.add(new EmergenciaAnalitica(
                9003L, "SIM-103", "City Bell - Arroyo Rodríguez", "MEDIA", "FINALIZADA",
                base.minusDays(21), true, true, 0, 14.0, 31.0,
                List.of(new LoteAnalitico("ALIMENTOS", 350, 350), new LoteAnalitico("HIGIENE", 150, 150)),
                List.of(new OfertaAnalitica("Cruz Roja Argentina", 350, 19.0), new OfertaAnalitica("Banco de Alimentos", 150, 27.0))
        ));

        mock.add(new EmergenciaAnalitica(
                9004L, "SIM-104", "Ringuelet - Sector Norte", "MEDIA", "ADJUDICADA",
                base.minusDays(12), true, true, 2, 22.4, 44.0,
                List.of(new LoteAnalitico("SALUD", 200, 140), new LoteAnalitico("ALIMENTOS", 400, 400)),
                List.of(new OfertaAnalitica("Médicos del Mundo", 140, 62.0), new OfertaAnalitica("Cáritas La Plata", 400, 29.0))
        ));

        mock.add(new EmergenciaAnalitica(
                9005L, "SIM-105", "Villa Elvira - Sur", "BAJA", "FINALIZADA",
                base.minusDays(6), true, true, 0, 12.8, 38.0,
                List.of(new LoteAnalitico("LOGISTICA", 50, 50), new LoteAnalitico("ALIMENTOS", 250, 250)),
                List.of(new OfertaAnalitica("Cruz Roja Argentina", 300, 24.0))
        ));

        return mock;
    }
}