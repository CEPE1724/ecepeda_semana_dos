package com.practica.svc_prestamos.model;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "prestamos")
public class Prestamo {

    @Id
    private String id;

    private Long libroId;
    private Long miembroId;
    private String fechaPrestamo;
    private String fechaDevolucion;
    private String estado;
}
