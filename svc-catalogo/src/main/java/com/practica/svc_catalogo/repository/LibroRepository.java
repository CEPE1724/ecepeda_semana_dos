package com.practica.svc_catalogo.repository;

import com.practica.svc_catalogo.model.Libro;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LibroRepository extends JpaRepository<Libro, Long> {
}
