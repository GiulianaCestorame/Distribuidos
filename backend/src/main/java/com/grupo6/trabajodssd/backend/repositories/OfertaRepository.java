package com.grupo6.trabajodssd.backend.repositories;

import com.grupo6.trabajodssd.backend.models.Oferta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OfertaRepository extends JpaRepository<Oferta, Long> {
    List<Oferta> findByLoteId(Long loteId);
    List<Oferta> findByOngNombre(String ongNombre);
    List<Oferta> findByUsuario_Id(Long usuarioId);
    List<Oferta> findByLote_IdAndUsuario_Id(Long loteId, Long usuarioId);
    List<Oferta> findByLote_Emergencia_Usuario_Id(Long usuarioId);
    Optional<Oferta> findByIdAndUsuario_Id(Long id, Long usuarioId);
}
