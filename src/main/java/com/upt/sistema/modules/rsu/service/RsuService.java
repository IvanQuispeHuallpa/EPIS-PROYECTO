package com.upt.sistema.modules.rsu.service;

import java.sql.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class RsuService {

    private final JdbcTemplate jdbc;

    public RsuService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Long> resumen() {
        Map<String, Long> data = new LinkedHashMap<>();
        data.put("Proyectos", contar("rsu_proyecto"));
        data.put("Participantes", contar("rsu_participante"));
        data.put("Beneficiarios", contar("rsu_beneficiario"));
        data.put("Evidencias", contar("rsu_evidencia"));
        data.put("Con 30h cumplidas", contarHorasCumplidas());
        return data;
    }

    public List<Map<String, Object>> proyectos() {
        return jdbc.queryForList("""
                SELECT p.id_proyecto, p.nombre, p.tipo_proyecto, p.objetivo, p.problema_social,
                       p.ods, p.responsable, p.estado_aprobacion, p.escuela_aliada,
                       p.fecha_inicio, p.fecha_fin, p.estado, p.fecha_clausura, p.resultados,
                       COALESCE(SUM(pa.horas_cumplidas), 0) AS horas_registradas,
                       COUNT(DISTINCT pa.codigo_estudiante) AS total_estudiantes,
                       COUNT(DISTINCT b.id_beneficiario) AS total_beneficiarios
                FROM rsu_proyecto p
                LEFT JOIN rsu_participante pa ON pa.id_proyecto = p.id_proyecto
                LEFT JOIN rsu_beneficiario b ON b.id_proyecto = p.id_proyecto
                GROUP BY p.id_proyecto, p.nombre, p.tipo_proyecto, p.objetivo, p.problema_social,
                         p.ods, p.responsable, p.estado_aprobacion, p.escuela_aliada,
                         p.fecha_inicio, p.fecha_fin, p.estado, p.fecha_clausura, p.resultados
                ORDER BY p.id_proyecto DESC
                """);
    }

    public List<Map<String, Object>> actividades() {
        return jdbc.queryForList("""
                SELECT a.*, p.nombre AS proyecto, p.estado AS estado_proyecto
                FROM rsu_actividad a
                INNER JOIN rsu_proyecto p ON p.id_proyecto = a.id_proyecto
                ORDER BY a.fecha DESC, a.id_actividad DESC
                """);
    }

    public List<Map<String, Object>> participantes() {
        return jdbc.queryForList("""
                SELECT pa.*, p.nombre AS proyecto, e.nombres, e.apellidos,
                       CASE WHEN p.tipo_proyecto = 'SERVICIO_SOCIAL_UNIVERSITARIO' AND pa.horas_cumplidas >= 30 THEN 'CUMPLE'
                            WHEN p.tipo_proyecto = 'SERVICIO_SOCIAL_UNIVERSITARIO' THEN 'PENDIENTE'
                            ELSE 'NO APLICA' END AS control_horas
                FROM rsu_participante pa
                INNER JOIN rsu_proyecto p ON p.id_proyecto = pa.id_proyecto
                INNER JOIN estudiante e ON e.codigo = pa.codigo_estudiante
                ORDER BY p.nombre, e.apellidos
                """);
    }

    public List<Map<String, Object>> beneficiarios() {
        return jdbc.queryForList("""
                SELECT b.*, p.nombre AS proyecto
                FROM rsu_beneficiario b
                INNER JOIN rsu_proyecto p ON p.id_proyecto = b.id_proyecto
                ORDER BY b.id_beneficiario DESC
                """);
    }

    public List<Map<String, Object>> asistencias() {
        return jdbc.queryForList("""
                SELECT a.*, ac.tema, p.nombre AS proyecto, ac.estado AS estado_actividad
                FROM rsu_asistencia a
                INNER JOIN rsu_actividad ac ON ac.id_actividad = a.id_actividad
                INNER JOIN rsu_proyecto p ON p.id_proyecto = ac.id_proyecto
                ORDER BY a.id_asistencia DESC
                """);
    }

    public List<Map<String, Object>> evidencias() {
        return jdbc.queryForList("""
                SELECT e.*, p.nombre AS proyecto
                FROM rsu_evidencia e
                INNER JOIN rsu_proyecto p ON p.id_proyecto = e.id_proyecto
                ORDER BY e.id_evidencia DESC
                """);
    }

    public List<Map<String, Object>> concursos() {
        return jdbc.queryForList("""
                SELECT c.*, p.nombre AS proyecto
                FROM rsu_concurso c
                INNER JOIN rsu_proyecto p ON p.id_proyecto = c.id_proyecto
                ORDER BY c.fecha DESC, c.id_concurso DESC
                """);
    }

    public List<Map<String, Object>> estudiantes() {
        return jdbc.queryForList("""
                SELECT e.codigo, CONCAT(e.nombres, ' ', e.apellidos) AS nombre 
                FROM estudiante e
                INNER JOIN usuarios u ON u.codigo_alumno = e.codigo
                WHERE u.tipo_usuario = 'ALUMNO'
                ORDER BY e.apellidos, e.nombres
                """);
    }

    @Transactional
    public void registrarProyecto(String nombre, String tipo, String objetivo, String problemaSocial, String ods,
                                  String responsable, String escuelaAliada, String fechaInicio, String fechaFin) {
        jdbc.update("""
                INSERT INTO rsu_proyecto
                (nombre, tipo_proyecto, objetivo, problema_social, ods, responsable, estado_aprobacion, escuela_aliada, fecha_inicio, fecha_fin)
                VALUES (?, ?, ?, ?, ?, ?, 'APROBADO', ?, ?, ?)
                """, nombre, tipo, objetivo, problemaSocial, ods, responsable, limpiarVacio(escuelaAliada), Date.valueOf(fechaInicio), Date.valueOf(fechaFin));
    }

    public void editarProyecto(Long idProyecto, String nombre, String tipo, String objetivo, String problemaSocial,
                               String ods, String responsable, String escuelaAliada, String fechaInicio, String fechaFin) {
        jdbc.update("""
                UPDATE rsu_proyecto
                SET nombre = ?, tipo_proyecto = ?, objetivo = ?, problema_social = ?, ods = ?, responsable = ?, escuela_aliada = ?, fecha_inicio = ?, fecha_fin = ?
                WHERE id_proyecto = ?
                """, nombre, tipo, objetivo, problemaSocial, ods, responsable, limpiarVacio(escuelaAliada), Date.valueOf(fechaInicio), Date.valueOf(fechaFin), idProyecto);
    }

    public List<Map<String, Object>> proyectosParaAlumno(String codigoAlumno) {
        return jdbc.queryForList("""
                SELECT p.id_proyecto, p.nombre, p.tipo_proyecto, p.objetivo, p.problema_social,
                       p.ods, p.responsable, p.estado_aprobacion, p.escuela_aliada,
                       p.fecha_inicio, p.fecha_fin, p.estado, p.fecha_clausura, p.resultados
                FROM rsu_proyecto p
                INNER JOIN rsu_participante pa ON pa.id_proyecto = p.id_proyecto
                WHERE pa.codigo_estudiante = ?
                ORDER BY p.id_proyecto DESC
                """, codigoAlumno);
    }

    public void enviarMensaje(Long idProyecto, String remitente, String rol, String mensaje) {
        jdbc.update("INSERT INTO rsu_mensaje (id_proyecto, remitente, remitente_rol, mensaje) VALUES (?, ?, ?, ?)",
                idProyecto, remitente, rol, mensaje);
    }

    public List<Map<String, Object>> mensajesPorProyecto(Long idProyecto) {
        return jdbc.queryForList("SELECT * FROM rsu_mensaje WHERE id_proyecto = ? ORDER BY fecha_envio ASC", idProyecto);
    }

    public void enviarReporte(Long idProyecto, String codigoEstudiante, String tipo, String descripcion) {
        jdbc.update("INSERT INTO rsu_reporte_avance (id_proyecto, codigo_estudiante, tipo_evidencia, descripcion, estado) VALUES (?, ?, ?, ?, 'PENDIENTE')",
                idProyecto, codigoEstudiante, tipo, descripcion);
    }

    public List<Map<String, Object>> reportesPorProyecto(Long idProyecto) {
        return jdbc.queryForList("""
                SELECT r.*, e.nombres, e.apellidos
                FROM rsu_reporte_avance r
                INNER JOIN estudiante e ON e.codigo = r.codigo_estudiante
                WHERE r.id_proyecto = ?
                ORDER BY r.fecha_envio DESC
                """, idProyecto);
    }

    public List<Map<String, Object>> reportesPendientes() {
        return jdbc.queryForList("""
                SELECT r.*, e.nombres, e.apellidos, p.nombre AS proyecto
                FROM rsu_reporte_avance r
                INNER JOIN estudiante e ON e.codigo = r.codigo_estudiante
                INNER JOIN rsu_proyecto p ON p.id_proyecto = r.id_proyecto
                WHERE r.estado = 'PENDIENTE'
                ORDER BY r.fecha_envio DESC
                """);
    }

    @Transactional
    public void aprobarReporte(Long idReporte) {
        Map<String, Object> reporte = jdbc.queryForMap("SELECT * FROM rsu_reporte_avance WHERE id_reporte = ?", idReporte);
        Long idProyecto = ((Number) reporte.get("id_proyecto")).longValue();
        String tipo = (String) reporte.get("tipo_evidencia");
        String descripcion = (String) reporte.get("descripcion");
        
        jdbc.update("UPDATE rsu_reporte_avance SET estado = 'APROBADO' WHERE id_reporte = ?", idReporte);
        
        registrarEvidencia(idProyecto, tipo, descripcion);
    }

    public void rechazarReporte(Long idReporte, String observacion) {
        jdbc.update("UPDATE rsu_reporte_avance SET estado = 'RECHAZADO', observacion_tutor = ? WHERE id_reporte = ?", observacion, idReporte);
    }

    public void aprobarProyecto(Long idProyecto) {
        jdbc.update("UPDATE rsu_proyecto SET estado_aprobacion = 'APROBADO' WHERE id_proyecto = ?", idProyecto);
    }

    public void clausurarProyecto(Long idProyecto, String fechaClausura, String resultados) {
        jdbc.update("UPDATE rsu_proyecto SET estado = 'CLAUSURADO', fecha_clausura = ?, resultados = ? WHERE id_proyecto = ?", Date.valueOf(fechaClausura), resultados, idProyecto);
    }

    public void registrarActividad(Long idProyecto, String fecha, String hora, String tema, String descripcion, Double duracionHoras, String laboratorio) {
        jdbc.update("""
                INSERT INTO rsu_actividad (id_proyecto, fecha, hora, tema, descripcion, duracion_horas, laboratorio_ambiente)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, idProyecto, Date.valueOf(fecha), hora, tema, descripcion, duracionHoras, laboratorio);
    }

    public void registrarParticipante(Long idProyecto, String codigoEstudiante, String responsabilidad, Double horas) {
        jdbc.update("""
                INSERT INTO rsu_participante (id_proyecto, codigo_estudiante, responsabilidad, horas_cumplidas)
                VALUES (?, ?, ?, ?)
                """, idProyecto, codigoEstudiante, responsabilidad, horas == null ? 0 : horas);
    }

    public void registrarBeneficiario(Long idProyecto, String nombres, String tipo, String documento, String taller) {
        jdbc.update("""
                INSERT INTO rsu_beneficiario (id_proyecto, nombres, tipo_beneficiario, documento, taller_inscrito)
                VALUES (?, ?, ?, ?, ?)
                """, idProyecto, nombres, tipo, limpiarVacio(documento), limpiarVacio(taller));
    }

    public void registrarAsistencia(Long idActividad, String tipoAsistente, String identificador, Boolean asistio, Double horas) {
        jdbc.update("""
                INSERT INTO rsu_asistencia (id_actividad, tipo_asistente, identificador, asistio, horas_reconocidas)
                VALUES (?, ?, ?, ?, ?)
                """, idActividad, tipoAsistente, identificador, asistio, horas == null ? 0 : horas);
    }

    public void registrarEvidencia(Long idProyecto, String tipo, String descripcion) {
        jdbc.update("INSERT INTO rsu_evidencia (id_proyecto, tipo_evidencia, descripcion) VALUES (?, ?, ?)", idProyecto, tipo, descripcion);
    }

    public void registrarConcurso(Long idProyecto, String nombre, String criterios, String fecha, String ganadores) {
        jdbc.update("INSERT INTO rsu_concurso (id_proyecto, nombre, criterios, fecha, ganadores) VALUES (?, ?, ?, ?, ?)", idProyecto, nombre, criterios, Date.valueOf(fecha), ganadores);
    }

    public void anularActividad(Long idActividad) {
        jdbc.update("UPDATE rsu_actividad SET estado = 'ANULADO' WHERE id_actividad = ?", idActividad);
    }

    public void anularParticipante(Long idParticipante) {
        jdbc.update("UPDATE rsu_participante SET estado = 'ANULADO' WHERE id_participante = ?", idParticipante);
    }

    public void anularBeneficiario(Long idBeneficiario) {
        jdbc.update("UPDATE rsu_beneficiario SET estado = 'ANULADO' WHERE id_beneficiario = ?", idBeneficiario);
    }

    public void anularEvidencia(Long idEvidencia) {
        jdbc.update("UPDATE rsu_evidencia SET estado = 'ANULADO' WHERE id_evidencia = ?", idEvidencia);
    }

    public void anularConcurso(Long idConcurso) {
        jdbc.update("UPDATE rsu_concurso SET estado = 'ANULADO' WHERE id_concurso = ?", idConcurso);
    }

    private long contar(String tabla) {
        String tablaSegura = switch (tabla) {
            case "rsu_proyecto" -> "rsu_proyecto";
            case "rsu_participante" -> "rsu_participante";
            case "rsu_beneficiario" -> "rsu_beneficiario";
            case "rsu_evidencia" -> "rsu_evidencia";
            default -> throw new IllegalArgumentException("Tabla no permitida: " + tabla);
        };
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM " + tablaSegura + " WHERE estado != 'ANULADO'", Long.class);
        return total == null ? 0 : total;
    }

    private long contarHorasCumplidas() {
        Long total = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM rsu_participante pa
                INNER JOIN rsu_proyecto p ON p.id_proyecto = pa.id_proyecto
                WHERE p.tipo_proyecto = 'SERVICIO_SOCIAL_UNIVERSITARIO'
                  AND pa.horas_cumplidas >= 30
                  AND pa.estado != 'ANULADO'
                """, Long.class);
        return total == null ? 0 : total;
    }

    private String limpiarVacio(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
