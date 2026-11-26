package com.grupo6.trabajodssd.backend.service;

import com.grupo6.trabajodssd.backend.dto.EmergenciaDetalleDto;
import com.grupo6.trabajodssd.backend.dto.LoteRequestDto;
import com.grupo6.trabajodssd.backend.dto.LoteResponseDto;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.models.Emergencia;
import com.grupo6.trabajodssd.backend.models.Lote;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.repositories.EmergenciaRepository;
import com.grupo6.trabajodssd.backend.repositories.LoteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpHeaders;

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
    private final JwtUtil jwtUtil;

    @Transactional
    public List<LoteResponseDto> generarLotes(Long emergenciaId, List<LoteRequestDto> lotesDto, String authHeader) {
        Emergencia em = emergenciaRepository.findById(emergenciaId)
                .orElseThrow(() -> new RuntimeException("Emergencia no encontrada con ID: " + emergenciaId));

        if (lotesDto == null || lotesDto.isEmpty()) {
            throw new IllegalArgumentException("Debe enviar al menos un lote de necesidades.");
        }

        List<Lote> existentes = em.getLotes() != null ? new ArrayList<>(em.getLotes()) : new ArrayList<>();
        List<Lote> lotesFinales = new ArrayList<>();

        for (LoteRequestDto dto : lotesDto) {
            Lote coincidente = existentes.stream()
                    .filter(l -> l.getNombre().equalsIgnoreCase(dto.getNombre().trim())
                            && l.getCategoria().equalsIgnoreCase(dto.getCategoria().trim()))
                    .findFirst()
                    .orElse(null);

            if (coincidente != null) {
                int yaCubierto = coincidente.getCantidadCubierta() != null ? coincidente.getCantidadCubierta() : 0;
                if (dto.getCantidadRequerida() < yaCubierto) {
                    throw new IllegalArgumentException(
                            "El lote '" + coincidente.getNombre() + "' ya tiene " + yaCubierto
                                    + " unidades ofrecidas; la cantidad requerida no puede ser menor.");
                }
                coincidente.setCantidadRequerida(dto.getCantidadRequerida());
                coincidente.setUnidadMedida(dto.getUnidadMedida().trim());
                lotesFinales.add(coincidente);
                existentes.remove(coincidente);
            } else {
                lotesFinales.add(new Lote(
                        em,
                        dto.getNombre().trim(),
                        dto.getCategoria().trim(),
                        dto.getCantidadRequerida(),
                        dto.getUnidadMedida().trim()
                ));
            }
        }

        // Eliminar lotes previos que el coordinador haya quitado (solo si no tienen ofertas comprometidas)
        for (Lote sobrante : existentes) {
            if (sobrante.getOfertas() == null || sobrante.getOfertas().isEmpty()) {
                if (em.getLotes() != null) {
                    em.getLotes().remove(sobrante);
                }
                loteRepository.delete(sobrante);
            } else {
                // Si ya tenía ofertas, se conserva ajustando su requerimiento a lo ya cubierto
                sobrante.setCantidadRequerida(sobrante.getCantidadCubierta());
                lotesFinales.add(sobrante);
            }
        }

        List<Lote> guardados = loteRepository.saveAll(lotesFinales);
        em.setEstado(EstadoEmergencia.CON_LOTES);
        emergenciaRepository.save(em);

        try {
            this.avanzarTareaBonita(em.getCaseId(), "2. Generar Lotes de Necesidades", authHeader);
        } catch (Exception e) {
            log.warn("Advertencia: No se pudo avanzar automáticamente en Bonita: {}", e.getMessage());
        }

        return guardados.stream()
                .map(emergenciaService::mapearLoteADto)
                .collect(Collectors.toList());
    }

    @Transactional
    public EmergenciaDetalleDto publicarConvocatoria(Long emergenciaId, String authHeader) {
        Emergencia em = emergenciaRepository.findById(emergenciaId)
                .orElseThrow(() -> new RuntimeException("Emergencia no encontrada con ID: " + emergenciaId));

        if (em.getLotes() == null || em.getLotes().isEmpty()) {
            throw new IllegalStateException("No se puede publicar una convocatoria sin lotes de necesidades definidos.");
        }

        em.setEstado(EstadoEmergencia.CONVOCATORIA_ABIERTA);
        Emergencia guardada = emergenciaRepository.save(em);

        try {
            this.avanzarTareaBonita(em.getCaseId(), "3. Publicar Convocatoria Oficial", authHeader);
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

    private void avanzarTareaBonita(String caseId, String nombreTarea, String authHeader) throws Exception {
        String token = authHeader.replace("Bearer ", "");
        String username = jwtUtil.extractUsername(token);
        String password = jwtUtil.extractPassword(token);

        HttpHeaders auth = bonitaService.login(username, password);
        try {
            bonitaService.completarTarea(auth, caseId, nombreTarea, username);
        } finally {
            if (auth != null) {
                bonitaService.logout(auth);
            }
        }
    }

}
