package com.grupo6.trabajodssd.backend.repositories;

import com.grupo6.trabajodssd.backend.models.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmailIgnoreCaseOrUsuarioIgnoreCase(String email, String usuario);

    boolean existsByUsuarioIgnoreCase(String usuario);

    boolean existsByEmailIgnoreCase(String email);
}