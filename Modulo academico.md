# Prompt: Sistema de Consulta Académica "Radio Panel" - Versión Completa (Cursos + Docentes + Alumnos)

## Contexto General

Construir un sistema de **solo consulta** para información académica. No se requiere crear, editar ni eliminar datos. El objetivo es unificar tres módulos (Cursos, Docentes y Alumnos) en una sola interfaz que permita navegar las relaciones entre ellos de forma rápida e intuitiva.

La metáfora de diseño es un **"Panel de Radio"** : el usuario "sintoniza" un curso, un docente o un alumno en el panel izquierdo, y toda la información relevante se carga dinámicamente en el panel derecho, sin recargar la página ni navegar a otras vistas.

El sistema debe implementarse con datos provenientes de una fuente de datos externa (API, archivo JSON, base de datos, etc.). La estructura de datos necesaria se describe al final de este documento. Para desarrollo y demostración, se deben generar datos de ejemplo realistas que cubran todos los casos descritos (incluyendo alumnos con diferentes niveles de rendimiento, repeticiones de matrícula, y desgloses de notas completos e incompletos).

---

## Requisitos Funcionales Generales

### Navegación Global

El sistema debe tener tres modos de visualización, seleccionables mediante botones de radio estilizados como píldoras de toggle, ubicados en la parte superior del panel izquierdo:

- **"Ver por Curso"** : el desplegable de búsqueda muestra y filtra cursos.
- **"Ver por Docente"** : el desplegable de búsqueda muestra y filtra docentes.
- **"Ver por Alumno"** : el desplegable de búsqueda muestra y filtra alumnos.

Al cambiar de modo, el panel derecho debe limpiarse y mostrar un estado vacío inicial con un mensaje contextual: "Selecciona un curso para ver su información", "Selecciona un docente para ver su información" o "Selecciona un alumno para ver su información".

### Búsqueda con Filtrado en Tiempo Real

En el panel izquierdo, debajo de los botones de modo, debe existir un campo de búsqueda desplegable (combobox/searchable select) que:

- Filtre los resultados a medida que el usuario escribe, sin distinción entre mayúsculas y minúsculas.
- Muestre los resultados en un dropdown debajo del campo, con un máximo de 15 resultados visibles antes de mostrar scroll.
- Al hacer clic en un resultado, cargue inmediatamente la información en el panel derecho.
- El placeholder del campo cambie según el modo activo: "Buscar curso...", "Buscar docente..." o "Buscar alumno por nombre, código o apellido...".
- Incluya un icono de lupa a la izquierda del input.
- Resalte visualmente el elemento actualmente seleccionado en el dropdown.
- Permita navegación por teclado (flechas arriba/abajo para moverse entre resultados, Enter para seleccionar, Escape para cerrar el dropdown).

### Navegación Cruzada entre Módulos

El sistema debe permitir saltar de un módulo a otro mediante enlaces o botones contextuales:

- Desde la vista de **Curso** : enlace para ver el perfil completo del docente titular.
- Desde la vista de **Docente** : enlace en cada tarjeta de curso para ver el detalle de ese curso.
- Desde la vista de **Alumno** : enlace en cada curso para ver el perfil del docente y enlace para ver el detalle del curso.
- Al hacer clic en estos enlaces cruzados, el panel izquierdo debe actualizar automáticamente el modo y la selección, y el panel derecho debe cargar la nueva vista con una transición suave.
- Debe existir un historial de navegación simple (botón "Volver" o breadcrumb) que permita regresar al elemento consultado anteriormente. El breadcrumb debe mostrar la ruta de navegación (ej: "Alumnos > Ana Flores > Docente: Ana Martínez").

---

## Módulo 1: Vista "Ver por Curso"

### Panel Izquierdo (Sintonizador)

- Modo activo: "Ver por Curso".
- Campo de búsqueda con placeholder: "Buscar curso por nombre o código...".
- El dropdown de resultados muestra cada curso con: código del curso (badge), nombre del curso y total de alumnos entre paréntesis.

### Panel Derecho (Información del Curso)

Al seleccionar un curso, se debe mostrar la siguiente estructura de bloques:

#### Bloque 1: Cabecera del Curso
- Nombre del curso (título grande y destacado, peso bold/semibold).
- Código del curso (formato badge, ej: "MAT-101").
- Aula donde se imparte.
- Ciclo o semestre actual.
- Total de alumnos inscritos (número destacado, ej: "30 alumnos").

#### Bloque 2: Tarjeta del Docente Titular
- Foto de perfil del docente (avatar circular con iniciales si no hay foto real disponible).
- Nombre completo del docente.
- Departamento al que pertenece.
- Un enlace o botón con el texto: "Ver perfil completo de [Nombre del Docente]".
- Comportamiento: al hacer clic, el sistema cambia al modo "Ver por Docente" y carga la información de ese docente con su lista unificada de alumnos.

#### Bloque 3: Lista de Alumnos Inscritos
- Subtítulo: "Alumnos Inscritos (N)" donde N es el número total de alumnos en ese curso.
- Campo de búsqueda interna con placeholder: "Buscar alumno dentro de este curso...". Debe filtrar la tabla en tiempo real mientras se escribe.
- Tabla con columnas:
  - Código de alumno.
  - Nombres y apellidos completos.
  - Email.
  - Promedio de la unidad actual (mostrar con formato numérico, ej: "8.5").
  - Indicador visual de rendimiento (círculo o badge de color: rojo si < 7, amarillo si 7-10.5, verde si ≥ 11).
- Las filas deben tener un efecto hover (cambio sutil de color de fondo) para facilitar la lectura.
- Altura máxima del contenedor de la tabla: 400px con scroll vertical interno.
- Cabecera de la tabla fija (sticky) al hacer scroll.
- Botón "Exportar lista" en la esquina superior derecha del bloque o al pie de la tabla.
- Comportamiento de exportación: funcionalidad simulada que muestra un toast o notificación temporal con el mensaje "Lista exportada correctamente" durante 3 segundos.

---

## Módulo 2: Vista "Ver por Docente"

### Panel Izquierdo (Sintonizador)

- Modo activo: "Ver por Docente".
- Campo de búsqueda con placeholder: "Buscar docente por nombre o departamento...".
- El dropdown de resultados muestra cada docente con: foto/avatar pequeño, nombre completo y departamento.

### Panel Derecho (Información del Docente)

Al seleccionar un docente, se debe mostrar:

#### Bloque 1: Cabecera del Docente
- Foto de perfil (avatar circular grande, 80-100px, con iniciales si no hay foto).
- Nombre completo (título grande).
- Departamento.
- Total de alumnos sumando todos sus cursos (número destacado, ej: "85 alumnos en total").

#### Bloque 2: Tarjetas de Cursos Asignados
- Subtítulo: "Cursos Asignados (N)" donde N es el número total de cursos que imparte.
- Grid o fila horizontal de tarjetas (cards). Cada tarjeta debe mostrar:
  - Código del curso como badge de color.
  - Nombre del curso.
  - Número de alumnos inscritos en ese curso específico.
- Efecto hover en las tarjetas: elevación sutil (translateY o aumento de sombra).
- Comportamiento: al hacer clic en una tarjeta, el sistema cambia al modo "Ver por Curso" y carga la información de ese curso específico.

#### Bloque 3: Lista Unificada de Todos los Alumnos
- Un botón o toggle con el texto: "Ver todos los alumnos de [Nombre del Docente] (N)" donde N es el total de alumnos sumando todos los cursos que imparte.
- Comportamiento: al hacer clic, se expande una sección con animación de acordeón (transición de altura suave, 300ms ease-in-out).
- La sección expandida contiene:
  - Campo de búsqueda con placeholder: "Buscar alumno...". Filtra la tabla en tiempo real.
  - Filtro desplegable adicional con placeholder: "Filtrar por curso". Las opciones son "Todos los cursos" más cada curso individual del docente. Al seleccionar un curso, la tabla se filtra para mostrar solo los alumnos de ese curso.
  - Tabla con columnas:
    - Curso (código del curso como badge pequeño, ej: "MAT-101").
    - Código de alumno.
    - Nombres y apellidos completos.
    - Email.
    - Promedio de la unidad actual con indicador de color (rojo/amarillo/verde).
  - Altura máxima del contenedor: 400px con scroll vertical interno.
  - Cabecera de la tabla fija (sticky).
  - Botón "Exportar lista completa" con el mismo comportamiento simulado de toast.

---

## Módulo 3: Vista "Ver por Alumno"

### Panel Izquierdo (Sintonizador)

- Modo activo: "Ver por Alumno".
- Campo de búsqueda con placeholder: "Buscar alumno por nombre, código o apellido...".
- Debajo del campo de búsqueda, mostrar filtros rápidos en formato de píldoras o chips seleccionables:
  - "Todos" (por defecto).
  - "En riesgo" (promedio < 7, color rojo).
  - "Regular" (promedio 7-10.5, color amarillo).
  - "Aprobado" (promedio ≥ 11, color verde).
- Etiqueta de ordenamiento: "Ordenado por rendimiento (menor a mayor)" como texto informativo pequeño.
- Lista de resultados en formato tabla compacta dentro del panel izquierdo, con columnas:
  - Código de alumno.
  - Nombres y apellidos (truncados si son muy largos, con tooltip para ver el nombre completo).
  - Promedio de la unidad actual con círculo/badge de color (rojo/amarillo/verde).
  - Curso actual (código del curso como badge).
- Las filas deben tener efecto hover.
- La fila del alumno actualmente seleccionado debe quedar resaltada con el color primario de fondo.
- Altura del listado: ocupar el espacio restante del panel izquierdo con scroll vertical interno.
- Por defecto, el listado muestra todos los alumnos del ciclo/semestre actual, ordenados de menor a mayor rendimiento (los de menor promedio primero, para priorizar atención).
- Si la lista es muy extensa, implementar scroll infinito o paginación con un botón "Cargar más" al final.

### Panel Derecho (Expediente del Alumno)

Al seleccionar un alumno, el panel derecho se convierte en un **Expediente Académico** organizado en secciones jerárquicas. La información debe presentarse de forma clara y escaneable, con espaciado generoso entre secciones.

#### Bloque 1: Cabecera del Alumno
- Foto de perfil o avatar circular grande (80-100px) con iniciales.
- Código de estudiante (formato badge destacado).
- Nombres y apellidos completos (título grande, bold).
- Ciclo actual (ej: "V Ciclo").
- Promedio general de la unidad actual (número grande, ej: "8.0") acompañado de:
  - Una barra de progreso horizontal que refleje visualmente el promedio (proporcional al valor sobre la escala máxima).
  - Un indicador de color (rojo si < 7, amarillo si 7-10.5, verde si ≥ 11).
- Badge de rendimiento general con texto: "Rendimiento: Bajo", "Rendimiento: Regular" o "Rendimiento: Bueno" según el promedio.

#### Bloque 2: Información de Contacto
- Diseño compacto en una sola línea horizontal o dos líneas como máximo.
- Cada dato con su icono representativo:
  - Icono de sobre/email + correo electrónico.
  - Icono de teléfono + número de teléfono.
  - Icono de WhatsApp + número de WhatsApp (puede ser el mismo número con un badge "WhatsApp").
- Si el espacio es limitado en pantallas pequeñas, los iconos pueden mostrarse con tooltip al hacer hover.

#### Bloque 3: Cursos Actuales y Desglose de Notas
- Subtítulo: "Cursos Actuales (N)" donde N es el número de cursos que lleva el alumno en el ciclo actual.
- Por cada curso, mostrar una **tarjeta expandible** con la siguiente estructura:

**Estado colapsado de la tarjeta del curso:**
- Código del curso (badge de color) y nombre del curso.
- Nombre del docente con un enlace "Ver perfil →" que navega al modo "Ver por Docente".
- Indicador de matrícula: badge que indica "1ra vez", "2da vez" o "3ra vez" (máximo 3 matrículas).
  - 1ra vez: color gris/neutral.
  - 2da vez: color amarillo/naranja (alerta).
  - 3ra vez: color rojo (alerta máxima).
- Promedio del curso en la unidad actual (número destacado a la derecha).
- Botón o enlace para expandir: "Ver desglose de notas ▼".

**Estado expandido de la tarjeta del curso:**
- El botón cambia a "Ocultar desglose ▲".
- Se muestra una sección etiquetada: "DESGLOSE POR UNIDADES".
- Por cada unidad del curso, mostrar un sub-acordeón o bloque colapsable con:
  - Título de la unidad (ej: "Unidad I", "Unidad II (Actual)", "Unidad III").
  - Si la unidad tiene notas registradas, mostrar en formato tabla pequeña o lista:
    - Nota Actitudinal: [valor numérico].
    - Trabajos: [valor numérico].
    - Exámenes: [valor numérico].
    - Promedio de la Unidad: [valor calculado, en negrita].
  - Si la unidad aún no tiene notas, mostrar el texto "Pendiente" en color gris claro y cursiva.
  - La unidad actual debe aparecer expandida por defecto; las demás, colapsadas.
- Si el alumno tiene más de un curso, las tarjetas se apilan verticalmente con separación clara.

#### Bloque 4: Historial de Matrículas Anteriores (si aplica)
- Esta sección solo se muestra si el alumno ha llevado previamente algún curso que esté repitiendo (2da o 3ra matrícula).
- Subtítulo: "Historial de Matrículas Anteriores".
- Por cada curso con historial, mostrar:
  - Código y nombre del curso.
  - Una línea de tiempo vertical o lista de matrículas previas, cada una con:
    - Número de matrícula (ej: "Matrícula 1 - 2024-II").
    - Estado final: "Aprobado", "Desaprobado" o "Retirado" con icono correspondiente (check verde, X roja, círculo gris).
    - Promedio final obtenido.
    - Si se desea más detalle, mostrar un mini-acordeón con el desglose por unidades de esa matrícula anterior.

---

## Requisitos Técnicos y de Diseño (UI/UX)

### Estilo Visual General
- **Tema:** Claro, profesional, limpio, minimalista. Orientado a la lectura y consulta rápida.
- **Paleta de colores:**
  - Fondo general de la aplicación: blanco o gris muy claro (#F8F9FA).
  - Panel izquierdo (sintonizador): blanco con borde derecho sutil (#E9ECEF) o sombra ligera.
  - Panel derecho: blanco.
  - Color primario (acentos, botones activos, enlaces, toggle seleccionado): azul profesional (#2563EB o similar).
  - Color secundario (badges de cursos): tonos azules suaves (fondo #DBEAFE, texto #1E40AF).
  - Texto principal: gris muy oscuro (#1F2937).
  - Texto secundario: gris medio (#6B7280).
  - Hover en filas de tabla: azul muy claro (#EFF6FF).
  - Líneas divisorias y bordes: gris claro (#E5E7EB).
  - Indicadores de rendimiento:
    - Rojo (riesgo, < 7): fondo #FEE2E2, texto #991B1B, círculo #EF4444.
    - Amarillo (regular, 7-10.5): fondo #FEF3C7, texto #92400E, círculo #F59E0B.
    - Verde (aprobado, ≥ 11): fondo #D1FAE5, texto #065F46, círculo #10B981.
  - Badge de matrícula:
    - 1ra vez: fondo gris claro (#F3F4F6), texto gris oscuro (#374151).
    - 2da vez: fondo amarillo claro (#FEF3C7), texto amarillo oscuro (#92400E).
    - 3ra vez: fondo rojo claro (#FEE2E2), texto rojo oscuro (#991B1B).
- **Tipografía:** Sans-serif moderna (Inter, system-ui, Segoe UI, Roboto, o la fuente por defecto del sistema). Títulos con peso bold (700) o semibold (600). Texto de cuerpo con peso regular (400). Tamaños de fuente escalables y legibles (mínimo 14px para texto de cuerpo, 16px recomendado).
- **Bordes redondeados:**
  - Tarjetas: 8px.
  - Botones: 6px.
  - Inputs y campos de búsqueda: 8px.
  - Badges y chips: 12px (forma de píldora).
  - Avatares: 50% (círculo perfecto).
- **Sombras:** Suaves y consistentes. Tarjetas: `0 1px 3px rgba(0,0,0,0.08), 0 1px 2px rgba(0,0,0,0.06)`. Tarjetas en hover: `0 4px 6px rgba(0,0,0,0.1), 0 2px 4px rgba(0,0,0,0.06)`. Dropdown del buscador: `0 10px 15px rgba(0,0,0,0.1), 0 4px 6px rgba(0,0,0,0.05)`.
- **Espaciado:** Generoso pero no excesivo. Padding entre secciones del panel derecho: 24px. Padding interno de tarjetas: 20px. Margen entre tarjetas: 16px. Padding interno del panel derecho: 32px.
- **Iconografía:** Usar una librería de iconos consistente. Los iconos deben ser de trazo fino o medio, tamaño 18-24px. Cada tipo de dato debe tener un icono representativo y predecible:
  - Email: icono de sobre o carta.
  - Teléfono: icono de teléfono.
  - WhatsApp: icono de la aplicación WhatsApp o burbuja de chat.
  - Usuario/Docente: icono de persona o usuario.
  - Curso: icono de libro o carpeta.
  - Rendimiento/Notas: icono de gráfico o estrella.
  - Búsqueda: icono de lupa.
  - Exportar/Descargar: icono de descarga o archivo.
  - Volver/Atrás: icono de flecha izquierda.
  - Expandir: icono de flecha hacia abajo (chevron).
  - Colapsar: icono de flecha hacia arriba (chevron).

### Layout
- **Diseño de dos columnas fijas:**
  - Columna izquierda (Sintonizador): ancho fijo de 320px. Altura: 100% del viewport (100vh) menos un header superior si lo hay. Fondo blanco. Scroll vertical interno si el contenido es muy largo. Borde derecho sutil o sombra para separarla del panel derecho.
  - Columna derecha (Resultados): ancho flexible que ocupa el espacio restante. Padding interno de 32px. Scroll vertical interno para el contenido del expediente. Fondo blanco o gris muy claro.
- **Header superior opcional pero recomendado:**
  - Barra superior de altura entre 56px y 64px.
  - Logo o nombre de la aplicación: "Consulta Académica" alineado a la izquierda, con peso de fuente semibold.
  - Breadcrumb de navegación al centro o a la derecha que muestre la ruta actual si el usuario ha navegado entre módulos.
  - Fondo blanco, borde inferior sutil (1px, color #E5E7EB).
- **Comportamiento responsive:**
  - En pantallas grandes (≥ 1024px): layout de dos columnas como se describe arriba.
  - En tablet (768px - 1023px): columna izquierda reducida a 280px. Padding del panel derecho reducido a 24px.
  - En móvil (< 768px): la columna izquierda se colapsa en la parte superior como una barra horizontal. Los toggles de modo se muestran en una fila compacta. Un botón "Buscar" o icono de lupa abre el panel de búsqueda como un overlay o drawer deslizable desde la izquierda. El panel derecho ocupa el 100% del ancho con padding de 16px.

### Estados y Animaciones
- **Estado vacío inicial (sin selección):**
  - Panel derecho muestra un mensaje centrado vertical y horizontalmente con un icono grande (libro, usuario, o similar, 48-64px) y texto: "Selecciona un modo y busca un curso, docente o alumno para comenzar." en color gris medio (#6B7280).
- **Carga de datos simulada (skeleton loading):**
  - Cada vez que se selecciona un elemento, mostrar un skeleton loader durante 300-500ms que simule la forma del contenido que se va a cargar.
  - Los skeletons deben ser rectángulos redondeados de color gris claro (#E5E7EB) con animación de pulso de opacidad (de 0.5 a 1.0 y viceversa, duración 1.5s).
  - Los skeletons deben coincidir aproximadamente con el layout final para evitar saltos bruscos de contenido (Cumulative Layout Shift).
- **Transiciones entre vistas:**
  - Al cambiar de un elemento a otro (o al navegar entre módulos), el panel derecho debe hacer un fade-out suave (duración 200ms, opacity de 1 a 0) seguido de un fade-in (duración 200ms, opacity de 0 a 1) con el nuevo contenido.
  - Las tarjetas en hover deben tener una transición de 150ms para la elevación (transform y box-shadow).
  - Los acordeones deben tener una animación de altura suave de 300ms con ease-in-out.
  - Los dropdowns del buscador deben aparecer con una animación de fade-in y un desplazamiento sutil hacia abajo (slideDown, 200ms).
- **Notificaciones Toast:**
  - Al hacer clic en cualquier botón "Exportar", mostrar un toast en la esquina inferior derecha de la pantalla.
  - El toast debe tener: icono de check verde, texto "Lista exportada correctamente", fondo blanco, sombra, bordes redondeados (8px).
  - Debe aparecer con una animación de slide-up desde abajo (200ms).
  - Debe desaparecer automáticamente después de 3 segundos con un fade-out (300ms).
  - Debe ser lo suficientemente visible pero no bloquear la interacción con el resto de la interfaz.

### Accesibilidad
- Todos los elementos interactivos deben ser accesibles mediante teclado (navegación con Tab, activación con Enter o Space).
- Los toggles de modo deben comportarse como un grupo de radio buttons con atributos ARIA adecuados (role="radiogroup", aria-label para cada opción).
- Las tablas deben tener etiquetas de cabecera `<th>` correctas con atributos `scope` para lectores de pantalla.
- Los colores no deben ser el único medio para transmitir información de rendimiento; acompañar siempre con texto o iconos (ej: mostrar el número junto al círculo de color, incluir texto como "Riesgo", "Regular", "Aprobado").
- Contraste de texto suficiente: mínimo ratio 4.5:1 para texto normal, 3:1 para texto grande (mayor a 18px o 14px bold).
- Estados focus visibles en todos los elementos interactivos (anillo de enfoque de 2-3px con color primario, visible alrededor de botones, inputs, enlaces y filas seleccionables).
- Los acordeones deben tener atributos aria-expanded para indicar su estado.
- El breadcrumb debe tener atributos aria-label="Breadcrumb" y aria-current="page" en el último elemento.

---

## Estructura de Datos Necesaria

A continuación se describe la forma de los datos que el sistema necesita para funcionar. La fuente de datos (API, archivo JSON, base de datos, etc.) debe proporcionar la información con esta estructura conceptual. Los nombres de campos son orientativos y pueden adaptarse según la convención del proyecto (camelCase, snake_case, etc.).

### Entidad: Docente

Representa a un profesor o instructor.

| Campo | Tipo | Descripción |
|-------|------|-------------|
| id | string o number | Identificador único del docente. |
| nombres | string | Nombres del docente. |
| apellidos | string | Apellidos del docente. |
| nombreCompleto | string (calculado o almacenado) | Nombre completo para mostrar (ej: "Ana Martínez"). |
| iniciales | string (calculado) | Iniciales para el avatar (ej: "AM"). |
| departamento | string | Departamento académico al que pertenece. |
| fotoUrl | string o null | URL de la foto de perfil. Si es null, se muestra el avatar con iniciales. |
| cursosIds | array de string o number | Lista de identificadores de los cursos que imparte. |

### Entidad: Curso

Representa una materia o asignatura.

| Campo | Tipo | Descripción |
|-------|------|-------------|
| id | string o number | Identificador único del curso. |
| codigo | string | Código del curso (ej: "MAT-101"). |
| nombre | string | Nombre completo del curso (ej: "Matemáticas 101"). |
| aula | string | Aula o salón donde se imparte. |
| ciclo | string | Ciclo o semestre académico (ej: "V", "2025-I"). |
| docenteTitularId | string o number | Identificador del docente titular del curso. |
| totalAlumnos | number (calculado) | Cantidad total de alumnos inscritos en este curso. |

### Entidad: Alumno

Representa a un estudiante.

| Campo | Tipo | Descripción |
|-------|------|-------------|
| id | string o number | Identificador único del alumno. |
| codigo | string | Código de estudiante (ej: "20230001"). |
| nombres | string | Nombres del alumno. |
| apellidos | string | Apellidos del alumno. |
| nombreCompleto | string (calculado o almacenado) | Nombre completo para mostrar (ej: "Juan Pérez"). |
| iniciales | string (calculado) | Iniciales para el avatar (ej: "JP"). |
| ciclo | string | Ciclo o semestre actual del alumno. |
| email | string | Correo electrónico de contacto. |
| telefono | string | Número de teléfono de contacto. |
| whatsapp | string | Número de WhatsApp (puede ser igual al teléfono). |
| fotoUrl | string o null | URL de la foto de perfil. Si es null, se muestra el avatar con iniciales. |
| cursosActuales | array de objeto InscripcionCurso | Lista de cursos en los que está inscrito actualmente, con información de matrícula y notas. |

### Sub-Entidad: InscripcionCurso

Representa la relación entre un alumno y un curso, incluyendo el historial de matrículas y las notas.

| Campo | Tipo | Descripción |
|-------|------|-------------|
| cursoId | string o number | Identificador del curso. |
| matriculaActual | number (1, 2, o 3) | Número de matrícula actual (1ra, 2da o 3ra vez que lleva el curso). Máximo 3. |
| promedioUnidadActual | number | Promedio de la unidad actual del curso. Puede ser un valor entre 0 y 20 (o la escala que se maneje). |
| notasPorUnidad | array de objeto NotaUnidad | Desglose de notas por cada unidad del curso. |
| historialMatriculas | array de objeto HistorialMatricula | Registro de matrículas anteriores de este curso (vacío si es 1ra vez). |

### Sub-Entidad: NotaUnidad

Representa las notas de una unidad específica dentro de un curso.

| Campo | Tipo | Descripción |
|-------|------|-------------|
| unidad | string | Nombre o número de la unidad (ej: "Unidad I", "Unidad II", "Unidad III"). |
| esActual | boolean | Indica si esta es la unidad que se está cursando actualmente. |
| notaActitudinal | number o null | Nota actitudinal. Si es null, la unidad está pendiente de evaluación. |
| trabajos | number o null | Nota de trabajos. Si es null, la unidad está pendiente. |
| examenes | number o null | Nota de exámenes. Si es null, la unidad está pendiente. |
| promedioUnidad | number o null (calculado) | Promedio calculado de la unidad. Si alguna nota es null, este campo también es null. |

### Sub-Entidad: HistorialMatricula

Representa una matrícula anterior de un curso que el alumno ya llevó previamente.

| Campo | Tipo | Descripción |
|-------|------|-------------|
| numeroMatricula | number | Número de matrícula (1 para la primera vez, 2 para la segunda). |
| periodo | string | Período académico en que se llevó (ej: "2024-II"). |
| estado | string (enum) | Estado final: "Aprobado", "Desaprobado" o "Retirado". |
| promedioFinal | number o null | Promedio final obtenido. Es null si el estado es "Retirado". |
| notasPorUnidad | array de objeto NotaUnidad (opcional) | Desglose de notas de esa matrícula anterior. Puede estar vacío si no se tiene el detalle. |

---

## Flujos de Usuario Principales (Casos de Uso)

### Flujo 1: Consulta de curso y navegación a docente
1. Usuario abre la aplicación. El modo "Ver por Curso" está activo por defecto.
2. Escribe parte del nombre de un curso en el buscador (ej: "Matemáticas").
3. El dropdown muestra los cursos que coinciden con el término de búsqueda.
4. Usuario selecciona un curso del dropdown.
5. Panel derecho muestra skeleton loader por 300-500ms.
6. Panel derecho carga: cabecera del curso, tarjeta del docente titular con botón "Ver perfil completo", y tabla de alumnos inscritos con sus promedios e indicadores de rendimiento.
7. Usuario hace clic en "Ver perfil completo de [Nombre del Docente]".
8. El sistema cambia automáticamente al modo "Ver por Docente", selecciona al docente correspondiente, y carga su perfil con las tarjetas de todos los cursos que imparte y el botón para ver la lista unificada de alumnos.
9. El breadcrumb se actualiza para reflejar la navegación: "Cursos > [Nombre del Curso] > Docente: [Nombre del Docente]".
10. Usuario hace clic en "Volver" en el breadcrumb para regresar a la vista anterior.

### Flujo 2: Consulta de alumno con bajo rendimiento e identificación de problemas
1. Usuario cambia a modo "Ver por Alumno" usando el toggle.
2. El panel izquierdo muestra la lista de todos los alumnos del ciclo actual, ordenados por rendimiento de menor a mayor (los de menor promedio primero).
3. Usuario hace clic en el filtro rápido "En riesgo" (promedio < 7).
4. La lista se filtra mostrando solo los alumnos con promedio inferior a 7, cada uno con su indicador rojo.
5. Usuario selecciona un alumno de la lista.
6. Panel derecho carga el expediente del alumno: cabecera con promedio en rojo, badge "Rendimiento: Bajo", información de contacto.
7. Usuario observa la tarjeta del curso con badge "2da vez" o "3ra vez" en color de alerta.
8. Usuario expande "Ver desglose de notas" para ver las calificaciones por unidad.
9. Se muestran las unidades con su desglose de notas actitudinales, trabajos y exámenes. Las notas bajas son visibles de inmediato.
10. Usuario revisa la sección "Historial de Matrículas Anteriores" para ver el historial de repetición del curso.

### Flujo 3: Navegación desde alumno a docente y a curso
1. Estando en el expediente de un alumno, el usuario observa la tarjeta de un curso.
2. Hace clic en "Ver perfil →" junto al nombre del docente.
3. El sistema cambia a modo "Ver por Docente", selecciona al docente, y carga su perfil con todos sus cursos y alumnos.
4. Usuario revisa la información y hace clic en "Volver" para regresar al expediente del alumno.
5. De vuelta en el expediente, usuario hace clic en el código o nombre del curso (ej: "MAT-101").
6. El sistema cambia a modo "Ver por Curso", selecciona el curso, y carga la información del curso con su lista completa de alumnos.
7. Breadcrumb refleja toda la ruta de navegación.

### Flujo 4: Filtrado combinado en lista unificada de docente
1. En la vista de un docente, usuario expande "Ver todos los alumnos (N)".
2. La tabla muestra todos los alumnos de todos los cursos del docente.
3. Usuario escribe un nombre en el campo "Buscar alumno...". La tabla se filtra en tiempo real.
4. Usuario limpia el campo de búsqueda.
5. Usuario selecciona un curso específico en el filtro desplegable "Filtrar por curso".
6. La tabla ahora muestra solo los alumnos de ese curso.
7. Usuario selecciona "Todos los cursos" para restaurar la vista completa.
8. Usuario hace clic en "Exportar lista completa". Aparece toast de confirmación.

### Flujo 5: Exportación de datos desde cualquier lista
1. En cualquier vista que contenga una tabla de alumnos (vista curso, vista docente expandida), el usuario hace clic en "Exportar lista".
2. Aparece un toast en la esquina inferior derecha con icono de check y mensaje "✅ Lista exportada correctamente".
3. El toast desaparece automáticamente después de 3 segundos con un fade-out.
4. La funcionalidad es simulada; no se requiere generar un archivo real.

### Flujo 6: Caso extremo - Alumno con tres matrículas y notas pendientes
1. Usuario selecciona un alumno que está cursando por tercera vez un curso (badge rojo "3ra vez").
2. En el expediente, la sección "Historial de Matrículas Anteriores" muestra dos registros previos: uno "Retirado" y otro "Desaprobado", con sus respectivos períodos y promedios.
3. En la tarjeta del curso, una de las unidades tiene notas y la otra muestra "Pendiente" en gris claro.
4. La unidad actual está expandida por defecto; las demás están colapsadas.
5. El sistema muestra la información de forma clara sin errores visuales ni datos faltantes.

---

## Notas Adicionales y Prioridades

- **La fuente de datos debe ser externa y configurable.** El sistema debe leer los datos de una API, archivo JSON, store de estado, o similar. No se deben hardcodear los datos de ejemplo directamente en los componentes de UI.
- **Para desarrollo y demostración, se deben generar datos de ejemplo realistas** que cubran todos los casos descritos: al menos 3-5 docentes, 5-8 cursos, 15-25 alumnos, con diferentes niveles de rendimiento, casos de 2da y 3ra matrícula, desgloses de notas completos e incompletos, y al menos un historial de matrículas con estados "Aprobado", "Desaprobado" y "Retirado".
- **Todas las relaciones entre entidades** (curso-docente, alumno-curso, notas-unidades) deben estar correctamente vinculadas mediante identificadores.
- **Los promedios deben calcularse dinámicamente** a partir de las notas disponibles, no almacenarse como valores fijos (excepto en el historial de matrículas, donde son valores históricos).
- **Priorizar la fluidez y claridad visual** sobre funcionalidades extras. Las transiciones deben ser suaves y no bloquear la interacción.
- **La navegación cruzada es la característica principal** que demuestra la unificación de módulos. Debe funcionar impecablemente en ambas direcciones y en cualquier orden.
- **El listado de alumnos debe reflejar fielmente el orden por rendimiento** (menor a mayor) para que los usuarios puedan identificar rápidamente a los estudiantes que necesitan atención.
- **El desglose de notas por unidad** es información crítica. Debe ser fácil de expandir y leer, con las unidades claramente etiquetadas y los tipos de nota diferenciados.
- **El indicador de matrícula** (1ra, 2da, 3ra vez) debe ser visualmente prominente para alertar sobre casos de repetición, con colores que indiquen la severidad.
- **La información de contacto** debe ser compacta pero completa, con iconos reconocibles al instante y datos fácilmente copiables.
- **Implementar scroll interno** en todas las listas y tablas para evitar que la página completa crezca excesivamente.
- **Los skeletons de carga** deben coincidir aproximadamente con el layout del contenido para evitar saltos bruscos (Cumulative Layout Shift).
- **El breadcrumb debe reflejar fielmente la ruta de navegación** y permitir volver a cualquier punto anterior de la navegación.
- **La interfaz debe ser responsive** y funcionar correctamente en los tamaños de pantalla descritos.
- **Los filtros rápidos del módulo de alumnos** (En riesgo, Regular, Aprobado) deben aplicar en conjunto con la búsqueda por texto, no reemplazarla.
- **La exportación es una funcionalidad simulada.** No se requiere generar archivos reales (CSV, Excel, PDF). Basta con mostrar la notificación toast de confirmación.

---

**Generar el código completo de esta aplicación de consulta académica unificada, con todos los componentes, estilos, animaciones, fuente de datos externa, generación de datos de ejemplo realistas para desarrollo, y flujos de navegación descritos, listo para ejecutar.**