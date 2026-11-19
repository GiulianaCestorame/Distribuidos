package com.grupo6.trabajodssd.backend.monitoring.controller;

import com.grupo6.trabajodssd.backend.monitoring.dto.BamDashboardDto;
import com.grupo6.trabajodssd.backend.monitoring.service.MonitoringService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/monitoring")
@RequiredArgsConstructor
public class MonitoringController {

    private final MonitoringService monitoringService;

    @GetMapping("/bam")
    public ResponseEntity<BamDashboardDto> obtenerMetricasBam(
            @RequestParam(defaultValue = "false") boolean forceRefresh,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        return ResponseEntity.ok(monitoringService.obtenerMetricasBam(authHeader, forceRefresh));
    }
}