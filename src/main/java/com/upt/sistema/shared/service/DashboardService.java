package com.upt.sistema.shared.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

@Service
public class DashboardService {

    private final JdbcTemplate jdbc;

    public DashboardService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, Long> obtenerEstadisticas() {
        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("totalSista", contar("estudiante"));
        stats.put("totalObjetos", contar("objetos"));
        stats.put("totalTutorias", contar("tutoria_solicitudes"));
        stats.put("totalRsu", contar("rsu_proyecto"));
        stats.put("totalIntervenciones", contar("intervencion"));
        return stats;
    }

    public Map<String, Long> obtenerMetricasResumen() {
        Map<String, Long> stats = obtenerEstadisticas();
        Map<String, Long> metricas = new LinkedHashMap<>();
        metricas.put("Estudiantes", stats.get("totalSista"));
        metricas.put("Objetos", stats.get("totalObjetos"));
        metricas.put("Tutorias", stats.get("totalTutorias"));
        metricas.put("RSU", stats.get("totalRsu"));
        metricas.put("Intervenciones", stats.get("totalIntervenciones"));
        return metricas;
    }

    public List<Map<String, Object>> obtenerActividadOperativa() {
        try {
            return jdbc.queryForList("""
                SELECT 'Justificaciones pendientes' AS tipo,
                       COUNT(*) AS total,
                       'Tutoria' AS modulo,
                       '/tutoria' AS ruta
                FROM tutoria_justificacion
                WHERE COALESCE(estado_revision, 'PENDIENTE') = 'PENDIENTE'
                UNION ALL
                SELECT 'Objetos sin entregar', COUNT(*), 'Objetos perdidos', '/objetos'
                FROM objetos
                WHERE estado = 'No entregado'
                UNION ALL
                SELECT 'Proyectos RSU por aprobar', COUNT(*), 'RSU', '/rsu'
                FROM rsu_proyecto
                WHERE estado_aprobacion <> 'APROBADO'
                UNION ALL
                SELECT 'Estudiantes con 3+ faltas', COUNT(*), 'Tutoria', '/tutoria'
                FROM (
                    SELECT codigo_estudiante
                    FROM tutoria_inasistencia
                    GROUP BY codigo_estudiante
                    HAVING COUNT(*) >= 3
                ) alertas
                """);
        } catch (DataAccessException ex) {
            return List.of();
        }
    }

    public List<Map<String, Object>> obtenerUltimosMovimientos() {
        try {
            return jdbc.queryForList("""
                SELECT 'Objeto registrado' AS evento, nombre_objeto AS detalle, fecha_encontrado AS fecha, '/objetos' AS ruta
                FROM objetos
                UNION ALL
                SELECT 'Intervencion', motivo, fecha, '/tutoria/sista/intervenciones'
                FROM intervencion
                UNION ALL
                SELECT 'Proyecto RSU', nombre, fecha_inicio, '/rsu'
                FROM rsu_proyecto
                ORDER BY fecha DESC
                LIMIT 8 OFFSET 0
                """);
        } catch (DataAccessException ex) {
            return List.of();
        }
    }

    private long contar(String tabla) {
        String tablaSegura = switch (tabla) {
            case "estudiante", "objetos", "tutoria_solicitudes", "rsu_proyecto", "intervencion" -> tabla;
            default -> throw new IllegalArgumentException("Tabla no permitida: " + tabla);
        };
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM " + tablaSegura, Long.class);
        return total == null ? 0 : total;
    }
}
