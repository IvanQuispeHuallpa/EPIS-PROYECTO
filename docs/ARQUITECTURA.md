# Arquitectura del Sistema EPIS

## Componentes

```
┌─────────────────────────────────────────────────────────────────────┐
│                         EPIS System                                 │
│                                                                     │
│  ┌─────────────────────┐    ┌──────────────────────────────────┐   │
│  │   EPIS Monolith     │    │        APIs Layer                │   │
│  │   (port 8087)       │    │                                  │   │
│  │   BD: epis          │    │  ┌───────────────────────────┐   │   │
│  │                     │    │  │ EPIS Data API (port 8089) │   │   │
│  │  Módulos:           │    │  │ HTTPS · BD: epis          │   │   │
│  │  - SISTA            │    │  │ Objetos, entregas,        │   │   │
│  │  - Tutoria          │    │  │ catálogos, estadísticas   │   │   │
│  │  - RSU              │    │  └───────────────────────────┘   │   │
│  └──────┬──────────────┘    │  ┌───────────────────────────┐   │   │
│         │ iframe            │  │ Users API (port 8091)     │   │   │
│  ┌──────▼──────────────┐   │  │ HTTPS · BD: epis          │   │   │
│  │ Objetos Microservice │   │  │ CRUD usuarios + auth      │   │   │
│  │ (port 8088)          │   │  └───────────────────────────┘   │   │
│  │ SIN BD               │   └──────────────────────────────────┘   │
│  │ Consume EPIS Data    │                                          │
│  │ API via HTTP         │    ┌──────────────────────────────────┐   │
│  │ UI via iframe        │    │   Desktop App (Java Swing)          │   │
│  └──────────────────────┘    │   Admin · consume Users API     │   │
│                              └──────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────┘
```

## Puertos

| Proyecto | Puerto | BD | HTTPS | Consume |
|----------|--------|-----|-------|---------|
| EPIS Monolith | 8087 | `epis` | No | — (módulos internos) |
| Objetos Microservice | 8088 | — | No | EPIS Data API:8089 (via RestTemplate) |
| EPIS Data API (api-rest) | 8089 | `epis` | Sí | — |
| Users API (api-usuarios) | 8091 | `epis` | Sí | — |
| Admin Desktop (Java) | — | — | — | Users API:8091 (via HttpClient) |

## Comunicación

### Flujo iframe (UI objetos perdidos)
```
Usuario → Monolith:8087 (sidebar) → /objetos-embed
  → iframe → Microservice:8088 (Thymeleaf UI)
    → Microservice llama EPIS Data API:8089 (HTTP)
      → API consulta BD `epis`
```

### Flujo admin desktop
```
Usuario → Desktop App (Java Swing)
  → HTTPS → Users API:8091 (JSON)
    → API consulta BD `epis` (tabla usuarios + usuario_login)
```

## Bases de datos

| BD | Proyectos | Script |
|----|-----------|--------|
| `epis` | Monolith + api-rest + api-usuarios | `database/mysql/epis.sql` |

Solo 1 BD: `epis`. El microservicio no tiene BD propia.

## HTTPS

| Proyecto | Certificado | Password |
|----------|-------------|----------|
| EPIS Data API (api-rest) | `keystore.p12` | `apirest` |
| Users API (api-usuarios) | `keystore.p12` | `usuariosapi` |

Certificados autofirmados para desarrollo.

## Autenticación

- **APIs**: Form login (Spring Security) + endpoint `/authenticate` para clientes no-browser
- **Desktop App**: POST a `/api/usuarios/authenticate`, mantiene sesión HTTP
- **Microservicio**: Form login propio; userDetailsService consume Users API via `ApiClient`
- **Monolith**: Form login (Spring Security local, BD `epis`)

## Aprovisionamiento

1. MySQL corriendo
2. Ejecutar `database/mysql/epis.sql`
3. Iniciar proyectos (orden indiferente):
   - `api-usuarios/` → `mvnw.cmd spring-boot:run` (8091)
   - `api-rest/` → `mvnw.cmd spring-boot:run` (8089)
   - `objetos-microservice/` → `mvnw.cmd spring-boot:run` (8088)
   - EPIS Monolith → `mvnw.cmd spring-boot:run` (8087)
4. Admin Desktop Java: `cd admin-desktop-java && mvnw.cmd package -q && java -jar target\admin-desktop-java-1.0.0.jar`

## Decisiones de diseño

1. **Microservicio sin BD**: Objetos perdidos consume la API REST en vez de tener BD propia. La UI Thymeleaf se mantiene, el backend cambia de JPA a RestTemplate. Centraliza el acceso a datos.

2. **API de usuarios separada**: Se creó `api-usuarios` (no endpoints dentro de `api-rest`) para que sea consumida exclusivamente por la app de escritorio, sin mezclar responsabilidades.

3. **Módulo Admin → Python Desktop**: El módulo de administración de usuarios se traslada a una aplicación de escritorio Python/Tkinter. Gestión de usuarios sin navegador.

4. **HTTPS solo en APIs expuestas**: Las APIs externas usan HTTPS. Monolith y microservicio usan HTTP.
