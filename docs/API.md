# API REST — EPIS Data API (api-rest :8089)

## Descripción

API REST que expone los datos del módulo de Objetos Perdidos como endpoints JSON. Hace de puente entre BD `epis` y componentes externos.

- **Puerto**: 8089
- **HTTPS**: Sí (cert autofirmado, keystore `keystore.p12` pass `apirest`)
- **Base de datos**: `epis` (MySQL, misma BD que monolith y api-usuarios)
- **Autenticación**: Form login Spring Security
- **Formato**: JSON

---

## Endpoints

### Objetos

| Método | Ruta | Descripción | Autenticación |
|--------|------|-------------|---------------|
| GET | `/api/objetos` | Listar (`?buscar=` `&estado=`) | Cualquier autenticado |
| GET | `/api/objetos/{id}` | Obtener por ID | Cualquier autenticado |
| POST | `/api/objetos` | Crear objeto | Cualquier autenticado |
| PUT | `/api/objetos/{id}` | Actualizar | Cualquier autenticado |
| POST | `/api/objetos/{id}/confirmar` | Confirmar publicación | Solo TUTOR |
| POST | `/api/objetos/{id}/rechazar` | Rechazar reporte | Solo TUTOR |
| GET | `/api/objetos/{id}/fotos` | Fotos del objeto | Cualquier autenticado |
| POST | `/api/objetos/{id}/entregar` | Registrar entrega | Solo TUTOR |
| GET | `/api/objetos/{id}/entregas` | Entregas del objeto | Cualquier autenticado |
| GET | `/api/objetos/{id}/historial` | Historial del objeto | Cualquier autenticado |

### Entregas

| Método | Ruta | Descripción | Autenticación |
|--------|------|-------------|---------------|
| GET | `/api/entregas` | Todas las entregas | Cualquier autenticado |
| POST | `/api/entregas/{id}/anular` | Anular entrega | Solo TUTOR |

### Historial

| Método | Ruta | Descripción | Autenticación |
|--------|------|-------------|---------------|
| GET | `/api/historial` | Todo el historial | Cualquier autenticado |

### Estadísticas

| Método | Ruta | Descripción | Autenticación |
|--------|------|-------------|---------------|
| GET | `/api/estadisticas` | Totales (entregados, pendientes, etc.) | Cualquier autenticado |

### Catálogos

| Método | Ruta | Descripción | Autenticación |
|--------|------|-------------|---------------|
| GET | `/api/catalogos/clases` | Clases de objeto | Cualquier autenticado |
| GET | `/api/catalogos/aulas` | Aulas | Cualquier autenticado |
| GET | `/api/catalogos/laboratorios` | Laboratorios | Cualquier autenticado |
| GET | `/api/catalogos/ambientes` | Ambientes generales | Cualquier autenticado |
| GET | `/api/catalogos/escuelas` | Escuelas | Cualquier autenticado |

---

## Ejemplos

```bash
# Login
curl -k -c cookies.txt -X POST https://localhost:8089/login \
  -d "username=tutor@virtual.upt.pe&password=123456" -L

# Listar
curl -k -b cookies.txt https://localhost:8089/api/objetos

# Crear
curl -k -b cookies.txt -X POST https://localhost:8089/api/objetos \
  -H "Content-Type: application/json" \
  -d '{"codigo":"R-001","nombreObjeto":"Calculadora","descripcion":"FX-991","personaEncontro":"Juan","tipoUbicacion":"laboratorio","idUbicacion":1,"idClaseObjeto":4}'
```

---

## Códigos de estado

| Código | Significado |
|--------|-------------|
| 200 | Operación exitosa |
| 201 | Creado |
| 400 | Datos inválidos |
| 401 | No autenticado |
| 403 | No tiene el rol requerido (TUTOR) |
| 404 | No encontrado |

---

## Credenciales de prueba

| Usuario | Rol | Password |
|---------|-----|----------|
| `iq2023078707@virtual.upt.pe` | ADMIN | 123456 |
| `tutor@virtual.upt.pe` | TUTOR | 123456 |
| `docente@virtual.upt.pe` | DOCENTE | 123456 |
| `estudiante@virtual.upt.pe` | ALUMNO | 123456 |
