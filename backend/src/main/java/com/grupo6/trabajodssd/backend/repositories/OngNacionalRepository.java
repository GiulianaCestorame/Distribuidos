package com.grupo6.trabajodssd.backend.repositories;

import com.grupo6.trabajodssd.backend.models.EstadoOng;
import com.grupo6.trabajodssd.backend.models.OngNacional;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OngNacionalRepository extends JpaRepository<OngNacional, Long> {

    Optional<OngNacional> findByUsernameResponsable(String usernameResponsable);

    Optional<OngNacional> findByCuit(String cuit);

    Optional<OngNacional> findByNombreIgnoreCase(String nombre);

    Optional<OngNacional> findFirstByNombreContainingIgnoreCase(String nombre);

    List<OngNacional> findByEstado(EstadoOng estado);
}