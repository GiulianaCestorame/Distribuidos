package com.grupo6.trabajodssd.backend.monitoring.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grupo6.trabajodssd.backend.monitoring.dto.*;
import com.grupo6.trabajodssd.backend.monitoring.service.MonitoringMockFallbackProvider.EmergenciaAnalitica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MonitoringExportService {

    private final MonitoringService monitoringService;
    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    public byte[] exportarCsv(String authHeader, MonitoringFilterDto filtros) {
        BiDashboardDto bi = monitoringService.obtenerMetricasBi(authHeader, filtros, false);
        List<EmergenciaAnalitica> emergencias = monitoringService.obtenerDatasetFiltradoParaExportacion(authHeader, filtros);

        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');

        sb.append("REPORTE EJECUTIVO BI - RESCUESYNC\n");
        sb.append("Fecha Generacion;").append(bi.timestampConsulta()).append("\n");
        sb.append("Modo Hibrido Simulado;").append(bi.modoHibridoActivo() ? "SI" : "NO").append("\n\n");

        sb.append("KPI 1 - RESOLUCION EN TERMINO POR GRAVEDAD\n");
        sb.append("Gravedad;Cerradas;En Termino;Tasa Cumplimiento (%);Tiempo Medio (hs);SLA Objetivo (hs)\n");
        for (Kpi1GravedadDto k : bi.kpi1ResolucionPorGravedad()) {
            sb.append(k.gravedad()).append(";")
              .append(k.totalCerradas()).append(";")
              .append(k.enTermino()).append(";")
              .append(k.tasaCumplimientoPct()).append(";")
              .append(k.tiempoMedioHoras()).append(";")
              .append(k.slaObjetivoHoras()).append("\n");
        }

        sb.append("\nKPI 2 Y KPI 4 - REAPERTURAS Y COBERTURA\n");
        sb.append("Metricas;Valor\n");
        sb.append("Tasa Reapertura Convocatoria (%);").append(bi.kpi2ReaperturasConvocatoria().tasaReaperturaPct()).append("\n");
        sb.append("Emergencias con Cobertura Total (%);").append(bi.kpi4CoberturaEmergencias().coberturaTotalPct()).append("\n");
        sb.append("Emergencias con Cobertura Parcial (%);").append(bi.kpi4CoberturaEmergencias().coberturaParcialPct()).append("\n");
        sb.append("Tiempo Medio Alerta a Adjudicacion (hs);").append(bi.kpi6TiempoAlertaAdjudicacion().tiempoMedioGlobalHoras()).append("\n");

        sb.append("\nKPI 3 - RANKING DE ONGS\n");
        sb.append("Posicion;ONG;Recursos Asignados;Ofertas Adjudicadas;Tiempo Medio Respuesta (min);Cumplimiento Tiempos (%)\n");
        for (Kpi3OngRankingDto ong : bi.kpi3RankingOngs()) {
            sb.append(ong.posicion()).append(";")
              .append(escaparCsv(ong.ongNombre())).append(";")
              .append(ong.volumenRecursosAsignados()).append(";")
              .append(ong.cantidadOfertasAdjudicadas()).append(";")
              .append(ong.tiempoMedioRespuestaMinutos()).append(";")
              .append(ong.cumplimientoTiemposPct()).append("\n");
        }

        sb.append("\nDETALLE DE EMERGENCIAS ANALIZADAS\n");
        sb.append("ID;CaseID Bonita;Zona Afectada;Gravedad;Estado;Fecha Creacion;Reaperturas;Cobertura (%);Tiempo Adjudicacion (hs);Tiempo Resolucion (hs);Origen Datos\n");
        for (EmergenciaAnalitica e : emergencias) {
            sb.append(e.id()).append(";")
              .append(escaparCsv(e.caseId())).append(";")
              .append(escaparCsv(e.zonaAfectada())).append(";")
              .append(e.nivelGravedad()).append(";")
              .append(e.estado()).append(";")
              .append(e.fechaCreacion()).append(";")
              .append(e.cantidadReaperturas()).append(";")
              .append(Math.round(e.porcentajeCobertura() * 10.0) / 10.0).append(";")
              .append(e.horasHastaAdjudicacion() != null ? e.horasHastaAdjudicacion() : "N/D").append(";")
              .append(e.horasResolucionTotal() != null ? e.horasResolucionTotal() : "N/D").append(";")
              .append(e.esSimulada() ? "SIMULADO" : "REAL").append("\n");
        }

        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] exportarJson(String authHeader, MonitoringFilterDto filtros) throws Exception {
        BiDashboardDto bi = monitoringService.obtenerMetricasBi(authHeader, filtros, false);
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(bi);
    }

    private String escaparCsv(String val) {
        if (val == null) return "";
        return "\"" + val.replace("\"", "\"\"") + "\"";
    }
}