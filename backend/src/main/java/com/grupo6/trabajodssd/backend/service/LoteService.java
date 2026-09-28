package com.grupo6.trabajodssd.backend.service;

import com.grupo6.trabajodssd.backend.dto.EmergenciaDetalleDto;
import com.grupo6.trabajodssd.backend.dto.LoteRequestDto;
import com.grupo6.trabajodssd.backend.dto.LoteResponseDto;
import com.grupo6.trabajodssd.backend.models.Emergencia;
import com.grupo6.trabajodssd.backend.models.Lote;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.repositories.EmergenciaRepository;
import com.grupo6.trabajodssd.backend.repositories.LoteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LoteService {

    private final EmergenciaRepository emergenciaRepository;
    private final LoteRepository loteRepository;
    private final BonitaService bonitaService;
    private final EmergenciaService emergenciaService;

    @Transactional
    public List<LoteResponseDto> generarLotes(Long emergenciaId, List<LoteRequestDto> lotesDto) {
        Emergencia em = emergenciaRepository.findById(emergenciaId)
                .orElseThrow(() -> new RuntimeException("Emergencia no encontrada con ID: " + emergenciaId));

        if (lotesDto == null || lotesDto.isEmpty()) {
            throw new IllegalArgumentException("Debe enviar al menos un lote de necesidades.");
        }

        List<Lote> nuevosLotes = new ArrayList<>();
        for (LoteRequestDto dto : lotesDto) {
            Lote lote = new Lote(em, dto.getNombre(), dto.getCategoria(), dto.getCantidadRequerida(), dto.getUnidadMedida());
            nuevosLotes.add(lote);
        }

        List<Lote> guardados = loteRepository.saveAll(nuevosLotes);
        em.setEstado(EstadoEmergencia.CON_LOTES);
        emergenciaRepository.save(em);

        try {
            bonitaService.completarTareaCoordinador(em.getCaseId(), "2. Generar Lotes de Necesidades");
        } catch (Exception e) {
            log.warn("Advertencia: No se pudo avanzar automáticamente en Bonita: {}", e.getMessage());
        }

        return guardados.stream()
                .map(emergenciaService::mapearLoteADto)
                .collect(Collectors.toList());
    }

    @Transactional
    public EmergenciaDetalleDto publicarConvocatoria(Long emergenciaId) {
        Emergencia em = emergenciaRepository.findById(emergenciaId)
                .orElseThrow(() -> new RuntimeException("Emergencia no encontrada con ID: " + emergenciaId));

        if (em.getLotes() == null || em.getLotes().isEmpty()) {
            throw new IllegalStateException("No se puede publicar una convocatoria sin lotes de necesidades definidos.");
        }

        em.setEstado(EstadoEmergencia.CONVOCATORIA_ABIERTA);
        Emergencia guardada = emergenciaRepository.save(em);

        try {
            bonitaService.completarTareaCoordinador(em.getCaseId(), "3. Publicar Convocatoria Oficial");
        } catch (Exception e) {
            log.warn("Advertencia: No se pudo avanzar automáticamente en Bonita: {}", e.getMessage());
        }

        return emergenciaService.mapearADetalleDto(guardada);
    }

    @Transactional(readOnly = true)
    public List<LoteResponseDto> obtenerLotesPorEmergencia(Long emergenciaId) {
        return loteRepository.findByEmergenciaId(emergenciaId).stream()
                .map(emergenciaService::mapearLoteADto)
                .collect(Collectors.toList());
    }
}
