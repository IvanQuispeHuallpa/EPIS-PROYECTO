# Informe de Arquitectura Propuesta — EPIS

> Extension del sistema monolitico actual hacia APIs, microservicios,
> chat con IA y aplicacion de escritorio para administracion.

---

## 1. Estado Actual (Monolito)

```
                       ┌─────────────────────────┐
                       │   Thymeleaf Templates   │
                       │   (Vistas HTML)         │
                       └──────────┬──────────────┘
                                  │
                       ┌──────────▼──────────────┐
                       │   Controllers (MVC)     │
                       │   (12 controllers)      │
                       └──────────┬──────────────┘
                                  │
        ┌─────────────────────────┼─────────────────────────┐
        │                         │                         │
  ┌─────▼──────┐  ┌──────────────▼──┐  ┌───────────────────▼──┐
  │  SISTA     │  │  Objetos        │  │  Tutoria / RSU      │
  │  Service   │  │  Service        │  │  Service             │
  │  (JDBC)    │  │  (JPA)          │  │  (JDBC)              │
  └─────┬──────┘  └────────┬─────────┘  └──────────┬──────────┘
        │                  │                        │
        └──────────────────┼────────────────────────┘
                           │
                    ┌──────▼───────┐
                    │  SQL Server  │
                    │  (unico DB)  │
                    └──────────────┘
```

**Problemas:**
- UI y logica acopladas (Thymeleaf en controllers)
- Sin API expuesta para consumidores externos
- Admin de usuarios solo via web
- Sin interfaz conversacional
- Todo en un solo deployable

---

## 2. Arquitectura Propuesta

```
  ┌─────────────────────────────────────────────────────────┐
  │                   CLIENTES                              │
  │  ┌──────────┐  ┌───────────┐  ┌──────────────────┐     │
  │  │ Navegador│  │ Desktop   │  │ Mobile / Terceros │     │
  │  │ (Thym.)  │  │ (JavaFX)  │  │ (API Clients)     │     │
  │  └────┬─────┘  └─────┬─────┘  └────────┬─────────┘     │
  └───────┼──────────────┼──────────────────┼───────────────┘
          │              │                  │
  ┌───────┼──────────────┼──────────────────┼───────────────┐
  │       │              │        HTTPS     │               │
  │  ┌────▼──────────────▼──────────────────▼────┐          │
  │  │         API GATEWAY / LOAD BALANCER       │          │
  │  │   (Spring Cloud Gateway o Nginx)          │          │
  │  └────┬──────────────┬──────────────────┬────┘          │
  │       │              │                  │               │
  │  ┌────▼────┐  ┌─────▼──────┐  ┌────────▼───────┐       │
  │  │ SISTA   │  │ Objetos    │  │ Tutoria / RSU │       │
  │  │ Service │  │ Service    │  │ Service        │       │
  │  └────┬────┘  └─────┬──────┘  └────────┬───────┘       │
  │       │              │                  │               │
  │  ┌────▼──────────────▼──────────────────▼────┐          │
  │  │           SQL Server (unificado)          │          │
  │  └───────────────────────────────────────────┘          │
  │                                                          │
  │  ┌──────────────────────────────────────────────┐        │
  │  │    AI CHAT SERVICE                            │        │
  │  │  ┌──────────┐  ┌──────────┐  ┌───────────┐   │        │
  │  │  │ Chat API │  │ RAG      │  │ Embeddings│   │        │
  │  │  │ (REST)   │  │ Pipeline │  │ Store     │   │        │
  │  │  └──────────┘  └──────────┘  └───────────┘   │        │
  │  └──────────────────────────────────────────────┘        │
  │                                                          │
  │  ┌──────────────────────────────────────────────┐        │
  │  │    ADMIN DESKTOP (JavaFX)                     │        │
  │  │  (usa API REST de Usuarios, no Thymeleaf)    │        │
  │  └──────────────────────────────────────────────┘        │
  └──────────────────────────────────────────────────────────┘
```

---

## 3. APIs REST

### 3.1 Estrategia

Coexistencia: los controllers MVC (Thymeleaf) se mantienen para la web actual.
Se agregan REST controllers nuevos que llaman a los mismos services.

```
src/main/java/com/upt/sistema/
  modules/sista/api/       SistaApi.java
  modules/objetos/api/     ObjetoApi.java, EntregaApi.java
  modules/tutoria/api/     TutoriaApi.java
  modules/rsu/api/         RsuApi.java
  modules/admin/api/       UsuarioApi.java
```

### 3.2 Endpoints propuestos

```
┌──────────────┬──────────────────────────────────────────────┐
│ Recurso      │ Endpoints                                    │
├──────────────┼──────────────────────────────────────────────┤
│ /api/objetos │ GET / POST /{id} /{id}/entregas             │
│ /api/sista   │ GET /estudiantes /{codigo} /intervenciones  │
│ /api/tutoria │ GET /seguimientos /inasistencias /charlas   │
│ /api/rsu     │ GET /proyectos /participantes /reportes     │
│ /api/admin   │ GET /usuarios POST/PUT/DELETE               │
│ /api/chat    │ POST (mensaje → respuesta IA)               │
└──────────────┴──────────────────────────────────────────────┘
```

### 3.3 Estructura de respuesta uniforme

```json
{
  "success": true,
  "data": { ... },
  "error": null,
  "timestamp": "2026-06-23T12:00:00Z"
}
```

### 3.4 Seguridad

- Endpoints `/api/**` requieren token JWT
- Misma logica de roles (ADMIN, TUTOR, DOCENTE, ALUMNO)
- OAuth2 para login, JWT para acceso a APIs (no sesion)

---

## 4. Microservicios

### 4.1 Decision: Modular Monolith + 2 servicios satelite

Para el alcance del proyecto, se propone:

| Servicio | Descripcion | Persistencia |
|----------|-------------|-------------|
| **epis-core** | Monolito modular (SISTA, Objetos, Tutoria, RSU) | SQL Server |
| **epis-chat** | Chat IA (servicio aparte por escalabilidad) | Vector store |
| **epis-admin-api** | Solo endpoints de admin (consumido por desktop) | SQL Server |

No se justifica partir en 5 microservicios independientes (SISTA, Objetos,
Tutoria, RSU comparten DB y tienen baja cardinalidad de llamadas cruzadas).

`ponytail: microservicios reales si el trafico lo justifica. Modulith cubre
el caso base con mucho menos Overhead operativo.`

### 4.2 Comunicacion entre servicios

```
epis-core ──HTTP/REST──▶ epis-chat (consulta RAG)
epis-core ──HTTP/REST──▶ epis-admin-api (desktop)
```

Toda la logica de negocio pesada queda en epis-core.

### 4.3 Modulith (Spring Modulith)

Si se opta por Spring Modulith en epis-core:

```
┌─────────────────────────────────────────┐
│  epis-core                              │
│  ┌────────┐ ┌────────┐ ┌──────────────┐ │
│  │ sista  │ │objetos │ │ tutoria/rsu  │ │
│  │ module │ │ module │ │ module       │ │
│  └───┬────┘ └───┬────┘ └──────┬───────┘ │
│      │          │             │          │
│  ┌───▼──────────▼─────────────▼───────┐  │
│  │       shared kernel                │  │
│  │   (security, base entity, dto)     │  │
│  └────────────────────────────────────┘  │
└─────────────────────────────────────────┘
```

Cada module solo expone una API publica (interfaces). Los demas modulos
no pueden importar clases internas de otro modulo.

---

## 5. Chat con Inteligencia Artificial

### 5.1 Arquitectura

```
Usuario ──▶ ChatController ──▶ ChatService ──▶ LLM Provider
                              │                     │
                              │               (OpenAI / Ollama
                              │                / Claude API)
                              │
                              ├──▶ RAG Pipeline
                              │       │
                              │   ┌───▼──────────┐
                              │   │ Vector Store  │
                              │   │ (PGVector     │
                              │   │  o Chroma)   │
                              │   └───────────────┘
                              │
                              └──▶ Historial de chat
                                  (tabla chat_historial)
```

### 5.2 Flujo RAG

1. Usuario escribe mensaje
2. Sistema busca en el vector store documentos similares (embeddings)
3. Construye prompt con: contexto + historial + pregunta
4. Envia a LLM
5. Devuelve respuesta + fuentes

### 5.3 Embeddings

```
Tabla: documentos_conocimiento
  id BIGINT PK
  modulo VARCHAR(50)       -- sista | objetos | tutoria | rsu | admin
  contenido TEXT           -- texto plano del conocimiento
  embedding VECTOR(1536)   -- vector de embeddings
  metadata JSON
  creado_en DATETIME2
```

### 5.4 Que puede responder el chat

- "Cuantos objetos perdidos hay?"
- "Que estudiantes tienen riesgo academico?"
- "Como registro una entrega?"
- "Cuales son los proyectos RSU activos?"
- "Procedimiento para justificar inasistencia"

### 5.5 Stack recomendado

| Componente | Opcion 1 (liviana) | Opcion 2 (escalable) |
|-----------|-------------------|---------------------|
| LLM | Ollama (local, mistral) | OpenAI GPT-4o / Claude |
| Embeddings | Ollama embeddings | OpenAI text-embedding-3 |
| Vector store | ChromaDB (embedded) | PGVector (en SQL Server no, usar PostgreSQL aparte) |
| Framework | Spring AI | LangChain4j |
| Cache | Caffeine | Redis |

`ponytail: empezar con Ollama + ChromaDB. Si escala, migrar a cloud.`

### 5.6 Endpoints del chat

```
POST /api/chat/mensaje
  { "mensaje": "Cuantos objetos hay?", "conversacionId": "uuid" }
  ← { "respuesta": "...", "fuentes": [...] }

GET /api/chat/historial?conversacionId=uuid
GET /api/chat/conversaciones
DELETE /api/chat/conversacion/{id}
```

---

## 6. Aplicacion de Escritorio (Admin Usuarios)

### 6.1 Tecnologia

| Componente | Opcion |
|-----------|--------|
| UI | JavaFX 21+ con FXML |
| Build | Maven (multi-modulo: `epis-admin-desktop`) |
| HTTP Client | Spring RestTemplate / OkHttp |
| Auth | JWT (login → token → bearer en requests) |
| Empaquetado | jlink / jpackage (exe nativo) |

### 6.2 Pantallas

```
Login ──▶ Dashboard
            │
            ├── Usuarios (CRUD completo)
            │     ├── Lista con busqueda, filtro por rol, paginacion
            │     ├── Crear / Editar (formulario con validacion)
            │     ├── Activar / Desactivar acceso
            │     └── Exportar CSV
            │
            ├── Catalogos
            │     ├── Clases de objeto
            │     ├── Aulas / Laboratorios / Ambientes
            │     └── Escuelas
            │
            └── Configuracion SMTP
```

### 6.3 API de administracion

Backend: `epis-admin-api` o endpoints `/api/admin/**` en epis-core.

```
POST   /api/admin/auth/login        → JWT token
GET    /api/admin/usuarios          → lista paginada
POST   /api/admin/usuarios          → crear
PUT    /api/admin/usuarios/{id}     → actualizar
DELETE /api/admin/usuarios/{id}     → eliminar
PATCH  /api/admin/usuarios/{id}/estado → toggle activo
GET    /api/admin/usuarios/exportar → CSV
GET    /api/admin/catalogos/*       → catalogos CRUD
POST   /api/admin/smtp              → config SMTP
GET    /api/admin/smtp              → leer config SMTP
```

### 6.4 Estructura del app desktop

```
epis-admin-desktop/
  src/main/java/com/upt/admin/
    App.java                       -- entry point
    controller/
      LoginController.java
      DashboardController.java
      UsuarioListaController.java
      UsuarioFormularioController.java
      CatalogoController.java
      SmtpController.java
    model/
      Usuario.java                 -- DTO
      Catalogo.java
    service/
      ApiClient.java               -- HTTP client singleton
      UsuarioService.java
      CatalogoService.java
      AuthService.java
    util/
      JwtTokenManager.java
      SessionManager.java
    resources/
      fxml/                        -- layouts FXML
        login.fxml
        dashboard.fxml
        usuario-lista.fxml
        usuario-formulario.fxml
      css/
        style.css
```

---

## 7. Plan de Implementacion

### Fase 1 — APIs (1-2 semanas)
1. Crear paquete `api/` en cada modulo con controllers REST
2. Agregar `spring-boot-starter-web` ya instalado (hecho)
3. Agregar dependencia JWT (`spring-boot-starter-oauth2-resource-server`)
4. Endpoints basicos GET para cada modulo
5. Testing con Postman / curl

### Fase 2 — Desktop Admin (2-3 semanas)
1. Crear proyecto Maven `epis-admin-desktop`
2. Implementar login con JWT
3. CRUD de usuarios
4. Catalogos y SMTP
5. Empaquetar con jpackage

### Fase 3 — AI Chat (2-3 semanas)
1. Instalar Ollama + modelo local
2. Agregar Spring AI dependency
3. Crear RAG pipeline con embeddings
4. Endpoint chat
5. Integrar en la web (Thymeleaf) como widget

### Fase 4 — Microservicios (opcional, 1-2 semanas)
1. Spring Modulith en epis-core
2. Extraer epis-chat como servicio aparte
3. API Gateway si hay mas de 2 servicios

---

## 8. Resumen de Tecnologias

| Componente | Tecnologia |
|-----------|-----------|
| Backend (existente) | Spring Boot 3.3.5, Java 17 |
| Base de datos | SQL Server (existente) |
| Vector store | ChromaDB (embedded) |
| LLM | Ollama (mistral) / API externa |
| API Auth | JWT + OAuth2 |
| Desktop | JavaFX 21 + FXML |
| Empaquetado desktop | jpackage (exe MSI) |
| API Framework | Spring MVC REST (existente) |
| Modulith | Spring Modulith (opcional) |

---

## 9. Riesgos y Mitigaciones

| Riesgo | Mitigacion |
|--------|-----------|
| SQL Server no soporta vectores nativos | ChromaDB aparte, no requiere cambio en DB existente |
| Desktop JavaFX necesita JRE empaquetado | jlink genera runtime minimo (~40MB) |
| LLM local puede ser lento en hardware modesto | Cache de respuestas frecuentes + timeout |
| Cambiar auth (sesion → JWT) rompe web actual | Mantener ambos: sesion para web, JWT para API |

---
