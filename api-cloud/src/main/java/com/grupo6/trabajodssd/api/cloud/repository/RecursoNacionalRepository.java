package com.grupo6.trabajodssd.api.cloud.repository;

import com.grupo6.trabajodssd.api.cloud.model.RecursoNacional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

import java.util.Optional;
@Repository
public interface RecursoNacionalRepository extends JpaRepository<RecursoNacional, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE) // Generates SELECT ... FOR UPDATE
    @Query("SELECT r FROM RecursoNacional r WHERE r.id = :id")
    Optional<RecursoNacional> findByIdForUpdate(@Param("id") Long id);
    List<RecursoNacional> findByOng_UsernameResponsable(String usernameResponsable);
    Optional<RecursoNacional> findByOng_IdAndTipoRecursoIgnoreCase(Long ongId, String tipoRecurso);
}