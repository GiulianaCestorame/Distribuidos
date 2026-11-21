package com.grupo6.trabajodssd.backend.repositories;

import com.grupo6.trabajodssd.backend.models.Oferta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OfertaRepository extends JpaRepository<Oferta, Long> {
    List<Oferta> findByLoteId(Long loteId);
    List<Oferta> findByOngNombre(String ongNombre);
    List<Oferta> findByOngUsuarioOrderByFechaCreacionDesc(String ongUsuario);

    @Query("""
        SELECT DISTINCT o FROM Oferta o
        LEFT JOIN o.participantes p
        WHERE o.ongUsuario = :ongUsuario
           OR (p.ongUsuario = :ongUsuario AND p.estado = 'ACEPTADA')
        ORDER BY o.fechaCreacion DESC
    """)
    List<Oferta> findOfertasInvolucradas(@Param("ongUsuario") String ongUsuario);

    List<Oferta> findByHabilitadaTrue();
    List<Oferta> findByLoteIdAndHabilitadaTrue(Long loteId);
}


