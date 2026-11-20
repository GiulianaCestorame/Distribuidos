package com.grupo6.trabajodssd.backend.repositories;

import com.grupo6.trabajodssd.backend.models.OfertaParticipante;
import com.grupo6.trabajodssd.backend.models.enums.EstadoParticipacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OfertaParticipanteRepository extends JpaRepository<OfertaParticipante, Long> {

    List<OfertaParticipante> findByOfertaIdAndEstado(Long ofertaId, EstadoParticipacion estado);

    @Query("""
        SELECT p FROM OfertaParticipante p
        WHERE p.ongUsuario = :ongUsuario AND p.estado = 'PENDIENTE'
        ORDER BY p.fechaInvitacion DESC
    """)
    List<OfertaParticipante> findMisInvitacionesPendientes(@Param("ongUsuario") String ongUsuario);
}
