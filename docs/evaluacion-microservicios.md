# Evaluacion de Migracion a Microservicios — EPIS

**Version:** 1.0 | **Fecha:** 2026-06-23 | **Proyecto:** EPIS (SISTA, Objetos Perdidos, RSU, Tutoria)

---

## Conclusion ejecutiva

**No migrar.** EPIS no debe dividirse en microservicios hoy. La arquitectura modular-monolito actual (5 modulos, BD unica, 47 archivos Java) es la correcta para el tamano del equipo, el dominio de negocio y la etapa del proyecto. Microservicios anadirian complejidad operativa sin beneficio medible.

---

## Analisis de factores de decision

### Factor 1: Tamano del equipo

| Factor | Actual | Recomendado para microservicios |
|--------|--------|--------------------------------|
| Desarrolladores | ~1-3 | ~6+ por servicio |
| Equipos | 1 | 1 por bounded context |

**Veredicto:** Un equipo pequeno no puede mantener N servicios + infraestructura asociada (CI/CD, monitoreo, service mesh, etc.). Cada servicio necesita su propio pipeline, base de datos, y runbook de operaciones. Con 3 personas, el overhead operativo consume ~40% del tiempo disponible.

### Factor 2: Acoplamiento del dominio

**Analisis de bounded contexts reales:**

```
Contexto        | Dependencias compartidas          | BD separada?  | Acoplamiento
----------------|-----------------------------------|---------------|-------------
SISTA           | estudiantes, docentes, usuarios   | No            | Alto
Tutoria         | estudiantes, docentes, usuarios   | No            | Alto
RSU             | estudiantes, usuarios             | No            | Alto
Objetos         | usuarios, aulas, laboratorios     | No            | Alto
Admin           | usuarios, sistema_configuracion   | No            | Alto
```

Los 5 modulos comparten el mismo schema de estudiantes, docentes y usuarios. Separar las BD implicaria:
- Replicar datos maestros entre servicios (estudiantes, docentes, cursos)
- Implementar patrones de consistencia eventual (Sagas, eventos)
- Duplicar logica de autorizacion y autenticacion

**Veredicto:** Los bounded contexts no son independientes. La separacion forzaria compartir datos maestros, anadiendo complejidad de consistencia distribuida sin beneficio real.

### Factor 3: Necesidades de escalado

| Modulo     | Frecuencia de cambios | Carga esperada | Escalado independiente necesario? |
|------------|----------------------|----------------|-----------------------------------|
| SISTA      | Baja (CRUD academico)| Baja           | No                                |
| Tutoria    | Baja                 | Baja           | No                                |
| RSU        | Baja                 | Baja           | No                                |
| Objetos    | Baja                 | Baja           | No                                |
| Admin      | Minima               | Minima         | No                                |

Ningun modulo tiene picos de carga que justifiquen escalado independiente. El cuello de botella seria la BD, no la aplicacion.

### Factor 4: Frecuencia de despliegue

El monolitico se despliega como 1 JAR en Azure Web App. Los cambios tipicos son:
- Ajustes en queries de reportes (SISTA, Tutoria)
- Agregar campos a formularios
- Correcciones de seguridad

Todo esto se resuelve con un solo despliegue. Microservicios requeririan coordinar N despliegues + versionado de APIs.

### Factor 5: Costo operativo actual vs futuro

| Aspecto              | Monolito               | Microservicios                    |
|----------------------|------------------------|-----------------------------------|
| Infraestructura      | 1 Azure Web App + 1 BD | N App Services + N BD + Gateway   |
| Monitoreo            | logs de 1 app          | Tracing distribuido, N dashboards |
| CI/CD                | 1 pipeline             | N pipelines                       |
| Seguridad            | 1 config de Spring Sec | Auth distribuido (JWT, tokens)    |
| Backup/DR            | 1 BD                   | N BD + consistencia eventual      |
| **Costo mensual**    | ~$50-100 USD           | ~$300-500+ USD                    |

---

## Alternativa recomendada: Modular Monolith reforzado

Lo que EPIS ya tiene, pero con disciplina estricta:

### Reglas actuales (ya implementadas)

```
src/main/java/com/upt/sistema/
  modules/
    sista/       → solo usa tablas sista_*, estudiante, docente
    tutoria/     → solo usa tablas tutoria_*, estudiante, docente
    rsu/         → solo usa tablas rsu_*, estudiante
    objetos/     → solo usa tablas objetos_*, usuarios, aulas
  shared/        → DashboardService (solo SELECT a tablas)
```

### Reglas a mantener

1. Un modulo **NUNCA** modifica tablas de otro modulo directamente — usa el servicio del otro modulo via inyeccion de dependencia si es necesario
2. `shared/` solo contiene servicios de solo-lectura o infraestructura compartida (auth, seguridad)
3. Si un modulo necesita datos de otro, el consumo via servicio Java (misma JVM), no via API REST
4. Las transacciones entre modulos se manejan con `@Transactional` de Spring — no hay consistencia eventual que gestionar

### Cuando reconsiderar microservicios

- Cuando el equipo crezca a **6+ desarrolladores** (3+ por modulo)
- Cuando un modulo requiera **escalar independientemente** por carga
- Cuando dos modulos necesiten **tecnologias diferentes** (ej: RSU en Python por ML)
- Cuando el **tiempo de despliegue** del monolitico supere 30 minutos

---

## Si se decidiera migrar: orden de extraccion

1. **Objetos Perdidos** — modulo mas independiente (solo depende de `usuarios` como FK), mas facil de aislar
2. **RSU** — segundo mas independiente (depende de `estudiante`)
3. **Tutoria** — depende de `estudiante`, `docente`, `curso`
4. **SISTA** — el mas acoplado (depende de todo el schema academico)

Cada extraccion usaria Strangler Fig: nuevo servicio + proxy que redirige gradualmente el trafico.

---

## Costo estimado de migracion

| Fase | Duracion estimada | Riesgo |
|------|-------------------|--------|
| Setup infraestructura (K8s/Gateway/Service Mesh) | 2-4 semanas | Alto |
| Extraer Objetos Perdidos | 2-3 semanas | Medio |
| Extraer RSU | 2-3 semanas | Medio |
| Extraer Tutoria | 3-4 semanas | Alto |
| Extraer SISTA | 4-6 semanas | Muy alto |
| Data sync / consistencia | 2-4 semanas | Alto |
| **Total** | **15-24 semanas** | |

---

## Referencias

- [Strangler Fig Pattern](../database/mysql/schema_mysql.sql) — schema actual (monolito modular)
- [Diagrama de modulos](../src/main/java/com/upt/sistema/) — estructura de paquetes
