package com.grupo6.trabajodssd.api.cloud.service;

import com.grupo6.trabajodssd.api.cloud.model.RecursoNacional;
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
        recurso.setEstado(RecursoEstado.BLOQUEADO);
        recursoRepository.save(recurso);
    }

    @Transactional
    public void liberarRecurso(Long recursoId) {
        RecursoNacional recurso = recursoRepository.findByIdForUpdate(recursoId)
                .orElseThrow(() -> new IllegalArgumentException("Recurso no encontrado"));
        if (recurso.getCantidadComprometida() > 0) {
            recurso.setCantidadComprometida(0);
            recurso.setCantidadDisponible(recurso.getCantidadDisponible() + recurso.getCantidadComprometida());
            recurso.setEstado(RecursoEstado.LIBERADO);
            recursoRepository.save(recurso);
        }
    }

    @Transactional(readOnly = true)
    public List<RecursoNacional> listarDisponibles() {
        return recursoRepository.findAll();
    }
}