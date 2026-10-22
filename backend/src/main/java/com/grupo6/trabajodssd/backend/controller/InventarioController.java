package com.grupo6.trabajodssd.backend.controller;

import com.grupo6.trabajodssd.backend.dto.RecursoInventarioDto;
import com.grupo6.trabajodssd.backend.models.Usuario;
import com.grupo6.trabajodssd.backend.models.enums.Rol;
import com.grupo6.trabajodssd.backend.service.AuthenticatedUserService;
import com.grupo6.trabajodssd.backend.service.InventarioNacionalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/inventario")
@RequiredArgsConstructor
public class InventarioController {

    private final InventarioNacionalService inventarioNacionalService;
    private final AuthenticatedUserService authenticatedUserService;

    @GetMapping("/recursos")
    public List<RecursoInventarioDto> listarRecursos(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader) {
        Usuario usuario = authenticatedUserService.requireUser(authorizationHeader);
        authenticatedUserService.requireRole(usuario, Rol.REPRESENTANTE_ONG);
        return inventarioNacionalService.listarRecursos();
    }
}