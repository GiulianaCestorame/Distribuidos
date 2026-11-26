package com.grupo6.trabajodssd.backend.repositories;

import com.grupo6.trabajodssd.backend.models.OngNacional;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OngNacionalRepository extends JpaRepository<OngNacional, Long> {

    Optional<OngNacional> findByUsernameResponsable(String usernameResponsable);

    Optional<OngNacional> findByCuit(String cuit);
}