package com.grupo6.trabajodssd.backend.controller;

import com.grupo6.trabajodssd.backend.dto.RecursoInventarioDto;
import com.grupo6.trabajodssd.backend.dto.OngNacionalDto;
import com.grupo6.trabajodssd.backend.service.InventarioNacionalService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/inventario")
@RequiredArgsConstructor
public class InventarioController {

    private final InventarioNacionalService inventarioNacionalService;

    @GetMapping("/recursos")
    public List<RecursoInventarioDto> listarRecursos() {
        return inventarioNacionalService.listarRecursos();
    }
    
    @GetMapping("/ongs")
    public List<OngNacionalDto> listarOngs() {
        return inventarioNacionalService.listarOngsHabilitadas();
    }
}