package com.practica.svc_catalogo.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.practica.svc_catalogo.dto.LibroRequest;
import com.practica.svc_catalogo.model.Libro;
import com.practica.svc_catalogo.repository.LibroRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Service
public class CatalogoService {

    private static final String CACHE_ALL_KEY = "catalogo:all";
    private static final long CACHE_TTL_SECONDS = 60;

    @Autowired
    private LibroRepository libroRepository;

    @Autowired
    private StringRedisTemplate redis;

    @Autowired
    private ObjectMapper objectMapper;

    public Map<String, Object> crearLibro(LibroRequest dto) {
        Libro libro = new Libro();
        libro.setTitulo(dto.getTitulo());
        libro.setAutor(dto.getAutor());
        libro.setIsbn(dto.getIsbn());
        libro.setCategoria(dto.getCategoria());
        libro.setDisponible(true);
        libroRepository.save(libro);

        redis.delete(CACHE_ALL_KEY);
        return Map.of("mensaje", "Libro creado con exito", "id", libro.getId());
    }

    public Map<String, Object> obtenerLibro(Long id) {
        String cacheKey = "catalogo:" + id;
        long inicio = System.currentTimeMillis();

        String cacheado = redis.opsForValue().get(cacheKey);
        if (cacheado != null) {
            try {
                Libro libro = objectMapper.readValue(cacheado, Libro.class);
                long tiempoMs = System.currentTimeMillis() - inicio;
                return Map.of("fuente", "Cache Redis", "tiempoMs", tiempoMs, "datos", libro);
            } catch (Exception e) {
                redis.delete(cacheKey);
            }
        }

        Optional<Libro> libroOpt = libroRepository.findById(id);
        long tiempoMs = System.currentTimeMillis() - inicio;
        if (libroOpt.isEmpty()) {
            return Map.of("mensaje", "Libro no encontrado");
        }

        Libro libro = libroOpt.get();
        try {
            redis.opsForValue().set(cacheKey, objectMapper.writeValueAsString(libro), CACHE_TTL_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            System.out.println(e.toString());
        }
        return Map.of("fuente", "Base de datos", "tiempoMs", tiempoMs, "datos", libro);
    }

    public Map<String, Object> listarLibros() {
        long inicio = System.currentTimeMillis();

        String cacheado = redis.opsForValue().get(CACHE_ALL_KEY);
        if (cacheado != null) {
            try {
                List<Libro> libros = objectMapper.readValue(cacheado, new TypeReference<List<Libro>>() {});
                long tiempoMs = System.currentTimeMillis() - inicio;
                return Map.of("fuente", "Cache Redis", "tiempoMs", tiempoMs, "datos", libros);
            } catch (Exception e) {
                redis.delete(CACHE_ALL_KEY);
            }
        }

        List<Libro> libros = libroRepository.findAll();
        long tiempoMs = System.currentTimeMillis() - inicio;
        try {
            redis.opsForValue().set(CACHE_ALL_KEY, objectMapper.writeValueAsString(libros), CACHE_TTL_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            System.out.println(e.toString());
        }
        return Map.of("fuente", "Base de datos", "tiempoMs", tiempoMs, "datos", libros);
    }
}
