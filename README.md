# Sistema de Gestión de Biblioteca Digital

Arquitectura de microservicios para una biblioteca digital, compuesta por 3 servicios Spring Boot (catálogo, préstamos, miembros), un API Gateway con NGINX, caché con Redis y persistencia en PostgreSQL. Todo orquestado con Docker Compose.

## Arquitectura

```
                        ┌─────────────────────┐
   Cliente  ───────────▶│  nginx-gateway :8080 │
                        └──────────┬───────────┘
              ┌────────────────────┼────────────────────┐
              ▼                    ▼                     ▼
     svc-catalogo :8084   svc-prestamos :8085    svc-miembros :8086
              │                    │                     │
              └────────────────────┼─────────────────────┘
                                   ▼
                      ┌─────────────────────────┐
                      │  redis-cache :6379      │  (cache, TTL 60s)
                      │  postgres :5432 (db     │  (persistencia)
                      │  "biblioteca")          │
                      └─────────────────────────┘
```

| Servicio | Puerto host | Context path | Entidad | Tabla |
|---|---|---|---|---|
| svc-catalogo | 8084 | `/catalogo` | Libro | `libros` |
| svc-prestamos | 8085 | `/prestamos` | Prestamo | `prestamos` |
| svc-miembros | 8086 | `/miembros` | Miembro | `miembros` |
| redis-cache | 6381 → 6379 | - | - | - |
| postgres | 5434 → 5432 | - | - | db `biblioteca` |
| nginx-gateway | 8080 → 80 | - | - | - |

Los 3 microservicios comparten la misma base de datos Postgres (`biblioteca`, una tabla por servicio) y la misma instancia de Redis, diferenciándose por el prefijo de cada clave (`catalogo:`, `prestamos:`, `miembros:`).

## Despliegue

### Requisitos
- Docker Desktop corriendo (el motor, no solo la app abierta).
- Puerto 8080 libre en el host (lo usa `nginx-gateway`). Si tienes otro contenedor usando ese puerto (p. ej. pgadmin), deténlo antes: `docker stop <nombre>`.

### Levantar todo el stack

```bash
cd ecepeda_semana_dos
docker compose up --build
```

Esto construye las 3 imágenes Spring Boot (Maven dentro del contenedor, sin necesidad de tener Java/Maven instalados localmente) y levanta los 6 contenedores: 3 microservicios + redis-cache + postgres + nginx-gateway.

### Verificar que todo está arriba

```bash
docker compose ps
```

Deberías ver los 6 servicios en estado `Up`/`Running`.

### Detener

```bash
docker compose down
```

Agrega `-v` si además quieres borrar el volumen de Postgres (`postgres_data`) y partir de una base de datos limpia.

## Patrón de caché con Redis

Cada servicio implementa el mismo patrón en su capa `service`:

1. Al pedir un recurso por `id` o el listado completo, primero se consulta Redis (`catalogo:{id}`, `catalogo:all`, etc.).
2. Si la clave existe (**cache hit**) se deserializa y se devuelve de inmediato — respuesta con `"fuente": "Cache Redis"`.
3. Si no existe (**cache miss**), se consulta PostgreSQL vía JPA, se guarda el resultado en Redis con TTL de 60 segundos, y se devuelve con `"fuente": "Base de datos"`.
4. Cada respuesta incluye `"tiempoMs"`, el tiempo real medido con `System.currentTimeMillis()` (no es un valor fijo), lo que permite comprobar en las capturas que la caché es consistentemente más rápida que la base de datos.
5. Cada `POST` (creación) invalida la clave de listado (`{servicio}:all`) para que el siguiente listado refleje el nuevo registro.

Ejemplo de respuesta:

```json
{
  "fuente": "Base de datos",
  "tiempoMs": 82,
  "datos": { "id": 1, "nombre": "Ana Torres", "email": "ana.torres@example.com" }
}
```

### Ver las claves generadas en Redis

```bash
docker exec ecepeda_semana_dos-redis-cache-1 redis-cli KEYS "*"
```

## Endpoints

Todos los servicios exponen el mismo patrón: `POST /`, `GET /`, `GET /{id}`, `GET /health`. `svc-prestamos` además expone `PUT /{id}/devolver`.

> **Nota:** al llamar a los endpoints de colección (`POST` y `GET` del listado) **directamente por puerto**, usa la barra final (`/catalogo/`, no `/catalogo`). Tomcat redirige (302) las peticiones a la raíz exacta del context-path para añadir el `/`; a través del Gateway esto no afecta porque NGINX ya reenvía con `/` incluida.

### svc-catalogo (`:8084`, gateway `/api/catalogo/`)

| Método | Ruta directa | Ruta vía gateway | Descripción |
|---|---|---|---|
| POST | `http://localhost:8084/catalogo/` | `http://localhost:8080/api/catalogo/` | Crea un libro |
| GET | `http://localhost:8084/catalogo/` | `http://localhost:8080/api/catalogo/` | Lista todos los libros (cache `catalogo:all`) |
| GET | `http://localhost:8084/catalogo/{id}` | `http://localhost:8080/api/catalogo/{id}` | Obtiene un libro por id (cache `catalogo:{id}`) |
| GET | `http://localhost:8084/catalogo/health` | `http://localhost:8080/api/catalogo/health` | Estado del servicio |

Body de creación (`LibroRequest`):
```json
{ "titulo": "Cien años de soledad", "autor": "Gabriel Garcia Marquez", "isbn": "978-0307474728", "categoria": "Novela" }
```

### svc-miembros (`:8086`, gateway `/api/miembros/`)

| Método | Ruta directa | Ruta vía gateway | Descripción |
|---|---|---|---|
| POST | `http://localhost:8086/miembros/` | `http://localhost:8080/api/miembros/` | Crea un miembro |
| GET | `http://localhost:8086/miembros/` | `http://localhost:8080/api/miembros/` | Lista todos los miembros (cache `miembros:all`) |
| GET | `http://localhost:8086/miembros/{id}` | `http://localhost:8080/api/miembros/{id}` | Obtiene un miembro por id (cache `miembros:{id}`) |
| GET | `http://localhost:8086/miembros/health` | `http://localhost:8080/api/miembros/health` | Estado del servicio |

Body de creación (`MiembroRequest`):
```json
{ "nombre": "Ana Torres", "email": "ana.torres@example.com", "telefono": "0991234567" }
```

### svc-prestamos (`:8085`, gateway `/api/prestamos/`)

| Método | Ruta directa | Ruta vía gateway | Descripción |
|---|---|---|---|
| POST | `http://localhost:8085/prestamos/` | `http://localhost:8080/api/prestamos/` | Registra un préstamo (estado `ACTIVO`) |
| GET | `http://localhost:8085/prestamos/` | `http://localhost:8080/api/prestamos/` | Lista todos los préstamos (cache `prestamos:all`) |
| GET | `http://localhost:8085/prestamos/{id}` | `http://localhost:8080/api/prestamos/{id}` | Obtiene un préstamo por id (cache `prestamos:{id}`) |
| PUT | `http://localhost:8085/prestamos/{id}/devolver` | `http://localhost:8080/api/prestamos/{id}/devolver` | Marca el préstamo como `DEVUELTO` |
| GET | `http://localhost:8085/prestamos/health` | `http://localhost:8080/api/prestamos/health` | Estado del servicio |

Body de creación (`PrestamoRequest`):
```json
{ "libroId": 1, "miembroId": 1 }
```

El `id` del préstamo se genera como `PRE` + UUID (string), a diferencia de `Libro` y `Miembro` que usan id autoincremental.

## Ejemplo de flujo de prueba (curl)

```bash
# 1. Crear libro y miembro
curl -X POST http://localhost:8080/api/catalogo/ -H "Content-Type: application/json" \
  -d '{"titulo":"1984","autor":"George Orwell","isbn":"978-0451524935","categoria":"Distopia"}'
curl -X POST http://localhost:8080/api/miembros/ -H "Content-Type: application/json" \
  -d '{"nombre":"Juan Perez","email":"juan.perez@example.com","telefono":"0987654321"}'

# 2. Primera consulta (Base de datos) vs segunda consulta (Cache Redis)
curl http://localhost:8080/api/catalogo/1
curl http://localhost:8080/api/catalogo/1

# 3. Registrar y devolver un prestamo
curl -X POST http://localhost:8080/api/prestamos/ -H "Content-Type: application/json" -d '{"libroId":1,"miembroId":1}'
curl -X PUT http://localhost:8080/api/prestamos/<id-devuelto>/devolver
```

## Variables de entorno (definidas en `docker-compose.yml`)

| Variable | Descripción | Valor en compose |
|---|---|---|
| `REDIS_HOST` | Host del contenedor Redis | `redis-cache` |
| `POSTGRES_HOST` | Host del contenedor Postgres | `postgres` |
| `POSTGRES_DB` | Base de datos compartida | `biblioteca` |
| `DB_USER` / `DB_PASS` | Credenciales de Postgres | `postgres` / `postgres` |

Cada servicio también puede ejecutarse fuera de Docker (`mvn spring-boot:run`) usando los valores por defecto de `application.properties` (`localhost` para Redis y Postgres).
