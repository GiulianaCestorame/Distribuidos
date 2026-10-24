package com.grupo6.trabajodssd.backend.repositories;

import com.grupo6.trabajodssd.backend.models.OfertaVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OfertaVersionRepository
        extends JpaRepository<OfertaVersion, Long> {

    List<OfertaVersion> findByOferta_IdOrderByFechaModificacionDesc(
            Long ofertaId
    );
}