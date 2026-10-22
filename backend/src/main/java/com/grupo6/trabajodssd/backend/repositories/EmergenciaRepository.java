package com.grupo6.trabajodssd.backend.repositories;

import com.grupo6.trabajodssd.backend.models.Emergencia;
import com.grupo6.trabajodssd.backend.models.enums.EstadoEmergencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmergenciaRepository extends JpaRepository<Emergencia, Long> {
    List<Emergencia> findAllByEstado(EstadoEmergencia estado);
    List<Emergencia> findAllByUsuario_Id(Long usuarioId);
    List<Emergencia> findAllByUsuario_IdAndEstado(Long usuarioId, EstadoEmergencia estado);
    Optional<Emergencia> findByIdAndUsuario_Id(Long id, Long usuarioId);
    Optional<Emergencia> findByCaseId(String caseId);
}
