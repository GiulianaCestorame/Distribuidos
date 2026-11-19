package com.grupo6.trabajodssd.backend.monitoring.controller;

import com.grupo6.trabajodssd.backend.monitoring.dto.BamDashboardDto;
import com.grupo6.trabajodssd.backend.monitoring.dto.BiDashboardDto;
import com.grupo6.trabajodssd.backend.monitoring.dto.MonitoringFilterDto;
import com.grupo6.trabajodssd.backend.monitoring.service.MonitoringExportService;
import com.grupo6.trabajodssd.backend.monitoring.service.MonitoringService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/monitoring")
@RequiredArgsConstructor
public class MonitoringController {

    private final MonitoringService monitoringService;
    private final MonitoringExportService exportService;

    @GetMapping("/bam")
    public ResponseEntity<BamDashboardDto> obtenerMetricasBam(
            @RequestParam(defaultValue = "false") boolean forceRefresh,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        return ResponseEntity.ok(monitoringService.obtenerMetricasBam(authHeader, forceRefresh));
    }

    @GetMapping("/bi")
    public ResponseEntity<BiDashboardDto> obtenerMetricasBi(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(defaultValue = "TODAS") String gravedad,
            @RequestParam(defaultValue = "TODOS") String estado,
            @RequestParam(defaultValue = "false") boolean forceRefresh,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {

        MonitoringFilterDto filtros = new MonitoringFilterDto(fechaDesde, fechaHasta, gravedad, estado);
        return ResponseEntity.ok(monitoringService.obtenerMetricasBi(authHeader, filtros, forceRefresh));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportarReporte(
            @RequestParam(defaultValue = "csv") String formato,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(defaultValue = "TODAS") String gravedad,
            @RequestParam(defaultValue = "TODOS") String estado,
            @RequestHeader(value = "Authorization", required = false) String authHeader) throws Exception {

        MonitoringFilterDto filtros = new MonitoringFilterDto(fechaDesde, fechaHasta, gravedad, estado);
        String fechaTag = LocalDate.now().toString();

        if ("json".equalsIgnoreCase(formato)) {
            byte[] jsonBytes = exportService.exportarJson(authHeader, filtros);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"rescuesync-bi-" + fechaTag + ".json\"")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(jsonBytes);
        }

        byte[] csvBytes = exportService.exportarCsv(authHeader, filtros);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"rescuesync-bi-" + fechaTag + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csvBytes);
    }
}