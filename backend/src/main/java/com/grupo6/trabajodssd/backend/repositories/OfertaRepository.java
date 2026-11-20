package com.grupo6.trabajodssd.backend.repositories;

import com.grupo6.trabajodssd.backend.models.Oferta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OfertaRepository extends JpaRepository<Oferta, Long> {
    List<Oferta> findByLoteId(Long loteId);
    List<Oferta> findByOngNombre(String ongNombre);
    List<Oferta> findByOngUsuarioOrderByFechaCreacionDesc(String ongUsuario);
}
