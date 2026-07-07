# Guia de uso — Sistema EPIS

Sistema de gestion academica modular. 4 proyectos Spring Boot + 1 app de escritorio Java (Swing).

---

## Requisitos

| Herramienta | Version |
|-------------|---------|
| Java | 17+ (JDK) |
| MySQL | 8.0+ (o MariaDB 10.4+) |
| Maven | 3.9+ (o usar `mvnw.cmd` incluido) |
| Java desktop | **0 dependencias externas** — solo JDK |

### Puertos

| Proyecto | Puerto | HTTPS |
|----------|--------|-------|
| EPIS Monolith | 8087 | No |
| Objetos Microservice | 8088 | No |
| EPIS Data API (api-rest) | 8089 | Si |
| Users API (api-usuarios) | 8091 | Si |
| Desktop Java | — | — (consume Users API via HTTPS) |

---

## 1. Base de datos

Una sola BD MySQL: `epis`

```powershell
# PowerShell
Get-Content database/mysql/epis.sql | mysql -u root

# O cmd
mysql -u root < database\mysql\epis.sql
```

O desde MySQL Workbench: abre `database/mysql/epis.sql` y ejecutalo.

Credenciales por defecto:
- Host: `localhost:3306`
- Usuario: `root`
- Contrasena: _(vacia)_

> Si tu MySQL usa distinto usuario/contraseña, define las variables de entorno `DB_USER` y `DB_PASSWORD`, o edita `application.properties`.

---

## 2. Proyectos

### Monolito EPIS (puerto 8087)

```powershell
cd EPIS_FINAL
.\mvnw.cmd spring-boot:run
```

Modulos: SISTA, Tutoria, RSU, Dashboard.

Abrir: [http://localhost:8087](http://localhost:8087)

### EPIS Data API (puerto 8089, HTTPS)

```powershell
cd EPIS_FINAL\api-rest
.\mvnw.cmd spring-boot:run
```

API REST de objetos perdidos, catalogos, entregas, estadisticas. Consume BD `epis`.

Endpoints: [https://localhost:8089/api/](https://localhost:8089/api/)

### Users API (puerto 8091, HTTPS)

```powershell
cd EPIS_FINAL\api-usuarios
.\mvnw.cmd spring-boot:run
```

API REST de usuarios. CRUD + autenticacion. Consume BD `epis` (tablas `usuarios` + `usuarios_login`).

Endpoints: [https://localhost:8091/api/usuarios/](https://localhost:8091/api/usuarios/)

### Objetos Microservice (puerto 8088)

```powershell
cd EPIS_FINAL\objetos-microservice
.\mvnw.cmd spring-boot:run
```

UI Thymeleaf de objetos perdidos. **No tiene BD propia** — consume EPIS Data API via RestTemplate.

Abrir: [http://localhost:8088](http://localhost:8088)

Tambien se accede desde el sidebar del monolith (iframe) en [http://localhost:8087/objetos-embed](http://localhost:8087/objetos-embed)

### Admin Desktop — Java (Swing)

```powershell
cd EPIS_FINAL\admin-desktop-java
mvnw.cmd package -q
java -jar target\admin-desktop-java-1.0.0.jar
```

App Swing nativa (0 dependencias externas): HttpClient nativo, regex JSON, SwingWorker, JTable.

---

## 3. Orden de ejecucion

Cualquier orden funciona. Solo la BD debe estar creada primero.

```
1. MySQL → database/mysql/epis.sql
2. api-usuarios (8091)
3. api-rest (8089)
4. objetos-microservice (8088)
5. EPIS Monolith (8087)
6. admin-desktop-java
```

---

## 4. Credenciales de prueba

Todos los usuarios tienen contrasena **123456** (bcrypt).

| Usuario (email) | Rol | Acceso |
|-----------------|-----|--------|
| `iq2023078707@virtual.upt.pe` | ADMIN | Todo el sistema + admin de usuarios |
| `tutor@virtual.upt.pe` | TUTOR | Tutoria, SISTA, Objetos, RSU |
| `docente@virtual.upt.pe` | DOCENTE | Tutoria (calificaciones), Objetos |
| `estudiante@virtual.upt.pe` | ALUMNO | Dashboard, Tutoria (solo lectura), Objetos |

> Los emails deben terminar en `@virtual.upt.pe` o `@upt.pe` — validacion del login.

---

## 5. Monolito EPIS (modulos)

### Dashboard (`/dashboard`)

Panel principal con metricas: estudiantes, docentes, cursos, actividad operativa.

### Admin — Usuarios (`/admin/usuarios`)

Solo ADMIN. CRUD de usuarios. Pero ahora tambien se puede usar la app de escritorio.

### SISTA (`/sista`)

Gestion academica: estudiantes, docentes, apoderados, intervenciones, alertas de inasistencia.

### Tutoria (`/tutoria`)

Seguimiento estudiantil: notas, citaciones, entrevistas, inasistencias, justificaciones, charlas, comunicados.

### RSU (`/rsu`)

Responsabilidad Social: proyectos, actividades, participantes, beneficiarios, evidencias, concursos.

---

## 6. Objetos Perdidos

### UI Thymeleaf (microservicio :8088)

| Ruta | Descripcion | Rol |
|------|-------------|-----|
| `/objetos` | Lista de objetos (filtros + fotos) | Todos |
| `/objetos/nuevo` | Reportar objeto encontrado | Todos |
| `/objetos/pendientes` | Pendientes de confirmacion | Cualquier autenticado |
| `/objetos/editar/{id}` | Editar objeto | Cualquier autenticado |
| `/objetos/confirmar/{id}` | Confirmar (publicar) | TUTOR |
| `/objetos/rechazar/{id}` | Rechazar reporte | TUTOR |
| `/entregas` | Lista de entregas | Cualquier autenticado |
| `/entregas/nuevo/{idObjeto}` | Registrar entrega | TUTOR |
| `/entregas/anular/{id}` | Anular entrega | TUTOR |
| `/historial` | Trazabilidad completa | Cualquier autenticado |

### API REST (api-rest :8089)

| Metodo | Ruta | Descripcion | Rol |
|--------|------|-------------|-----|
| GET | `/api/objetos` | Listar (`?buscar=` `?estado=`) | Autenticado |
| GET | `/api/objetos/{id}` | Obtener por ID | Autenticado |
| POST | `/api/objetos` | Crear objeto | Autenticado |
| PUT | `/api/objetos/{id}` | Actualizar | Autenticado |
| POST | `/api/objetos/{id}/confirmar` | Confirmar | TUTOR |
| POST | `/api/objetos/{id}/rechazar` | Rechazar | TUTOR |
| GET | `/api/objetos/{id}/fotos` | Fotos | Autenticado |
| GET | `/api/objetos/{id}/entregas` | Entregas del objeto | Autenticado |
| POST | `/api/objetos/{id}/entregar` | Registrar entrega | TUTOR |
| GET | `/api/entregas` | Todas las entregas | Autenticado |
| POST | `/api/entregas/{id}/anular` | Anular entrega | TUTOR |
| GET | `/api/historial` | Todo el historial | Autenticado |
| GET | `/api/objetos/{id}/historial` | Historial del objeto | Autenticado |
| GET | `/api/estadisticas` | Total, entregados, no entregados, pendientes | Autenticado |
| GET | `/api/catalogos/clases` | Clases de objeto | Autenticado |
| GET | `/api/catalogos/aulas` | Aulas | Autenticado |
| GET | `/api/catalogos/laboratorios` | Laboratorios | Autenticado |
| GET | `/api/catalogos/ambientes` | Ambientes generales | Autenticado |
| GET | `/api/catalogos/escuelas` | Escuelas | Autenticado |

#### Ejemplos con curl

```bash
# Login (obtener cookie)
curl -k -c cookies.txt -X POST https://localhost:8089/login \
  -d "username=tutor@virtual.upt.pe&password=123456" -L

# Listar objetos
curl -k -b cookies.txt https://localhost:8089/api/objetos

# Crear objeto
curl -k -b cookies.txt -X POST https://localhost:8089/api/objetos \
  -H "Content-Type: application/json" \
  -d "{\"codigo\":\"R-001\",\"nombreObjeto\":\"Calculadora\",\"descripcion\":\"FX-991\",\"personaEncontro\":\"Juan\",\"tipoUbicacion\":\"laboratorio\",\"idUbicacion\":1,\"idClaseObjeto\":4}"

# Estadisticas
curl -k -b cookies.txt https://localhost:8089/api/estadisticas
```

---

## 7. Users API (api-usuarios :8091)

| Metodo | Ruta | Descripcion |
|--------|------|-------------|
| GET | `/api/usuarios` | Listar todos |
| GET | `/api/usuarios/{id}` | Por ID |
| GET | `/api/usuarios/username/{username}` | Por username |
| POST | `/api/usuarios` | Crear usuario + login |
| PUT | `/api/usuarios/{id}` | Actualizar |
| DELETE | `/api/usuarios/{id}` | Eliminar |
| PUT | `/api/usuarios/{id}/toggle-login` | Activar/desactivar |
| POST | `/api/usuarios/authenticate` | Autenticar (JSON: username + password) |



---

## 8. Admin Desktop

App de escritorio Swing que consume Users API (`api-usuarios:8091`).

```powershell
cd EPIS_FINAL\admin-desktop-java
mvnw.cmd package -q
java -jar target\admin-desktop-java-1.0.0.jar
```

### Funcionalidades

- Login contra Users API (`POST /api/usuarios/authenticate`)
- Listar usuarios en tabla
- Crear usuario (con validacion de datos)
- Editar usuario
- Eliminar usuario
- Activar/desactivar acceso
- Refrescar lista

---

## 9. Flujo tipico de Objetos Perdidos

1. Alguien encuentra un objeto → entra a `/objetos/nuevo`
2. Llena: nombre, descripcion, ubicacion (aula/lab/ambiente), clase, foto opcional
3. Si reporta TUTOR → se publica automaticamente como "No entregado"
4. Si reporta ALUMNO/DOCENTE → queda "Pendiente de confirmacion"
5. TUTOR revisa pendientes en `/objetos/pendientes` y confirma o rechaza
6. Cuando aparece el dueno → TUTOR registra entrega en `/entregas/nuevo/{id}`
7. Si hay error → TUTOR anula la entrega

---

## 10. Estados de un objeto

| Estado | Descripcion |
|--------|-------------|
| Pendiente confirmacion | Reportado, esperando revision de tutoria |
| No entregado | Confirmado, publicado, esperando dueno |
| Entregado | Entregado a su dueno |
| Rechazado | Reporte invalido |

---

## 11. Solucion de problemas

**Error de conexion MySQL**
```
Access denied for user 'root'@'localhost'
```
→ Crea un usuario con contrasena o define `DB_PASSWORD`.



**Login: "Debe ingresar con su correo institucional"**
→ El username debe terminar en `@virtual.upt.pe` o `@upt.pe`.

**Error 403 en objetos**
→ Tu rol no tiene permiso. Usa `tutor@virtual.upt.pe` para operaciones de tutoria.

**El microservicio no carga datos**
→ Verifica que api-rest (8089) este corriendo. El microservicio la consume via HTTPS.
