package com.grupo6.trabajodssd.backend.repositories;

import com.grupo6.trabajodssd.backend.models.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;


public interface UsuarioRepository extends JpaRepository<Usuario, Long>  {
}
