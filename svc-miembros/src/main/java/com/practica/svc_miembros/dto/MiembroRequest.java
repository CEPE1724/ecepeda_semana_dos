package com.practica.svc_miembros.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class MiembroRequest {

    @NotBlank(message = "El nombre es requerido")
    private String nombre;

    @Email(message = "El formato del correo electronico es invalido")
    @NotBlank(message = "El correo electronico es requerido")
    private String email;

    @NotBlank(message = "El telefono es requerido")
    private String telefono;
}
