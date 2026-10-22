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
            if (userRepository.findByUsername("juana.direc").isEmpty()) {
                User juana = new User();
                juana.setUsername("juana.direc");
                juana.setPassword(passwordEncoder.encode("1234"));
                userRepository.save(juana);
                System.out.println("Usuario 'juana.direc' creado correctamente.");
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
            
            // 3. Crear usuarios que representen a los de la organización de Bonita
            if (userRepository.findByUsername("carlos.ong").isEmpty()) {
                User carlos = new User();
                carlos.setUsername("carlos.ong");
                carlos.setPassword(passwordEncoder.encode("1234"));
                userRepository.save(carlos);
                System.out.println("Usuario 'carlos.ong' creado correctamente.");
            }

            if (userRepository.findByUsername("john.coord").isEmpty()) {
                User john = new User();
                john.setUsername("john.coord");
                john.setPassword(passwordEncoder.encode("1234"));
                userRepository.save(john);
                System.out.println("Usuario 'john.coord' creado correctamente.");
            }

            if (userRepository.findByUsername("lucas.op").isEmpty()) {
                User lucas = new User();
                lucas.setUsername("lucas.op");
                lucas.setPassword(passwordEncoder.encode("1234"));
                userRepository.save(lucas);
                System.out.println("Usuario 'lucas.op' creado correctamente.");
            }
        };
    }
}