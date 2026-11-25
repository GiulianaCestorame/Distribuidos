package com.grupo6.trabajodssd.api.cloud.service;

import com.grupo6.trabajodssd.api.cloud.model.RecursoNacional;
import com.grupo6.trabajodssd.api.cloud.dto.CrearRecursoRequest;
import com.grupo6.trabajodssd.api.cloud.dto.LiberarRequest;
import com.grupo6.trabajodssd.api.cloud.model.OngNacional;
import com.grupo6.trabajodssd.api.cloud.model.RecursoEstado;
import com.grupo6.trabajodssd.api.cloud.repository.RecursoNacionalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RecursoService {

    private final RecursoNacionalRepository recursoRepository;

    public RecursoService(RecursoNacionalRepository recursoRepository) {
        this.recursoRepository = recursoRepository;
    }

    @Transactional
    public void bloquearRecurso(Long recursoId, Integer cantidad) {
        RecursoNacional recurso = recursoRepository.findByIdForUpdate(recursoId)
                .orElseThrow(() -> new IllegalArgumentException("Recurso no encontrado"));
        if (recurso.getCantidadDisponible() < cantidad) {
            throw new IllegalStateException("Recursos insuficientes para bloquear.");
        }
        recurso.setCantidadComprometida(recurso.getCantidadComprometida() + cantidad);
        recurso.setCantidadDisponible(recurso.getCantidadDisponible() - cantidad);
        if (recurso.getCantidadDisponible() == 0) {
            recurso.setEstado(RecursoEstado.BLOQUEADO);
        } else {
            recurso.setEstado(RecursoEstado.PARCIALMENTE_COMPROMETIDO);
        }

        recursoRepository.save(recurso);
    }

	@Transactional
    public void liberarRecurso(Long recursoId, Integer cantidadALiberar, boolean esConsumible) {
        RecursoNacional recurso = recursoRepository.findByIdForUpdate(recursoId)
                .orElseThrow(() -> new IllegalArgumentException("Recurso no encontrado ID: " + recursoId));

        if (cantidadALiberar <= 0) {
            throw new IllegalArgumentException("La cantidad a liberar debe ser mayor a 0");
        }

        if (recurso.getCantidadComprometida() < cantidadALiberar) {
            throw new IllegalStateException("No se puede liberar más cantidad que la comprometida actualmente");
        }

        recurso.setCantidadComprometida(recurso.getCantidadComprometida() - cantidadALiberar);

        if (esConsumible) {
            // Se uso en la emergencia -> Se reduce del stock total definitivo
            recurso.setCantidadTotal(recurso.getCantidadTotal() - cantidadALiberar);
        } else {
            recurso.setCantidadDisponible(recurso.getCantidadDisponible() + cantidadALiberar);
        }

        if (recurso.getCantidadComprometida() == 0) {
            recurso.setEstado(recurso.getCantidadDisponible() > 0
                    ? RecursoEstado.DISPONIBLE
                    : RecursoEstado.AGOTADO);
        } else {
            recurso.setEstado(RecursoEstado.PARCIALMENTE_COMPROMETIDO);
        }

        recursoRepository.save(recurso);
    }


    @Transactional(readOnly = true)
    public List<RecursoNacional> listarDisponibles() {
        return recursoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<RecursoResponse> listarPorUsernameOng(String usernameResponsable) {
        return recursoRepository.findByOng_UsernameResponsable(usernameResponsable)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public RecursoResponse crearOIncrementarRecurso(CrearRecursoRequest req) {
        OngNacional ong = (req.usernameResponsable() != null && !req.usernameResponsable().isBlank())
                ? ongRepository.findByUsernameResponsable(req.usernameResponsable())
                    .orElseThrow(() -> new IllegalArgumentException("ONG no encontrada para usuario: " + req.usernameResponsable()))
                : ongRepository.findById(req.ongId())
                    .orElseThrow(() -> new IllegalArgumentException("ONG no encontrada con ID: " + req.ongId()));

        RecursoNacional recurso = recursoRepository
                .findByOng_IdAndTipoRecursoIgnoreCase(ong.getId(), req.tipoRecurso().trim())
                .map(existente -> {
                    existente.setCantidadTotal(existente.getCantidadTotal() + req.cantidadTotal());
                    if ("BLOQUEADO".equals(existente.getEstado()) && existente.getCantidadTotal() > existente.getCantidadComprometida()) {
                        existente.setEstado("PARCIALMENTE_COMPROMETIDO");
                    }
                    return existente;
                })
                .orElseGet(() -> RecursoNacional.builder()
                        .ong(ong)
                        .tipoRecurso(req.tipoRecurso().trim())
                        .cantidadTotal(req.cantidadTotal())
                        .cantidadComprometida(0)
                        .estado("DISPONIBLE")
                        .build());

        return toResponse(recursoRepository.save(recurso));
    }

    @Transactional
    public void liberarLote(List<LiberarRequest> items) {
        for (LiberarRequest item : items) {
            liberarRecurso(item);
        }
    }
}