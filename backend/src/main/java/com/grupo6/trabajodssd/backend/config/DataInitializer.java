
package com.grupo6.trabajodssd.backend.config;

import com.grupo6.trabajodssd.backend.models.EstadoOng;
import com.grupo6.trabajodssd.backend.models.OngNacional;
import com.grupo6.trabajodssd.backend.repositories.OngNacionalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final OngNacionalRepository ongRepository;

    @Override
    public void run(String... args) {
        crearOActualizarOng(
                "30-12345678-9",
                "Cruz Roja Argentina",
                "NACIONAL",
                "carlos.ong"
        );

        crearOActualizarOng(
                "30-22222222-2",
                "Cascos Blancos",
                "REGIONAL",
                "maria.ong"
        );

        System.out.println("ONGs verificadas y vinculadas a sus responsables.");
    }

    private void crearOActualizarOng(
            String cuit,
            String nombre,
            String nivelCertificacion,
            String usernameResponsable
    ) {
        OngNacional ong = ongRepository.findByCuit(cuit)
                .orElseGet(() -> OngNacional.builder()
                        .cuit(cuit)
                        .nombre(nombre)
                        .nivelCertificacion(nivelCertificacion)
                        .estado(EstadoOng.HABILITADA)
                        .build());

        ong.setUsernameResponsable(usernameResponsable);

        ongRepository.save(ong);
    }
}
