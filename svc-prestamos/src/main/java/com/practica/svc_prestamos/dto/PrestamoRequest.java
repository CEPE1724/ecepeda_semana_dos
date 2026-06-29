package com.practica.svc_prestamos.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PrestamoRequest {

    @NotNull(message = "El id del libro es requerido")
    private Long libroId;

    @NotNull(message = "El id del miembro es requerido")
    private Long miembroId;
}
