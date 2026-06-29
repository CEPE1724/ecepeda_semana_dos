package com.practica.svc_miembros.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.practica.svc_miembros.dto.MiembroRequest;
import com.practica.svc_miembros.model.Miembro;
import com.practica.svc_miembros.repository.MiembroRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Service
public class MiembrosService {

    private static final String CACHE_ALL_KEY = "miembros:all";
    private static final long CACHE_TTL_SECONDS = 60;

    @Autowired
    private MiembroRepository miembroRepository;

    @Autowired
    private StringRedisTemplate redis;

    @Autowired
    private ObjectMapper objectMapper;

    public Map<String, Object> crearMiembro(MiembroRequest dto) {
        Miembro miembro = new Miembro();
        miembro.setNombre(dto.getNombre());
        miembro.setEmail(dto.getEmail());
        miembro.setTelefono(dto.getTelefono());
        miembro.setFechaRegistro(new Date().toString());
        miembroRepository.save(miembro);

        redis.delete(CACHE_ALL_KEY);
        return Map.of("mensaje", "Miembro creado con exito", "id", miembro.getId());
    }

    public Map<String, Object> obtenerMiembro(Long id) {
        String cacheKey = "miembros:" + id;
        long inicio = System.currentTimeMillis();

        String cacheado = redis.opsForValue().get(cacheKey);
        if (cacheado != null) {
            try {
                Miembro miembro = objectMapper.readValue(cacheado, Miembro.class);
                long tiempoMs = System.currentTimeMillis() - inicio;
                return Map.of("fuente", "Cache Redis", "tiempoMs", tiempoMs, "datos", miembro);
            } catch (Exception e) {
                redis.delete(cacheKey);
            }
        }

        Optional<Miembro> miembroOpt = miembroRepository.findById(id);
        long tiempoMs = System.currentTimeMillis() - inicio;
        if (miembroOpt.isEmpty()) {
            return Map.of("mensaje", "Miembro no encontrado");
        }

        Miembro miembro = miembroOpt.get();
        try {
            redis.opsForValue().set(cacheKey, objectMapper.writeValueAsString(miembro), CACHE_TTL_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            System.out.println(e.toString());
        }
        return Map.of("fuente", "Base de datos", "tiempoMs", tiempoMs, "datos", miembro);
    }

    public Map<String, Object> listarMiembros() {
        long inicio = System.currentTimeMillis();

        String cacheado = redis.opsForValue().get(CACHE_ALL_KEY);
        if (cacheado != null) {
            try {
                List<Miembro> miembros = objectMapper.readValue(cacheado, new TypeReference<List<Miembro>>() {});
                long tiempoMs = System.currentTimeMillis() - inicio;
                return Map.of("fuente", "Cache Redis", "tiempoMs", tiempoMs, "datos", miembros);
            } catch (Exception e) {
                redis.delete(CACHE_ALL_KEY);
            }
        }

        List<Miembro> miembros = miembroRepository.findAll();
        long tiempoMs = System.currentTimeMillis() - inicio;
        try {
            redis.opsForValue().set(CACHE_ALL_KEY, objectMapper.writeValueAsString(miembros), CACHE_TTL_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            System.out.println(e.toString());
        }
        return Map.of("fuente", "Base de datos", "tiempoMs", tiempoMs, "datos", miembros);
    }
}
