package com.upt.sistema.modules.tutoria.controller;

import com.upt.sistema.modules.tutoria.entity.SistaRegistro;
import com.upt.sistema.modules.tutoria.repository.SistaRegistroRepository;
import com.upt.sistema.modules.tutoria.service.SistaMigradoService;
import com.upt.sistema.shared.service.NotificationService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SistaController {

    private final SistaMigradoService service;
    private final NotificationService notificationService;
    private final SistaRegistroRepository registroRepository;

    public SistaController(SistaMigradoService service, NotificationService notificationService,
                           SistaRegistroRepository registroRepository) {
        this.service = service;
        this.notificationService = notificationService;
        this.registroRepository = registroRepository;
    }

    // --- PANEL ---

    @GetMapping("/tutoria/sista")
    public String panel(Model model) {
        model.addAttribute("stats", service.obtenerDashboard());
        model.addAttribute("correoAlertas", service.obtenerConfiguracion("correo_alertas_inasistencia", "tutoria@upt.edu.pe"));
        model.addAttribute("alertasInasistencia", service.listarAlertasInasistencia());
        return "tutoria/sista/index";
    }

    @PostMapping("/tutoria/sista/configuracion/correo-alertas")
    public String guardarCorreoAlertas(@RequestParam String correoAlertas, RedirectAttributes redirect) {
        service.guardarConfiguracion("correo_alertas_inasistencia", correoAlertas);
        redirect.addFlashAttribute("ok", "Correo de alertas actualizado correctamente.");
        return "redirect:/tutoria/sista";
    }

    @GetMapping("/tutoria/sista/enviar-alertas")
    public String enviarAlertas(RedirectAttributes redirect) {
        try {
            var alertas = service.listarAlertasInasistencia();
            if (alertas.isEmpty()) {
                redirect.addFlashAttribute("ok", "No hay alertas de inasistencia que enviar.");
                return "redirect:/tutoria/sista";
            }
            String destinatario = service.obtenerConfiguracion("correo_alertas_inasistencia", "");
            if (destinatario.isBlank()) {
                redirect.addFlashAttribute("error", "Configure un correo destino primero.");
                return "redirect:/tutoria/sista";
            }
            StringBuilder html = new StringBuilder();
            html.append("<h2>Alertas de inasistencia - EPIS</h2>");
            html.append("<p>Estudiantes con 3 o mas inasistencias consecutivas:</p><table border='1' cellpadding='6' style='border-collapse:collapse'><tr><th>Estudiante</th><th>Inasistencias</th><th>Periodo</th></tr>");
            for (var a : alertas) {
                html.append("<tr><td>").append(a.get("nombre_estudiante")).append("</td><td>").append(a.get("inasistencias_consecutivas")).append("</td><td>").append(a.get("fecha_inicio")).append(" a ").append(a.get("fecha_fin")).append("</td></tr>");
            }
            html.append("</table>");
            notificationService.sendHtmlMessage(destinatario, "[EPIS] Alertas de inasistencia", html.toString());
            service.guardarConfiguracion("ultima_alerta_inasistencia_enviada", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            redirect.addFlashAttribute("ok", "Alerta enviada correctamente a " + destinatario);
        } catch (Exception e) {
            redirect.addFlashAttribute("error", "Error al enviar alerta: " + e.getMessage());
        }
        return "redirect:/tutoria/sista";
    }

    // --- ESTUDIANTES ---

    @GetMapping("/tutoria/sista/estudiantes")
    public String estudiantes(@RequestParam(required = false) String buscar, Model model) {
        model.addAttribute("buscar", buscar);
        model.addAttribute("estudiantes", service.listarEstudiantes(buscar));
        return "tutoria/sista/estudiantes";
    }

    @GetMapping("/tutoria/sista/estudiantes/{codigo}")
    public String fichaEstudiante(@PathVariable String codigo, Model model, RedirectAttributes redirect) {
        Map<String, Object> estudiante = service.obtenerEstudiante(codigo);
        if (estudiante == null) {
            redirect.addFlashAttribute("error", "No se encontro el estudiante solicitado.");
            return "redirect:/tutoria/sista/estudiantes";
        }
        model.addAttribute("estudiante", estudiante);
        model.addAttribute("calificaciones", service.listarCalificaciones(codigo));
        model.addAttribute("historialCalificaciones", service.listarHistorialCalificaciones(codigo));
        model.addAttribute("academico", service.calcularFichaAcademica(codigo));
        return "tutoria/sista/estudiante-ficha";
    }

    // --- DOCENTES ---

    @GetMapping("/tutoria/sista/docentes")
    public String docentes(@RequestParam(required = false) Integer idCiclo, @RequestParam(required = false) Integer idCurso,
                           @RequestParam(required = false) Integer idDocente, Model model) {
        model.addAttribute("idCiclo", idCiclo);
        model.addAttribute("idCurso", idCurso);
        model.addAttribute("idDocente", idDocente);
        model.addAttribute("ciclos", service.listarCiclos());
        model.addAttribute("cursos", service.listarCursosPorCiclo(idCiclo));
        model.addAttribute("docentes", service.listarDocentes(idCiclo, idCurso));
        model.addAttribute("estudiantesDocente", service.listarEstudiantesPorDocenteCurso(idDocente, idCurso));
        return "tutoria/sista/docentes";
    }

    // --- APODERADOS ---

    @GetMapping("/tutoria/sista/apoderados")
    public String apoderados(@RequestParam(required = false) String dni, @RequestParam(required = false) String parentesco, Model model) {
        model.addAttribute("dni", dni);
        model.addAttribute("parentesco", parentesco);
        model.addAttribute("parentescos", service.listarParentescos());
        model.addAttribute("apoderados", service.listarApoderados(dni, parentesco));
        return "tutoria/sista/apoderados";
    }

    @GetMapping("/tutoria/sista/apoderados/nuevo")
    public String nuevoApoderado(Model model) {
        model.addAttribute("apoderado", new HashMap<String, Object>());
        model.addAttribute("parentescos", service.listarParentescos());
        model.addAttribute("formAction", "/tutoria/sista/apoderados/guardar");
        model.addAttribute("modo", "nuevo");
        return "tutoria/sista/apoderado-formulario";
    }

    @GetMapping("/tutoria/sista/apoderados/editar/{id}")
    public String editarApoderado(@PathVariable Integer id, Model model, RedirectAttributes redirect) {
        Map<String, Object> apoderado = service.buscarApoderado(id);
        if (apoderado == null) {
            redirect.addFlashAttribute("error", "No se encontro el apoderado solicitado.");
            return "redirect:/tutoria/sista/apoderados";
        }
        model.addAttribute("apoderado", apoderado);
        model.addAttribute("parentescos", service.listarParentescos());
        model.addAttribute("formAction", "/tutoria/sista/apoderados/guardar");
        model.addAttribute("modo", "editar");
        return "tutoria/sista/apoderado-formulario";
    }

    @PostMapping("/tutoria/sista/apoderados/guardar")
    public String guardarApoderado(@RequestParam(required = false) Integer idApoderado, @RequestParam String dni,
                                   @RequestParam String nombres, @RequestParam String apellidos, @RequestParam String telefono,
                                   @RequestParam(required = false) String email, @RequestParam String direccion,
                                   @RequestParam String parentesco, RedirectAttributes redirect) {
        try {
            if ((idApoderado == null || idApoderado <= 0) && service.buscarApoderadoPorDni(dni) != null) {
                redirect.addFlashAttribute("error", "Ya existe un apoderado con el DNI " + dni);
                return "redirect:/tutoria/sista/apoderados/nuevo";
            }
            service.guardarApoderado(idApoderado, dni, nombres, apellidos, telefono, email, direccion, parentesco);
            redirect.addFlashAttribute("ok", "Apoderado guardado correctamente.");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", "Error al guardar apoderado: " + e.getMessage());
            return (idApoderado == null || idApoderado <= 0) ? "redirect:/tutoria/sista/apoderados/nuevo" : "redirect:/tutoria/sista/apoderados/editar/" + idApoderado;
        }
        return "redirect:/tutoria/sista/apoderados";
    }

    // --- INTERVENCIONES ---

    @GetMapping("/tutoria/sista/intervenciones")
    public String intervenciones(@RequestParam(required = false) String estado, @RequestParam(required = false) Integer idTipo, Model model) {
        model.addAttribute("estado", estado);
        model.addAttribute("idTipo", idTipo);
        model.addAttribute("estados", service.listarEstadosIntervencion());
        model.addAttribute("tipos", service.listarTiposIntervencion());
        model.addAttribute("intervenciones", service.listarIntervenciones(estado, idTipo));
        return "tutoria/sista/intervenciones";
    }

    @GetMapping("/tutoria/sista/intervenciones/nuevo")
    public String nuevaIntervencion(Model model) {
        Map<String, Object> intervencion = new HashMap<>();
        intervencion.put("fecha", LocalDate.now().toString());
        intervencion.put("estado", "PENDIENTE");
        model.addAttribute("intervencion", intervencion);
        model.addAttribute("estudiantes", service.listarEstudiantes(null));
        model.addAttribute("tipos", service.listarTiposIntervencion());
        model.addAttribute("estados", service.listarEstadosIntervencion());
        model.addAttribute("formAction", "/tutoria/sista/intervenciones/guardar");
        model.addAttribute("modo", "nuevo");
        return "tutoria/sista/intervencion-formulario";
    }

    @GetMapping("/tutoria/sista/intervenciones/editar/{id}")
    public String editarIntervencion(@PathVariable Integer id, Model model, RedirectAttributes redirect) {
        Map<String, Object> intervencion = service.buscarIntervencion(id);
        if (intervencion == null) {
            redirect.addFlashAttribute("error", "No se encontro la intervencion solicitada.");
            return "redirect:/tutoria/sista/intervenciones";
        }
        model.addAttribute("intervencion", intervencion);
        model.addAttribute("estudiantes", service.listarEstudiantes(null));
        model.addAttribute("tipos", service.listarTiposIntervencion());
        model.addAttribute("estados", service.listarEstadosIntervencion());
        model.addAttribute("formAction", "/tutoria/sista/intervenciones/guardar");
        model.addAttribute("modo", "editar");
        return "tutoria/sista/intervencion-formulario";
    }

    @PostMapping("/tutoria/sista/intervenciones/guardar")
    public String guardarIntervencion(@RequestParam(required = false) Integer idIntervencion,
                                      @RequestParam(required = false) String codigoEstudiante, @RequestParam(required = false) Integer idTipo,
                                      @RequestParam(required = false) String fecha, @RequestParam(required = false) String motivo,
                                      @RequestParam(required = false) String responsable, @RequestParam(required = false) String estado,
                                      @RequestParam(required = false) String derivacion, @RequestParam(required = false) String observaciones,
                                      RedirectAttributes redirect) {
        try {
            if (idTipo == null || idTipo <= 0) throw new IllegalArgumentException("Debe seleccionar un tipo de intervencion.");
            if (fecha == null || fecha.trim().isEmpty()) throw new IllegalArgumentException("Debe ingresar la fecha de la intervencion.");
            if (motivo == null || motivo.trim().isEmpty()) throw new IllegalArgumentException("Debe ingresar el motivo de la intervencion.");
            if (responsable == null || responsable.trim().isEmpty()) throw new IllegalArgumentException("Debe ingresar el responsable de la intervencion.");
            if (estado == null || estado.trim().isEmpty()) throw new IllegalArgumentException("Debe seleccionar el estado de la intervencion.");
            if ((idIntervencion == null || idIntervencion <= 0) && (codigoEstudiante == null || codigoEstudiante.trim().isEmpty()))
                throw new IllegalArgumentException("Debe seleccionar un estudiante.");
            service.guardarIntervencion(idIntervencion, codigoEstudiante, idTipo, fecha, motivo, responsable, estado, derivacion, observaciones);
            redirect.addFlashAttribute("ok", "Intervencion guardada correctamente.");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", "Error al guardar intervencion: " + e.getMessage());
            return (idIntervencion == null || idIntervencion <= 0) ? "redirect:/tutoria/sista/intervenciones/nuevo" : "redirect:/tutoria/sista/intervenciones/editar/" + idIntervencion;
        }
        return "redirect:/tutoria/sista/intervenciones";
    }

    @GetMapping("/tutoria/sista/intervenciones/{id}/seguimiento")
    public String seguimiento(@PathVariable Integer id, @RequestParam(required = false) Integer idRegistro,
                              Model model, RedirectAttributes redirect) {
        Map<String, Object> intervencion = service.buscarIntervencion(id);
        if (intervencion == null) {
            redirect.addFlashAttribute("error", "No se encontro la intervencion solicitada.");
            return "redirect:/tutoria/sista/intervenciones";
        }
        Map<String, Object> seguimiento;
        if (idRegistro == null || idRegistro <= 0) {
            seguimiento = new HashMap<>();
            seguimiento.put("fecha_seguimiento", LocalDate.now().toString());
        } else {
            seguimiento = service.buscarSeguimiento(idRegistro);
            if (seguimiento == null) {
                seguimiento = new HashMap<>();
                seguimiento.put("fecha_seguimiento", LocalDate.now().toString());
            }
        }
        model.addAttribute("intervencion", intervencion);
        model.addAttribute("seguimientos", service.listarSeguimientos(id));
        model.addAttribute("seguimiento", seguimiento);
        return "tutoria/sista/seguimiento";
    }

    @PostMapping("/tutoria/sista/intervenciones/{id}/seguimiento/guardar")
    public String guardarSeguimiento(@PathVariable Integer id, @RequestParam(required = false) Integer idRegistro,
                                     @RequestParam(required = false) String fechaSeguimiento, @RequestParam(required = false) String descripcion,
                                     @RequestParam(required = false) String acuerdos, RedirectAttributes redirect) {
        try {
            if (fechaSeguimiento == null || fechaSeguimiento.trim().isEmpty())
                throw new IllegalArgumentException("Debe ingresar la fecha del seguimiento.");
            if (descripcion == null || descripcion.trim().isEmpty())
                throw new IllegalArgumentException("Debe ingresar la descripcion del seguimiento.");
            service.guardarSeguimiento(idRegistro, id, fechaSeguimiento, descripcion, acuerdos);
            redirect.addFlashAttribute("ok", "Seguimiento guardado correctamente.");
        } catch (Exception e) {
            redirect.addFlashAttribute("error", "Error al guardar seguimiento: " + e.getMessage());
        }
        return "redirect:/tutoria/sista/intervenciones/" + id + "/seguimiento";
    }

    // --- REGISTROS ---

    @GetMapping("/tutoria/sista/registros")
    public String listarRegistros(Model model) {
        model.addAttribute("tituloModulo", "Registros");
        model.addAttribute("registros", registroRepository.findAll());
        return "tutoria/sista/lista";
    }

    @GetMapping("/tutoria/sista/registros/nuevo")
    public String nuevoRegistro(Model model) {
        model.addAttribute("tituloModulo", "Registros");
        model.addAttribute("registro", new SistaRegistro());
        model.addAttribute("modo", "nuevo");
        model.addAttribute("formAction", "/tutoria/sista/registros/guardar");
        return "tutoria/sista/formulario";
    }

    @GetMapping("/tutoria/sista/registros/editar/{id}")
    public String editarRegistro(@PathVariable Long id, Model model) {
        model.addAttribute("tituloModulo", "Registros");
        model.addAttribute("registro", registroRepository.findById(id).orElseThrow(() -> new RuntimeException("Registro no encontrado: " + id)));
        model.addAttribute("modo", "editar");
        model.addAttribute("formAction", "/tutoria/sista/registros/guardar");
        return "tutoria/sista/formulario";
    }

    @PostMapping("/tutoria/sista/registros/guardar")
    public String guardarRegistro(@ModelAttribute SistaRegistro registro) {
        registroRepository.save(registro);
        return "redirect:/tutoria/sista/registros";
    }

    @GetMapping("/tutoria/sista/registros/eliminar/{id}")
    public String eliminarRegistro(@PathVariable Long id) {
        registroRepository.findById(id).ifPresent(e -> { e.setActivo(false); registroRepository.save(e); });
        return "redirect:/tutoria/sista/registros";
    }
}
