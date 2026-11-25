package com.grupo6.trabajodssd.api.cloud.config;

import com.grupo6.trabajodssd.api.cloud.model.*;
import com.grupo6.trabajodssd.api.cloud.repository.OngNacionalRepository;
import com.grupo6.trabajodssd.api.cloud.repository.RecursoNacionalRepository;
import com.grupo6.trabajodssd.api.cloud.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Configuration
public class DataInitializer {

    @Bean
    @Transactional
    public CommandLineRunner initDatabase(
            UserRepository userRepository,
            OngNacionalRepository ongRepository,
            RecursoNacionalRepository recursoRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {
            if (userRepository.findByUsername("admin").isEmpty()) {
                User admin = new User();
                admin.setUsername("admin");
                admin.setPassword(passwordEncoder.encode("admin123"));
                userRepository.save(admin);
                System.out.println("Usuario 'admin' creado correctamente.");
            }

            if (ongRepository.count() == 0) {
                // 1. Guardar y capturar las instancias persistidas (con ID de BD)
                OngNacional cruzRoja = ongRepository.save(
                        OngNacional.builder()
                                .cuit("30-12345678-9")
                                .nombre("Cruz Roja Argentina")
                                .usernameResponsable("carlos.ong")
                                .nivelCertificacion("NACIONAL")
                                .estado(EstadoOng.HABILITADA)
                                .build()
                );

                OngNacional cascosBlancos = ongRepository.save(
                        OngNacional.builder()
                                .cuit("30-22222222-2")
                                .nombre("Cascos Blancos")
                                .usernameResponsable("maria.ong")
                                .nivelCertificacion("REGIONAL")
                                .estado(EstadoOng.HABILITADA)
                                .build()
                );

                OngNacional carlosONG = ongRepository.save(
                        OngNacional.builder()
                                .cuit("30-32323232-3")
                                .nombre("Carlos ONG")
                                .nivelCertificacion("REGIONAL")
                                .estado(EstadoOng.HABILITADA)
                                .build()
                );

                OngNacional rescateSur = ongRepository.save(
                        OngNacional.builder()
                                .cuit("30-33333333-3")
                                .nombre("Fundación Rescate")
                                .usernameResponsable("carla.ong")
                                .nivelCertificacion("LOCAL")
                                .estado(EstadoOng.SUSPENDIDA)
                                .build()
                );

                OngNacional fundacionLaPlata = ongRepository.save(
                        OngNacional.builder()
                                .cuit("30-34343434-3")
                                .nombre("Fundación La Plata")
                                .usernameResponsable("fundacionlaplata")
                                .nivelCertificacion("LOCAL")
                                .estado(EstadoOng.HABILITADA)
                                .build()
                );

                // 2. Asociar los recursos utilizando las referencias persistidas
                List<RecursoNacional> recursos = List.of(
                        RecursoNacional.builder()
                                .ong(cruzRoja)
                                .tipoRecurso("Paramédico")
                                .cantidadTotal(50)
                                .cantidadComprometida(0)
                                .cantidadDisponible(50)
                                .estado(RecursoEstado.DISPONIBLE)
                                .build(),

                        RecursoNacional.builder()
                                .ong(cruzRoja)
                                .tipoRecurso("Botiquín Primeros Auxilios")
                                .cantidadTotal(200)
                                .cantidadComprometida(20)
                                .cantidadDisponible(180)
                                .estado(RecursoEstado.PARCIALMENTE_COMPROMETIDO)
                                .build(),

                        RecursoNacional.builder()
                                .ong(cruzRoja)
                                .tipoRecurso("Ambulancia")
                                .cantidadTotal(10)
                                .cantidadComprometida(0)
                                .cantidadDisponible(10)
                                .estado(RecursoEstado.DISPONIBLE)
                                .build(),

                        RecursoNacional.builder()
                                .ong(cascosBlancos)
                                .tipoRecurso("Alimento No Perecedero")
                                .cantidadTotal(1500)
                                .cantidadComprometida(0)
                                .cantidadDisponible(1500)
                                .estado(RecursoEstado.DISPONIBLE)
                                .build(),

                        RecursoNacional.builder()
                                .ong(cascosBlancos)
                                .tipoRecurso("Agua Potable")
                                .cantidadTotal(5000)
                                .cantidadComprometida(0)
                                .cantidadDisponible(5000)
                                .estado(RecursoEstado.DISPONIBLE)
                                .build(),

                        RecursoNacional.builder()
                                .ong(cascosBlancos)
                                .tipoRecurso("Carpa Térmica")
                                .cantidadTotal(80)
                                .cantidadComprometida(0)
                                .cantidadDisponible(80)
                                .estado(RecursoEstado.DISPONIBLE)
                                .build(),

                        RecursoNacional.builder()
                                .ong(rescateSur)
                                .tipoRecurso("Camioneta 4x4")
                                .cantidadTotal(5)
                                .cantidadComprometida(0)
                                .cantidadDisponible(5)
                                .estado(RecursoEstado.BLOQUEADO)
                                .build()
                );

                recursoRepository.saveAll(recursos);
                System.out.println("ONGs y Recursos de prueba inicializados correctamente.");
            }
        };
    }
}