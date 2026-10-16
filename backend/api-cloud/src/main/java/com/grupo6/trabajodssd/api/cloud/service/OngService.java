package com.grupo6.trabajodssd.api.cloud.service;

import com.grupo6.trabajodssd.api.cloud.model.OngNacional;
import com.grupo6.trabajodssd.api.cloud.model.EstadoOng;
import com.grupo6.trabajodssd.api.cloud.model.OngNacional;
import com.grupo6.trabajodssd.api.cloud.repository.OngNacionalRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class OngService {

    private final OngNacionalRepository ongRepository;

    public OngService(OngNacionalRepository ongRepository) {
        this.ongRepository = ongRepository;
    }

    public OngNacional register(OngRegisterRequest request) {
        OngNacional ong = OngNacional.builder()
                .cuit(request.getCuit())
                .nombre(request.getNombre())
                .nivelCertificacion(request.getNivelCertificacion())
                .estado(EstadoOng.HABILITADA)
                .build();
        return ongRepository.save(ong);
    }

    public List<OngNacional> findAllEnabled() {
        return ongRepository.findAll().stream()
                .filter(ong -> ong.getEstado() == EstadoOng.HABILITADA)
                .collect(Collectors.toList());
    }

    record OngRegisterRequest(String cuit, String nombre, String nivelCertificacion) {}
}