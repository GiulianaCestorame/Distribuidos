package com.grupo6.trabajodssd.api.cloud.config;

import com.grupo6.trabajodssd.api.cloud.model.*;
import com.grupo6.trabajodssd.api.cloud.repository.OngNacionalRepository;
import com.grupo6.trabajodssd.api.cloud.repository.RecursoNacionalRepository;
import com.grupo6.trabajodssd.api.cloud.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

@Configuration
public class DataInitializer {

    private record OngSeed(
            String cuit,
            String nombre,
            String certificacion,
            EstadoOng estado
    ) {}

    private record RecursoSeed(
            String cuitOng,
            String tipo,
            List<String> nombresAlternativos,
            int total,
            int comprometido,
            int disponible,
            RecursoEstado estado
    ) {}

    @Bean
	@Transactional
    public CommandLineRunner initDatabase(
            UserRepository userRepository,
            OngNacionalRepository ongRepository,
            RecursoNacionalRepository recursoRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

            // 1. Usuario administrador de API Cloud.
            if (userRepository.findByUsername("admin").isEmpty()) {
                User admin = new User();
                admin.setUsername("admin");
                admin.setPassword(passwordEncoder.encode("admin123"));
                userRepository.save(admin);
                System.out.println("Usuario admin creado.");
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

            for (OngSeed seed : ongsDemo) {
                boolean existe = ongsExistentes.stream()
                        .anyMatch(ong -> ong.getCuit().equals(seed.cuit()));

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

                    System.out.println("ONG creada: " + seed.nombre());
                }
            }

            // 3. Recursos distribuidos entre las dos ONG.
            List<RecursoSeed> recursosDemo = List.of(

                    // Cruz Roja Argentina
                    new RecursoSeed(
                            "30-12345678-9",
                            "Paramédico",
                            List.of("ParamÃ©dico"),
                            50, 0, 50,
                            RecursoEstado.DISPONIBLE
                    ),
                    new RecursoSeed(
                            "30-12345678-9",
                            "Botiquín Primeros Auxilios",
                            List.of("BotiquÃ­n Primeros Auxilios"),
                            200, 20, 180,
                            RecursoEstado.PARCIALMENTE_COMPROMETIDO
                    ),
                    new RecursoSeed(
                            "30-12345678-9",
                            "Ambulancia",
                            List.of(),
                            10, 0, 10,
                            RecursoEstado.DISPONIBLE
                    ),
                    new RecursoSeed(
                            "30-12345678-9",
                            "Camioneta 4x4",
                            List.of(),
                            5, 0, 5,
                            RecursoEstado.DISPONIBLE
                    ),

                    // Cascos Blancos
                    new RecursoSeed(
                            "30-22222222-2",
                            "Alimento No Perecedero",
                            List.of(),
                            1500, 0, 1500,
                            RecursoEstado.DISPONIBLE
                    ),
                    new RecursoSeed(
                            "30-22222222-2",
                            "Agua Potable",
                            List.of(),
                            5000, 0, 5000,
                            RecursoEstado.DISPONIBLE
                    ),
                    new RecursoSeed(
                            "30-22222222-2",
                            "Carpa Térmica",
                            List.of("Carpa TÃ©rmica"),
                            80, 0, 80,
                            RecursoEstado.DISPONIBLE
                    )
            );

            List<RecursoNacional> recursosExistentes =
                    recursoRepository.findAll();

            for (RecursoSeed seed : recursosDemo) {

                OngNacional ong = ongsExistentes.stream()
                        .filter(o -> o.getCuit().equals(seed.cuitOng()))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException(
                                "No se encontró la ONG con CUIT " + seed.cuitOng()
                        ));

                boolean existe = recursosExistentes.stream()
                        .anyMatch(recurso ->
                                recurso.getOng() != null
                                && recurso.getOng().getId().equals(ong.getId())
                                && (
                                    recurso.getTipoRecurso().equalsIgnoreCase(seed.tipo())
                                    || seed.nombresAlternativos().stream()
                                        .anyMatch(alias -> recurso.getTipoRecurso()
                                                .equalsIgnoreCase(alias))
                                )
                        );

                if (!existe) {
                    RecursoNacional nuevoRecurso = RecursoNacional.builder()
                            .ong(ong)
                            .tipoRecurso(seed.tipo())
                            .cantidadTotal(seed.total())
                            .cantidadComprometida(seed.comprometido())
                            .cantidadDisponible(seed.disponible())
                            .estado(seed.estado())
                            .build();

                    RecursoNacional guardado =
                            recursoRepository.save(nuevoRecurso);

                    recursosExistentes.add(guardado);

                    System.out.println(
                            "Recurso creado: " + seed.tipo()
                            + " - ONG: " + ong.getNombre()
                    );
                }
            }

            System.out.println("Carga de datos de demostración finalizada.");
        };
    }
}
