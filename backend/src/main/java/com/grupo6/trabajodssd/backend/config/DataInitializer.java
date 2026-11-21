package com.grupo6.trabajodssd.backend.config;

import com.grupo6.trabajodssd.backend.models.EstadoOng;
import com.grupo6.trabajodssd.backend.models.OngNacional;
import com.grupo6.trabajodssd.backend.repositories.OngNacionalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final OngNacionalRepository ongRepository;

    @Override
    public void run(String... args) {
        if (ongRepository.count() == 0) {
            OngNacional cruzRoja = OngNacional.builder()
                    .cuit("30-12345678-9")
                    .nombre("Cruz Roja Argentina")
                    .nivelCertificacion("NACIONAL")
                    .estado(EstadoOng.HABILITADA)
                    .usernameResponsable("carlos.ong")
                    .build();

            OngNacional cascosBlancos = OngNacional.builder()
                    .cuit("30-22222222-2")
                    .nombre("Cascos Blancos")
                    .nivelCertificacion("REGIONAL")
                    .estado(EstadoOng.HABILITADA)
                    .usernameResponsable("maria.ong")
                    .build();

            ongRepository.saveAll(List.of(cruzRoja, cascosBlancos));
            System.out.println("ONGs vinculadas a usuarios cargadas en Backend.");
        }
    }
}