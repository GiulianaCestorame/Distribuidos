package com.grupo6.trabajodssd.backend.service;

import com.grupo6.trabajodssd.backend.dto.EmergenciaDetalleDto;
import com.grupo6.trabajodssd.backend.dto.LoteRequestDto;
import com.grupo6.trabajodssd.backend.dto.LoteResponseDto;
import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import com.grupo6.trabajodssd.backend.models.Emergencia;
import com.grupo6.trabajodssd.backend.models.Lote;
import com.grupo6.trabajodssd.backend.models.Usuario;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import com.grupo6.trabajodssd.backend.models.enums.Rol;
import com.grupo6.trabajodssd.backend.repositories.EmergenciaRepository;
import com.grupo6.trabajodssd.backend.repositories.LoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LoteService {

    private final EmergenciaRepository emergenciaRepository;
    private final LoteRepository loteRepository;
    private final BonitaService bonitaService;
    private final EmergenciaService emergenciaService;
    private final JwtUtil jwtUtil;
    private final BonitaSessionStore bonitaSessionStore;
    private final AuthenticatedUserService authenticatedUserService;

    @Transactional(rollbackFor = Exception.class)
    public List<LoteResponseDto> generarLotes(
            Long emergenciaId,
            List<LoteRequestDto> lotesDto,
            String authHeader,
            Usuario usuario) throws Exception {
        authenticatedUserService.requireRole(usuario, Rol.CENTRO_COORDINADOR);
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

        this.avanzarTareaBonita(em.getCaseId(), "2. Generar Lotes de Necesidades", authHeader);

        return guardados.stream()
                .map(emergenciaService::mapearLoteADto)
                .collect(Collectors.toList());
    }

    @Transactional(rollbackFor = Exception.class)
    public EmergenciaDetalleDto publicarConvocatoria(
            Long emergenciaId,
            String authHeader,
            Usuario usuario) throws Exception {
        authenticatedUserService.requireRole(usuario, Rol.CENTRO_COORDINADOR);
        Emergencia em = emergenciaRepository.findById(emergenciaId)
                .orElseThrow(() -> new RuntimeException("Emergencia no encontrada con ID: " + emergenciaId));

        if (em.getLotes() == null || em.getLotes().isEmpty()) {
            throw new IllegalStateException("No se puede publicar una convocatoria sin lotes de necesidades definidos.");
        }

        em.setEstado(EstadoEmergencia.CONVOCATORIA_ABIERTA);
        Emergencia guardada = emergenciaRepository.save(em);

        this.avanzarTareaBonita(em.getCaseId(), "3. Publicar Convocatoria Oficial", authHeader);

        return emergenciaService.mapearADetalleDto(guardada);
    }

    @Transactional(readOnly = true)
    public List<LoteResponseDto> obtenerLotesPorEmergencia(Long emergenciaId, Usuario usuario) {
        Emergencia emergencia = emergenciaRepository.findById(emergenciaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Emergencia no encontrada."));
        authenticatedUserService.requireEmergencyAccess(usuario, emergencia);
        return loteRepository.findByEmergenciaId(emergenciaId).stream()
                .map(lote -> emergenciaService.mapearLoteADto(lote, usuario))
                .collect(Collectors.toList());
    }

    private void avanzarTareaBonita(String caseId, String nombreTarea, String authHeader) throws Exception {
        String token = jwtUtil.extractToken(authHeader);
        String username = jwtUtil.extractUsername(token);
        bonitaService.completarTarea(
                bonitaSessionStore.getSessionForToken(authHeader),
                caseId,
                nombreTarea,
                username);
    }

}
