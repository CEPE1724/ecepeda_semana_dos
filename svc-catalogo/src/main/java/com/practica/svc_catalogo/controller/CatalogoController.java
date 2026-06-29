package com.practica.svc_catalogo.controller;

import com.practica.svc_catalogo.dto.LibroRequest;
import com.practica.svc_catalogo.service.CatalogoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import java.util.Map;

@RestController
public class CatalogoController {

    @Autowired
    private CatalogoService catalogoService;

    @PostMapping
    public Map<String, Object> crearLibro(@Valid @RequestBody LibroRequest dto) {
        return catalogoService.crearLibro(dto);
    }

    @GetMapping
    public Map<String, Object> listarLibros() {
        return catalogoService.listarLibros();
    }

    @GetMapping("/{id}")
    public Map<String, Object> obtenerLibro(@PathVariable Long id) {
        return catalogoService.obtenerLibro(id);
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("service", "svc-catalogo", "status", "ok");
    }
}
