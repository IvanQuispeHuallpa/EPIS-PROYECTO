# EPIS — Agent Guide

Spring Boot 3.3.5 / Java 17 / MySQL / Thymeleaf / Maven + Java Swing.

---

## Build & test

```powershell
./mvnw.cmd compile -q              # quick compile check (any project)
./mvnw.cmd clean package -DskipTests   # production JAR
```

No unit tests. All projects use `@SpringBootTest` integration tests (skip by default).

---

## Architecture — projects

| Project | Port | BD | HTTPS | Role |
|---------|------|-----|-------|------|
| **EPIS** (monolith) | 8087 | `epis` | No | SISTA, Tutoria, RSU, Dashboard |
| **objetos-microservice** | 8088 | — | No | Objetos Perdidos UI (consume api-rest) |
| **api-rest** | 8089 | `epis` | Si | EPIS Data API (objetos, entregas, catalogos) |
| **api-usuarios** | 8091 | `epis` | Si | Users API (CRUD + auth) |
| **admin-desktop-java** (Java) | — | — | — | Plantilla Swing (consume Users API) |

```
EPIS_FINAL/
├── src/                          # EPIS Monolith (port 8087)
├── api-rest/                     # EPIS Data API (port 8089, HTTPS)
├── api-usuarios/                 # Users API (port 8091, HTTPS)
├── objetos-microservice/         # Objetos UI (port 8088, sin BD)
├── admin-desktop-java/           # Java Swing desktop app (plantilla)
├── database/
│   ├── mysql/epis.sql            # BD unica MySQL (idempotente)

├── docs/
│   ├── API.md                    # EPIS Data API endpoints
│   ├── ARQUITECTURA.md           # Arquitectura completa
│   └── GUIA_USO.md               # Guia de uso completa
```

---

## Database

- **MySQL only** (driver `mysql-connector-j`). Single script: `database/mysql/epis.sql`.
- `spring.jpa.hibernate.ddl-auto=none` en todos los proyectos JPA.
- Credenciales via env vars: `DATABASE_URL` / `DB_USER` / `DB_PASSWORD`.

---

## Run order (indiferente, solo BD primero)

1. MySQL → ejecutar `database/mysql/epis.sql`
2. `api-usuarios` → `mvnw.cmd spring-boot:run` (8091)
3. `api-rest` → `mvnw.cmd spring-boot:run` (8089)
4. `objetos-microservice` → `mvnw.cmd spring-boot:run` (8088)
5. EPIS Monolith → `mvnw.cmd spring-boot:run` (8087)
6. Desktop Java: `cd admin-desktop-java && mvnw.cmd package -q && java -jar target\admin-desktop-java-1.0.0.jar`

**Auto-inicio completo**: `.\start.ps1` lanza los 4 servicios (api-usuarios, api-rest, objetos-microservice, monolith) y ejecuta smoke tests HTTP contra cada uno. Parámetros: `-NoTests` solo iniciar, `-Service <nombre>` un servicio, `-SkipDB` saltar verificación MySQL.

**Menú interactivo**: `.\start.ps1` sin parámetros abre un menú con opciones para verificar MySQL, iniciar servicios (todos o individual), ejecutar smoke tests, y liberar puertos (8087-8091).

**Características del menú:**
- **Monitor del sistema** (opción 2): dashboard en vivo con estado de cada servicio, PID, uptime, memoria, CPU/RAM del sistema, y últimas líneas de cada log. Refresca cada 5s.
- **Auto-recuperación**: al iniciar un servicio, si el puerto está ocupado lo cierra automáticamente antes de intentar de nuevo.
- **Logs persistentes**: cada servicio escribe su salida a `%TEMP%\epis-logs\{nombre}.log`.
- **Visor de logs** (opción 7): muestra las últimas 50 líneas de cualquier servicio, con refresco manual.
- **Smoke tests** (opción 5): prueba cada endpoint (login, GET, POST) con colores y tiempos de respuesta.

---

## Key conventions

- APIs internas (api-rest, api-usuarios) usan HTTPS (cert autofirmado en dev).
- Microservicio consume api-rest via RestTemplate (no tiene BD).
- Desktop app consume api-usuarios via `java.net.http.HttpClient`.
- Patrón desktop: HttpClient nativo + regex JSON + SwingWorker + JTable.
- Monolith usa JPA + JdbcTemplate (modulos mixtos), sin APIs intermedias — va directo a BD.
- Templates Thymeleaf en `src/main/resources/templates/`.
- Login: Form login en el monolith; form login en APIs internas.
- objetos-microservice es **publico** (permitAll + CSRF disabled) — sin login, diseñado para iframe desde el monolith.
- Scheduling: `AlertaInasistenciaScheduler` via `@EnableScheduling`.
