package com.grupo6.trabajodssd.api.cloud.repository;

import com.grupo6.trabajodssd.api.cloud.model.OngNacional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
@Repository
public interface OngNacionalRepository extends JpaRepository<OngNacional, Long> {
    List<OngNacional> findAll();
    Optional<OngNacional> findByUsernameResponsable(String usernameResponsable);
}