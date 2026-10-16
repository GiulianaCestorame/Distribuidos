package com.grupo6.trabajodssd.api.cloud.config;

import com.grupo6.trabajodssd.api.cloud.model.EstadoOng;
import com.grupo6.trabajodssd.api.cloud.model.OngNacional;
import com.grupo6.trabajodssd.api.cloud.model.User;
import com.grupo6.trabajodssd.api.cloud.repository.OngNacionalRepository;
import com.grupo6.trabajodssd.api.cloud.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner initDatabase(
            UserRepository userRepository,
            OngNacionalRepository ongRepository,
            PasswordEncoder passwordEncoder) {
        
        return args -> {
            // 1. Crear usuario de prueba si no existe
            if (userRepository.findByUsername("admin").isEmpty()) {
                User admin = new User();
                admin.setUsername("admin");
                admin.setPassword(passwordEncoder.encode("admin123"));
                userRepository.save(admin);
                System.out.println("Usuario 'admin' creado correctamente.");
            }

            // 2. Crear ONG de prueba para el endpoint /api/ongs/validar
            if (ongRepository.findAll().isEmpty()) {
                OngNacional ong = OngNacional.builder()
                        .cuit("30-12345678-9")
                        .nombre("Cruz Roja Argentina")
                        .nivelCertificacion("NACIONAL")
                        .estado(EstadoOng.HABILITADA)
                        .build();
                ongRepository.save(ong);
                System.out.println("ONG de prueba inicializada (ID: " + ong.getId() + ").");
            }
        };
    }
}