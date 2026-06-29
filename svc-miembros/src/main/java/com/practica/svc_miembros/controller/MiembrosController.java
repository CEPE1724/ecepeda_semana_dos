package com.practica.svc_miembros.controller;

import com.practica.svc_miembros.dto.MiembroRequest;
import com.practica.svc_miembros.service.MiembrosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import java.util.Map;

@RestController
public class MiembrosController {

    @Autowired
    private MiembrosService miembrosService;

    @PostMapping
    public Map<String, Object> crearMiembro(@Valid @RequestBody MiembroRequest dto) {
        return miembrosService.crearMiembro(dto);
    }

    @GetMapping
    public Map<String, Object> listarMiembros() {
        return miembrosService.listarMiembros();
    }

    @GetMapping("/{id}")
    public Map<String, Object> obtenerMiembro(@PathVariable Long id) {
        return miembrosService.obtenerMiembro(id);
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("service", "svc-miembros", "status", "ok");
    }
}
