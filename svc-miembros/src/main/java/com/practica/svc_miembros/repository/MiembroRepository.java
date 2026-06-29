package com.practica.svc_miembros.repository;

import com.practica.svc_miembros.model.Miembro;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MiembroRepository extends JpaRepository<Miembro, Long> {
    Optional<Miembro> findByEmail(String email);
}
