package com.practica.svc_prestamos.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.practica.svc_prestamos.dto.PrestamoRequest;
import com.practica.svc_prestamos.model.Prestamo;
import com.practica.svc_prestamos.repository.PrestamoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class PrestamosService {

    private static final String CACHE_ALL_KEY = "prestamos:all";
    private static final long CACHE_TTL_SECONDS = 60;

    @Autowired
    private PrestamoRepository prestamoRepository;

    @Autowired
    private StringRedisTemplate redis;

    @Autowired
    private ObjectMapper objectMapper;

    public Map<String, Object> crearPrestamo(PrestamoRequest dto) {
        String id = "PRE" + UUID.randomUUID();
        Prestamo prestamo = new Prestamo();
        prestamo.setId(id);
        prestamo.setLibroId(dto.getLibroId());
        prestamo.setMiembroId(dto.getMiembroId());
        prestamo.setFechaPrestamo(new Date().toString());
        prestamo.setEstado("ACTIVO");
        prestamoRepository.save(prestamo);

        redis.delete(CACHE_ALL_KEY);
        return Map.of("mensaje", "Prestamo registrado con exito", "id", id);
    }

    public Map<String, Object> obtenerPrestamo(String id) {
        String cacheKey = "prestamos:" + id;
        long inicio = System.currentTimeMillis();

        String cacheado = redis.opsForValue().get(cacheKey);
        if (cacheado != null) {
            try {
                Prestamo prestamo = objectMapper.readValue(cacheado, Prestamo.class);
                long tiempoMs = System.currentTimeMillis() - inicio;
                return Map.of("fuente", "Cache Redis", "tiempoMs", tiempoMs, "datos", prestamo);
            } catch (Exception e) {
                redis.delete(cacheKey);
            }
        }

        Optional<Prestamo> prestamoOpt = prestamoRepository.findById(id);
        long tiempoMs = System.currentTimeMillis() - inicio;
        if (prestamoOpt.isEmpty()) {
            return Map.of("mensaje", "Prestamo no encontrado");
        }

        Prestamo prestamo = prestamoOpt.get();
        try {
            redis.opsForValue().set(cacheKey, objectMapper.writeValueAsString(prestamo), CACHE_TTL_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            System.out.println(e.toString());
        }
        return Map.of("fuente", "Base de datos", "tiempoMs", tiempoMs, "datos", prestamo);
    }

    public Map<String, Object> listarPrestamos() {
        long inicio = System.currentTimeMillis();

        String cacheado = redis.opsForValue().get(CACHE_ALL_KEY);
        if (cacheado != null) {
            try {
                List<Prestamo> prestamos = objectMapper.readValue(cacheado, new TypeReference<List<Prestamo>>() {});
                long tiempoMs = System.currentTimeMillis() - inicio;
                return Map.of("fuente", "Cache Redis", "tiempoMs", tiempoMs, "datos", prestamos);
            } catch (Exception e) {
                redis.delete(CACHE_ALL_KEY);
            }
        }

        List<Prestamo> prestamos = prestamoRepository.findAll();
        long tiempoMs = System.currentTimeMillis() - inicio;
        try {
            redis.opsForValue().set(CACHE_ALL_KEY, objectMapper.writeValueAsString(prestamos), CACHE_TTL_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            System.out.println(e.toString());
        }
        return Map.of("fuente", "Base de datos", "tiempoMs", tiempoMs, "datos", prestamos);
    }

    public Map<String, Object> devolverPrestamo(String id) {
        Optional<Prestamo> prestamoOpt = prestamoRepository.findById(id);
        if (prestamoOpt.isEmpty()) {
            return Map.of("mensaje", "Prestamo no encontrado");
        }

        Prestamo prestamo = prestamoOpt.get();
        prestamo.setEstado("DEVUELTO");
        prestamo.setFechaDevolucion(new Date().toString());
        prestamoRepository.save(prestamo);

        redis.delete("prestamos:" + id);
        redis.delete(CACHE_ALL_KEY);
        return Map.of("mensaje", "Prestamo devuelto con exito", "id", id);
    }
}
