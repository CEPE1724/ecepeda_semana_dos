package com.practica.svc_catalogo.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LibroRequest {

    @NotBlank(message = "El titulo es requerido")
    private String titulo;

    @NotBlank(message = "El autor es requerido")
    private String autor;

    @NotBlank(message = "El ISBN es requerido")
    private String isbn;

    @NotBlank(message = "La categoria es requerida")
    private String categoria;
}
