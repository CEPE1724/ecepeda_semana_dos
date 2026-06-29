package com.practica.svc_prestamos.controller;

import com.practica.svc_prestamos.dto.PrestamoRequest;
import com.practica.svc_prestamos.service.PrestamosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import java.util.Map;

@RestController
public class PrestamosController {

    @Autowired
    private PrestamosService prestamosService;

    @PostMapping
    public Map<String, Object> crearPrestamo(@Valid @RequestBody PrestamoRequest dto) {
        return prestamosService.crearPrestamo(dto);
    }

    @GetMapping
    public Map<String, Object> listarPrestamos() {
        return prestamosService.listarPrestamos();
    }

    @GetMapping("/{id}")
    public Map<String, Object> obtenerPrestamo(@PathVariable String id) {
        return prestamosService.obtenerPrestamo(id);
    }

    @PutMapping("/{id}/devolver")
    public Map<String, Object> devolverPrestamo(@PathVariable String id) {
        return prestamosService.devolverPrestamo(id);
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("service", "svc-prestamos", "status", "ok");
    }
}
