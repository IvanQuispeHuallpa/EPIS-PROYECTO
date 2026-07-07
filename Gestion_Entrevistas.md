
11. **Pie de página:**
- Fecha de generación del PDF.
- Número de referencia de la entrevista (ID).
- Texto: "Documento generado por el Sistema de Gestión de Entrevistas".

#### PDF Final (Reporte de Entrevista Realizada)

**Propósito:** Servir como reporte oficial de la entrevista realizada, útil para derivaciones, archivo y seguimiento.

**Contenido:**

1.  **Encabezado:**
- Logo de la institución.
- Nombre de la institución.
- Título: "REPORTE DE ENTREVISTA".
- Badge o sello "REALIZADA" en diagonal tenue como marca de agua.
- Fecha y hora de generación del documento.

2.  **Datos del estudiante:**
- Misma estructura que el PDF Borrador, con todos los campos llenos.

3.  **Motivos de la entrevista:**
- Misma estructura que el PDF Borrador, con los motivos y categorizaciones marcados con ☑.

4.  **Temas a tratar (Checklist):**
- Lista de temas con ☑ en los que fueron tratados y ☐ en los que no.
- Los temas no tratados se muestran tachados o en gris claro.

5.  **Apuntes previos de la tutora:**
- Texto completo, con formato distinguible.

6.  **Lo conversado:**
- Texto completo registrado en el campo "Lo conversado".
- Título: "LO CONVERSADO / APUNTES DE LA ENTREVISTA".

7.  **Derivación:**
- Opción seleccionada claramente marcada.
- Si es "Otro", mostrar la especificación.

8.  **Acuerdo:**
- Texto completo del acuerdo registrado.

9.  **Próxima entrevista:**
- Fecha y hora registradas (si se programó).
- Si no se programó, mostrar: "No se programó próxima entrevista."

10. **Firmas:**
- Espacios para firma de la tutora y del alumno (para impresión y firma manuscrita).

11. **Pie de página:**
- Fecha de realización de la entrevista.
- Número de referencia (ID).
- Texto: "Documento generado por el Sistema de Gestión de Entrevistas".

---

### 5. Historial de Entrevistas

Vista independiente accesible desde el menú de navegación o desde el dashboard.

#### Filtros Disponibles

- **Búsqueda por texto:** Campo de búsqueda con placeholder "Buscar alumno por nombre, apellido o código...". Busca en coincidencias parciales en nombres, apellidos y código del alumno.
- **Estado:** Desplegable con opciones: "Todos", "Programada", "Realizada", "Cancelada".
- **Motivo:** Desplegable con opciones: "Todos", "Bajo rendimiento académico", "Problemas de adaptación", "Problemas personales", "Derivación de docente", "Seguimiento de acuerdo anterior", "Solicitud del estudiante", "Inasistencia reiterada", "Otro".
- **Derivación:** Desplegable con opciones: "Todas", "Ninguna", "Psicólogo", "Asistente Social", "Policlínico / Médico", "Otro".
- **Rango de fechas:** Dos selectores de fecha: "Desde" y "Hasta".
- **Curso:** Desplegable con opciones: "Todos" y la lista de cursos disponibles.
- Botones: "Aplicar Filtros" y "Limpiar Filtros".

#### Tabla de Resultados

Columnas:
- **Fecha:** Fecha de la entrevista (formato DD/MM/AAAA).
- **Alumno:** Nombre completo y código en una segunda línea más pequeña.
- **Curso:** Código del curso.
- **Motivo(s):** Badges con los motivos seleccionados (máximo 2 visibles; si hay más, mostrar "+N más").
- **Estado:** Badge de color: rojo para "Programada", verde para "Realizada", gris para "Cancelada".
- **Derivación:** Texto de la derivación o "-" si es "Ninguna".
- **Acciones:** Botón "Ver" (abre el formulario en modo lectura/edición según estado).

Características de la tabla:
- Filas con efecto hover (cambio sutil de color de fondo).
- Filas alternadas con colores ligeramente diferentes para mejorar legibilidad.
- Paginación: mostrar 10-15 resultados por página, con controles de navegación al pie.

#### Funcionalidades Adicionales

- **Exportar a Excel:** Botón que descarga un archivo CSV o Excel con los datos de la tabla filtrada. Toast de confirmación: "Datos exportados correctamente."
- **Generar Reporte Estadístico:** Botón que genera una vista o descarga con gráficos:
- Gráfico de torta: Distribución de motivos de entrevista.
- Gráfico de torta: Distribución de categorizaciones (sumando todas las sub-categorías).
- Gráfico de torta: Distribución de derivaciones.
- Gráfico de barras: Cantidad de entrevistas por mes.
- Gráfico de barras: Top 5 alumnos con más entrevistas.

---

## Requisitos Técnicos y de Diseño (UI/UX)

### Estilo Visual General
- **Tema:** Claro, profesional, limpio, minimalista. Orientado a la lectura y registro de información.
- **Paleta de colores:**
- Fondo general: gris muy claro (#F8F9FA).
- Tarjetas y paneles: blanco (#FFFFFF).
- Color primario (botones, enlaces, acentos): azul profesional (#2563EB o similar).
- Texto principal: gris muy oscuro (#1F2937).
- Texto secundario: gris medio (#6B7280).
- Bordes y divisores: gris claro (#E5E7EB).
- Estados:
- Programada: fondo rojo claro (#FEE2E2), texto rojo oscuro (#991B1B), indicador rojo (#EF4444).
- Realizada: fondo verde claro (#D1FAE5), texto verde oscuro (#065F46), indicador verde (#10B981).
- Cancelada: fondo gris claro (#F3F4F6), texto gris oscuro (#374151), indicador gris (#9CA3AF).
- Badges de motivos: tonos azules/verdes suaves (fondo #DBEAFE, texto #1E40AF).
- **Tipografía:** Sans-serif moderna (Inter, system-ui, Segoe UI, Roboto). Títulos bold (700) o semibold (600). Cuerpo regular (400). Tamaño mínimo 14px para texto de cuerpo.
- **Bordes redondeados:** Tarjetas: 8px. Botones: 6px. Inputs: 8px. Badges: 12px (píldora).
- **Sombras:** Suaves. Tarjetas: `0 1px 3px rgba(0,0,0,0.08), 0 1px 2px rgba(0,0,0,0.06)`. Dropdowns: `0 10px 15px rgba(0,0,0,0.1)`.
- **Iconografía:** Librería de iconos consistente. Tamaño 18-24px. Cada tipo de dato con icono representativo.

### Layout
- **Dashboard:** Dos columnas (65% calendario, 35% panel lateral). Altura completa del viewport menos header.
- **Formulario:** Una columna principal con panel lateral de preparación deslizable. Ancho máximo del formulario: 900-1000px centrado.
- **Historial:** Una columna completa con filtros arriba y tabla abajo.
- **Responsive:**
- Desktop (≥ 1024px): Layout completo.
- Tablet (768px - 1023px): Panel lateral del dashboard se reduce o se mueve abajo. Panel de preparación como overlay.
- Móvil (< 768px): Una columna. Panel lateral como drawer. Calendario en vista de lista. Formulario en una sola columna.

### Estados y Animaciones
- **Estado vacío:** Mensajes contextuales cuando no hay datos: "No hay entrevistas programadas", "No se encontraron resultados", etc.
- **Carga de datos:** Skeleton loaders (rectángulos grises con pulso de opacidad) durante 300-500ms al cargar vistas.
- **Transiciones:** Fade-in de 200ms al cambiar de vista. Acordeones con transición de altura de 300ms ease-in-out.
- **Toast de notificaciones:** Esquina inferior derecha. Icono + mensaje. Desaparece en 3 segundos con fade-out.

### Accesibilidad
- Navegación por teclado en todos los elementos interactivos.
- Atributos ARIA en toggles, acordeones, tabs y modales.
- Contraste de color suficiente (ratio mínimo 4.5:1).
- Estados focus visibles en todos los elementos.
- Los colores de estado siempre acompañados de texto.

---

## Estructura de Datos Necesaria

### Entidad: Entrevista

| Campo | Tipo | Descripción |
|-------|------|-------------|
| id | string o number | Identificador único de la entrevista. |
| alumnoCodigo | string | Código del alumno. |
| alumnoNombres | string | Nombres del alumno. |
| alumnoApellidos | string | Apellidos del alumno. |
| alumnoDNI | string | DNI del alumno. |
| alumnoCarrera | string | Carrera del alumno. |
| alumnoCiclo | string | Ciclo del alumno. |
| cursoId | string o number | Identificador del curso relacionado. |
| cursoNombre | string | Nombre del curso (desnormalizado para el PDF). |
| tutoraId | string o number | Identificador de la tutora asignada. |
| estado | enum: "Programada", "Realizada", "Cancelada" | Estado actual de la entrevista. |
| fecha | date (YYYY-MM-DD) | Fecha de la entrevista. |
| horaInicio | time (HH:MM) | Hora de inicio. |
| horaFin | time (HH:MM) | Hora de fin. |
| motivos | array de string | Lista de motivos seleccionados. |
| categorizaciones | objeto con clave: motivo (string) y valor: array de string | Sub-categorías por cada motivo seleccionado. |
| temasTratar | array de {id: string, texto: string, tratado: boolean, esPersonalizado: boolean} | Checklist de temas a tratar. |
| apuntesPrevios | string (texto largo) | Apuntes de la tutora antes de la entrevista. |
| loConversado | string (texto largo) o null | Registro de lo conversado durante la entrevista. Null si aún no se ha registrado. |
| derivacion | enum o null: "Ninguna", "Psicólogo", "Asistente Social", "Policlínico", "Otro" | Derivación resultante. Null si aún no se define. |
| derivacionOtro | string o null | Especificación si derivacion = "Otro". |
| acuerdo | string (texto largo) o null | Acuerdo para la próxima entrevista. |
| proximaEntrevistaId | string o number o null | ID de la entrevista de seguimiento creada automáticamente. |
| googleCalendarEventId | string o null | ID del evento en Google Calendar. |
| fechaCreacion | datetime (ISO 8601) | Fecha y hora de creación del registro. |
| fechaModificacion | datetime (ISO 8601) | Fecha y hora de última modificación. |

### Entidad: Alumno (datos de referencia para autocompletado)

| Campo | Tipo | Descripción |
|-------|------|-------------|
| id | string o number | Identificador único. |
| codigo | string | Código de estudiante. |
| nombres | string | Nombres. |
| apellidos | string | Apellidos. |
| dni | string | Documento de identidad. |
| carrera | string | Carrera. |
| ciclo | string | Ciclo actual. |
| cursosActuales | array de {id: string/number, nombre: string} | Cursos en los que está matriculado. |

### Entidad: Tutora (contexto de autenticación)

| Campo | Tipo | Descripción |
|-------|------|-------------|
| id | string o number | Identificador único. |
| nombres | string | Nombres. |
| apellidos | string | Apellidos. |
| email | string | Correo institucional. |
| googleCalendarConectado | boolean | Si tiene sincronización activa con Google Calendar. |
| googleRefreshToken | string (encriptado) o null | Token para Google Calendar. Null si no está conectado. |

---

## Flujos de Usuario Principales

### Flujo 1: Crear entrevista y prepararla
1. Tutora hace clic en "+ Nueva Entrevista" desde el dashboard.
2. Se abre el formulario vacío en estado "Programada".
3. Tutora ingresa el código del alumno y hace clic en "Buscar".
4. El sistema autocompleta nombres, apellidos, DNI, carrera y ciclo.
5. Tutora selecciona el curso del desplegable.
6. Tutora define fecha y hora.
7. Tutora marca los motivos: "Bajo rendimiento académico" y "Seguimiento de acuerdo anterior".
8. Aparecen dinámicamente las categorizaciones de ambos motivos. Tutora marca las sub-categorías correspondientes.
9. Tutora abre el panel lateral de preparación.
10. Tutora marca algunos temas de la checklist y agrega un tema personalizado.
11. Tutora escribe apuntes previos.
12. Tutora guarda. La entrevista queda en estado "Programada".

### Flujo 2: Generar PDF Borrador y realizar entrevista en papel
1. En la entrevista programada, tutora hace clic en "Generar PDF ▼" > "PDF Borrador (para imprimir)".
2. Se descarga un PDF con los datos del estudiante, motivos, checklist, apuntes previos y espacios en blanco para lo conversado, derivación y acuerdo.
3. Tutora imprime el PDF y realiza la entrevista en papel, llenando manualmente los campos.
4. Después de la entrevista, tutora vuelve al sistema y transcribe lo conversado, la derivación y el acuerdo.
5. Marca "Marcar entrevista como REALIZADA" y guarda.
6. El estado cambia a "Realizada".

### Flujo 3: Registrar entrevista directamente en el sistema
1. Tutora abre la entrevista programada.
2. Durante o después de la entrevista, llena el campo "Lo conversado".
3. Selecciona derivación: "Psicólogo".
4. Redacta el acuerdo.
5. Define fecha de próxima entrevista: 15/11/2025.
6. Marca "Marcar entrevista como REALIZADA".
7. Hace clic en "Guardar".
8. El sistema: cambia estado a "Realizada", crea nueva entrevista programada para el 15/11/2025 con los datos del alumno y el acuerdo en apuntes previos. Muestra toast: "Entrevista guardada. Se ha creado una entrevista de seguimiento para el 15/11/2025."

### Flujo 4: Consultar acuerdos pendientes y dar seguimiento
1. Tutora abre el dashboard.
2. En la sección "Próximos Acuerdos a Evaluar" ve una entrada para María Gómez.
3. Hace clic en "Ver entrevista →".
4. Se abre la entrevista de seguimiento (estado "Programada") con los apuntes previos que contienen "[ACUERDO PENDIENTE DE EVALUAR]: Entregar prácticas atrasadas".
5. Tutora revisa la checklist y agrega apuntes adicionales.
6. Realiza la entrevista y registra todo.

### Flujo 5: Revisar historial de un alumno
1. Tutora va a "Historial de Entrevistas".
2. Busca por el nombre del alumno.
3. La tabla muestra todas las entrevistas del alumno: fechas, motivos, estados, derivaciones.
4. Tutora hace clic en "Ver" en la entrevista más reciente.
5. Se abre el formulario en modo lectura/edición con todos los datos registrados.
6. Tutora revisa apuntes previos, lo conversado, acuerdo y derivación.

### Flujo 6: Cancelar una entrevista
1. Tutora abre una entrevista programada.
2. Cambia el estado a "Cancelada".
3. Hace clic en "Guardar".
4. El sistema cambia el estado a "Cancelada". Si tenía evento en Google Calendar, lo elimina.
5. Toast: "Entrevista cancelada."

---

## Notas Adicionales y Prioridades

- **La fuente de datos debe ser externa y configurable.** El sistema debe leer los datos de una API, archivo JSON, store de estado o similar. Para desarrollo, generar datos de ejemplo realistas: al menos 3 tutoras, 20 alumnos, 5 cursos, y 30 entrevistas en diferentes estados y con diferentes motivos.
- **El panel lateral de preparación** (checklist + apuntes previos) debe estar siempre accesible al entrar al formulario. Su contenido es independiente del formulario principal y se guarda junto con la entrevista.
- **Las categorizaciones dinámicas** deben reaccionar inmediatamente al marcar/desmarcar motivos, sin recargar la página. La transición de aparición/desaparición debe ser suave (fade + slide, 200-300ms).
- **El PDF Borrador** es esencial para el flujo sin sistema. Debe contener todos los datos precargados y espacios en blanco suficientes para escritura manual.
- **La creación automática de la entrevista de seguimiento** al guardar una entrevista realizada con fecha de próxima entrevista es una funcionalidad clave. Asegurar que el acuerdo se copie correctamente a los apuntes previos.
- **Los estados son solo tres** (Programada, Realizada, Cancelada). No existe el estado "En curso".
- **Google Calendar:** La integración puede ser simulada en desarrollo (botones y estados visuales sin conexión real a la API de Google), pero la estructura de datos debe contemplar el campo `googleCalendarEventId`.
- **La checklist de temas** permite ítems personalizados que se pueden eliminar. Los ítems predefinidos no se pueden eliminar. Ambos tipos se guardan y se reflejan en los PDFs.
- **El historial del alumno** se puede consultar buscando por nombre, apellido o código en el historial de entrevistas, mostrando todas sus entrevistas con apuntes, acuerdos y derivaciones.
- **Implementar scroll interno** en paneles laterales y tablas con altura máxima para evitar que la página crezca excesivamente.
- **Los skeletons de carga** deben coincidir aproximadamente con el layout del contenido para evitar saltos bruscos.
- **La interfaz debe ser responsive** y funcionar en los tamaños de pantalla descritos.

---

## Resumen de Vistas y Componentes

### Vistas Principales
1. **Dashboard:** Calendario + Panel lateral (buscador, acuerdos, próximas entrevistas, Google Calendar).
2. **Formulario de Entrevista:** Secciones 1-4 + Panel lateral de preparación deslizable.
3. **Historial de Entrevistas:** Filtros + Tabla de resultados + Paginación + Exportación + Reporte estadístico.

### Componentes de UI Necesarios
- **Calendario:** Vista mensual/semanal/diaria con indicadores de eventos.
- **Popover de día:** Lista de entrevistas al hacer clic en un día.
- **Panel lateral de dashboard:** Secciones colapsables con listas.
- **Formulario por secciones:** Inputs, textareas, checkboxes, radio buttons, selectores de fecha/hora, desplegables.
- **Categorizaciones dinámicas:** Bloques que aparecen/desaparecen según selección de motivos.
- **Panel lateral de preparación:** Drawer/panel deslizable con checklist y textarea.
- **Checklist editable:** Lista de checkboxes con opción de agregar/eliminar ítems personalizados.
- **Generación de PDF:** Dos tipos de PDF (borrador y final) con estructuras distintas.
- **Tabla de historial:** Con filtros combinables, paginación y acciones.
- **Toasts de notificación:** Para guardado, exportación y confirmaciones.
- **Skeleton loaders:** Para estados de carga.
- **Badges:** Para estados, motivos y etiquetas.
- **Breadcrumb o botón Volver:** Para navegación.

---

**Generar el código completo de este módulo de Gestión de Entrevistas, con todas las vistas, formulario con panel lateral de preparación, categorizaciones dinámicas por motivo, calendario con indicadores, integración simulada con Google Calendar, generación de PDFs borrador y final, historial con filtros y paginación, datos de ejemplo realistas, y todos los flujos de navegación descritos, listo para ejecutar.**