package com.upt.sistema.modules.rsu.controller;

import com.upt.sistema.modules.rsu.service.RsuService;
import com.upt.sistema.modules.objetos.service.UsuarioService;
import com.upt.sistema.modules.objetos.model.Usuario;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/rsu")
public class RsuController {

    private final RsuService service;
    private final UsuarioService usuarioService;

    public RsuController(RsuService service, UsuarioService usuarioService) {
        this.service = service;
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String index(Model model, Authentication authentication) {
        Usuario usuario = usuarioService.usuarioActual(authentication);
        if (usuario == null) {
            return "redirect:/login";
        }
        
        boolean esAlumno = "ALUMNO".equals(usuario.getTipoUsuario());
        model.addAttribute("esAlumno", esAlumno);
        
        if (esAlumno) {
            String codigoAlumno = usuario.getCodigoAlumno();
            List<Map<String, Object>> proyectosAlumno = service.proyectosParaAlumno(codigoAlumno);
            model.addAttribute("proyectos", proyectosAlumno);
            
            Map<Long, List<Map<String, Object>>> mensajesPorProyecto = new HashMap<>();
            Map<Long, List<Map<String, Object>>> reportesPorProyecto = new HashMap<>();
            
            for (Map<String, Object> p : proyectosAlumno) {
                Long idProj = ((Number) p.get("id_proyecto")).longValue();
                mensajesPorProyecto.put(idProj, service.mensajesPorProyecto(idProj));
                reportesPorProyecto.put(idProj, service.reportesPorProyecto(idProj));
            }
            
            model.addAttribute("mensajesMap", mensajesPorProyecto);
            model.addAttribute("reportesMap", reportesPorProyecto);
            model.addAttribute("resumen", service.resumen());
        } else {
            cargarModelo(model);
            model.addAttribute("reportesPendientes", service.reportesPendientes());
            
            List<Map<String, Object>> todosProyectos = service.proyectos();
            Map<Long, List<Map<String, Object>>> mensajesPorProyecto = new HashMap<>();
            Map<Long, List<Map<String, Object>>> reportesPorProyecto = new HashMap<>();
            
            for (Map<String, Object> p : todosProyectos) {
                Long idProj = ((Number) p.get("id_proyecto")).longValue();
                mensajesPorProyecto.put(idProj, service.mensajesPorProyecto(idProj));
                reportesPorProyecto.put(idProj, service.reportesPorProyecto(idProj));
            }
            model.addAttribute("mensajesMap", mensajesPorProyecto);
            model.addAttribute("reportesMap", reportesPorProyecto);
        }
        
        return "rsu/index";
    }

    @PostMapping("/proyecto")
    public String registrarProyecto(@RequestParam String nombre, @RequestParam String tipoProyecto,
                                    @RequestParam String objetivo, @RequestParam String problemaSocial,
                                    @RequestParam String ods, @RequestParam String responsable,
                                    @RequestParam(required = false) String escuelaAliada,
                                    @RequestParam String fechaInicio, @RequestParam String fechaFin,
                                    RedirectAttributes redirect) {
        service.registrarProyecto(nombre, tipoProyecto, objetivo, problemaSocial, ods, responsable, escuelaAliada, fechaInicio, fechaFin);
        redirect.addFlashAttribute("ok", "Proyecto RSU registrado y enviado a aprobación.");
        return "redirect:/rsu";
    }

    @PostMapping("/proyecto/aprobar")
    public String aprobarProyecto(@RequestParam Long idProyecto, RedirectAttributes redirect) {
        service.aprobarProyecto(idProyecto);
        redirect.addFlashAttribute("ok", "Proyecto aprobado.");
        return "redirect:/rsu";
    }

    @PostMapping("/proyecto/clausurar")
    public String clausurarProyecto(@RequestParam Long idProyecto, @RequestParam String fechaClausura,
                                    @RequestParam String resultados, RedirectAttributes redirect) {
        service.clausurarProyecto(idProyecto, fechaClausura, resultados);
        redirect.addFlashAttribute("ok", "Clausura registrada.");
        return "redirect:/rsu";
    }

    @PostMapping("/actividad")
    public String registrarActividad(@RequestParam Long idProyecto, @RequestParam String fecha,
                                     @RequestParam String hora, @RequestParam String tema,
                                     @RequestParam String descripcion, @RequestParam Double duracionHoras,
                                     @RequestParam String laboratorioAmbiente, RedirectAttributes redirect) {
        service.registrarActividad(idProyecto, fecha, hora, tema, descripcion, duracionHoras, laboratorioAmbiente);
        redirect.addFlashAttribute("ok", "Actividad planificada.");
        return "redirect:/rsu";
    }

    @PostMapping("/participante")
    public String registrarParticipante(@RequestParam Long idProyecto, @RequestParam String codigoEstudiante,
                                        @RequestParam String responsabilidad, @RequestParam Double horasCumplidas,
                                        RedirectAttributes redirect) {
        service.registrarParticipante(idProyecto, codigoEstudiante, responsabilidad, horasCumplidas);
        redirect.addFlashAttribute("ok", "Participante registrado.");
        return "redirect:/rsu";
    }

    @PostMapping("/beneficiario")
    public String registrarBeneficiario(@RequestParam Long idProyecto, @RequestParam String nombres,
                                        @RequestParam String tipoBeneficiario, @RequestParam(required = false) String documento,
                                        @RequestParam(required = false) String tallerInscrito, RedirectAttributes redirect) {
        service.registrarBeneficiario(idProyecto, nombres, tipoBeneficiario, documento, tallerInscrito);
        redirect.addFlashAttribute("ok", "Beneficiario o inscripción registrada.");
        return "redirect:/rsu";
    }

    @PostMapping("/asistencia")
    public String registrarAsistencia(@RequestParam Long idActividad, @RequestParam String tipoAsistente,
                                      @RequestParam String identificador, @RequestParam(defaultValue = "true") Boolean asistio,
                                      @RequestParam Double horasReconocidas, RedirectAttributes redirect) {
        service.registrarAsistencia(idActividad, tipoAsistente, identificador, asistio, horasReconocidas);
        redirect.addFlashAttribute("ok", "Asistencia registrada.");
        return "redirect:/rsu";
    }

    @PostMapping("/evidencia")
    public String registrarEvidencia(@RequestParam Long idProyecto, @RequestParam String tipoEvidencia,
                                     @RequestParam String descripcion,
                                     RedirectAttributes redirect) {
        service.registrarEvidencia(idProyecto, tipoEvidencia, descripcion);
        redirect.addFlashAttribute("ok", "Evidencia registrada.");
        return "redirect:/rsu";
    }

    @PostMapping("/concurso")
    public String registrarConcurso(@RequestParam Long idProyecto, @RequestParam String nombre,
                                    @RequestParam String criterios, @RequestParam String fecha,
                                    @RequestParam String ganadores, RedirectAttributes redirect) {
        service.registrarConcurso(idProyecto, nombre, criterios, fecha, ganadores);
        redirect.addFlashAttribute("ok", "Concurso o evaluación registrada.");
        return "redirect:/rsu";
    }

    @PostMapping("/proyecto/editar")
    public String editarProyecto(@RequestParam Long idProyecto, @RequestParam String nombre, @RequestParam String tipoProyecto,
                                 @RequestParam String objetivo, @RequestParam String problemaSocial,
                                 @RequestParam String ods, @RequestParam String responsable,
                                 @RequestParam(required = false) String escuelaAliada,
                                 @RequestParam String fechaInicio, @RequestParam String fechaFin,
                                 RedirectAttributes redirect) {
        service.editarProyecto(idProyecto, nombre, tipoProyecto, objetivo, problemaSocial, ods, responsable, escuelaAliada, fechaInicio, fechaFin);
        redirect.addFlashAttribute("ok", "Proyecto RSU actualizado correctamente.");
        return "redirect:/rsu";
    }

    @PostMapping("/mensaje")
    public String enviarMensaje(@RequestParam Long idProyecto, @RequestParam String mensaje,
                                Authentication authentication, RedirectAttributes redirect) {
        Usuario usuario = usuarioService.usuarioActual(authentication);
        if (usuario != null && org.springframework.util.StringUtils.hasText(mensaje)) {
            if ("ALUMNO".equals(usuario.getTipoUsuario())) {
                String codigoAlumno = usuario.getCodigoAlumno();
                List<Map<String, Object>> proyectosAlumno = service.proyectosParaAlumno(codigoAlumno);
                boolean belongs = proyectosAlumno.stream().anyMatch(p -> ((Number) p.get("id_proyecto")).longValue() == idProyecto);
                if (!belongs) {
                    redirect.addFlashAttribute("error", "No tienes permisos sobre este proyecto.");
                    return "redirect:/rsu";
                }
            }
            String remitente = usuario.getNombreCompleto();
            String rol = usuario.getRolEtiqueta();
            service.enviarMensaje(idProyecto, remitente, rol, mensaje.trim());
            redirect.addFlashAttribute("ok", "Mensaje enviado.");
        }
        return "redirect:/rsu";
    }

    @PostMapping("/reporte")
    public String enviarReporte(@RequestParam Long idProyecto, @RequestParam String tipoEvidencia,
                                @RequestParam String descripcion, Authentication authentication,
                                RedirectAttributes redirect) {
        Usuario usuario = usuarioService.usuarioActual(authentication);
        if (usuario != null && "ALUMNO".equals(usuario.getTipoUsuario())) {
            String codigoAlumno = usuario.getCodigoAlumno();
            List<Map<String, Object>> proyectosAlumno = service.proyectosParaAlumno(codigoAlumno);
            boolean belongs = proyectosAlumno.stream().anyMatch(p -> ((Number) p.get("id_proyecto")).longValue() == idProyecto);
            if (!belongs) {
                redirect.addFlashAttribute("error", "No tienes permisos sobre este proyecto.");
                return "redirect:/rsu";
            }
            service.enviarReporte(idProyecto, codigoAlumno, tipoEvidencia, descripcion);
            redirect.addFlashAttribute("ok", "Reporte de avance enviado para revisión de la tutora.");
        } else {
            redirect.addFlashAttribute("error", "Acción no permitida.");
        }
        return "redirect:/rsu";
    }

    @PostMapping("/reporte/aprobar")
    public String aprobarReporte(@RequestParam Long idReporte, RedirectAttributes redirect) {
        service.aprobarReporte(idReporte);
        redirect.addFlashAttribute("ok", "Reporte aprobado e incorporado al historial del proyecto.");
        return "redirect:/rsu";
    }

    @PostMapping("/reporte/rechazar")
    public String rechazarReporte(@RequestParam Long idReporte, @RequestParam String observacion, RedirectAttributes redirect) {
        service.rechazarReporte(idReporte, observacion);
        redirect.addFlashAttribute("ok", "Reporte rechazado con observaciones.");
        return "redirect:/rsu";
    }

    @GetMapping("/actividad/anular/{id}")
    public String anularActividad(@PathVariable Long id, RedirectAttributes redirect) {
        service.anularActividad(id);
        redirect.addFlashAttribute("ok", "Actividad anulada.");
        return "redirect:/rsu";
    }

    @GetMapping("/participante/anular/{id}")
    public String anularParticipante(@PathVariable Long id, RedirectAttributes redirect) {
        service.anularParticipante(id);
        redirect.addFlashAttribute("ok", "Participante anulado.");
        return "redirect:/rsu";
    }

    @GetMapping("/beneficiario/anular/{id}")
    public String anularBeneficiario(@PathVariable Long id, RedirectAttributes redirect) {
        service.anularBeneficiario(id);
        redirect.addFlashAttribute("ok", "Beneficiario anulado.");
        return "redirect:/rsu";
    }

    @GetMapping("/evidencia/anular/{id}")
    public String anularEvidencia(@PathVariable Long id, RedirectAttributes redirect) {
        service.anularEvidencia(id);
        redirect.addFlashAttribute("ok", "Evidencia anulada.");
        return "redirect:/rsu";
    }

    @GetMapping("/concurso/anular/{id}")
    public String anularConcurso(@PathVariable Long id, RedirectAttributes redirect) {
        service.anularConcurso(id);
        redirect.addFlashAttribute("ok", "Concurso o evaluación anulada.");
        return "redirect:/rsu";
    }

    private void cargarModelo(Model model) {
        model.addAttribute("resumen", service.resumen());
        model.addAttribute("proyectos", service.proyectos());
        model.addAttribute("actividades", service.actividades());
        model.addAttribute("participantes", service.participantes());
        model.addAttribute("beneficiarios", service.beneficiarios());
        model.addAttribute("asistencias", service.asistencias());
        model.addAttribute("evidencias", service.evidencias());
        model.addAttribute("concursos", service.concursos());
        model.addAttribute("estudiantes", service.estudiantes());
    }
}
