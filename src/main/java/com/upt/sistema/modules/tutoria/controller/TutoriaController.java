package com.upt.sistema.modules.tutoria.controller;

import com.upt.sistema.modules.objetos.service.UsuarioService;
import com.upt.sistema.modules.tutoria.service.TutoriaService;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/tutoria")
public class TutoriaController {

    private final TutoriaService service;
    private final UsuarioService usuarioService;

    public TutoriaController(TutoriaService service, UsuarioService usuarioService) {
        this.service = service;
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String index(Model model, Authentication authentication) {
        cargarModelo(model, authentication);
        return "tutoria/index";
    }

    @PostMapping("/seguimiento")
    public String registrarSeguimiento(@RequestParam String codigoEstudiante, @RequestParam String motivo,
                                       @RequestParam String tipoSeguimiento, @RequestParam Integer unidadAcademica,
                                       @RequestParam String estado, @RequestParam(required = false) String observacionPositiva,
                                       @RequestParam(required = false) String advertenciaAcademica, RedirectAttributes redirect) {
        service.registrarSeguimiento(codigoEstudiante, motivo, tipoSeguimiento, unidadAcademica, estado, observacionPositiva, advertenciaAcademica);
        redirect.addFlashAttribute("ok", "Estudiante registrado para seguimiento.");
        return "redirect:/tutoria";
    }

    @PostMapping("/citacion")
    public String registrarCitacion(@RequestParam String codigoEstudiante, @RequestParam String fechaCitacion,
                                    @RequestParam String motivo, @RequestParam String estado, RedirectAttributes redirect) {
        service.registrarCitacion(codigoEstudiante, fechaCitacion, motivo, estado);
        redirect.addFlashAttribute("ok", "Citación registrada.");
        return "redirect:/tutoria";
    }

    @PostMapping("/entrevista")
    public String registrarEntrevista(@RequestParam String codigoEstudiante, @RequestParam String fecha,
                                      @RequestParam String problemasDetectados, @RequestParam String observaciones,
                                      @RequestParam String recomendaciones, @RequestParam(required = false) String derivacionArea,
                                      RedirectAttributes redirect) {
        service.registrarEntrevista(codigoEstudiante, fecha, problemasDetectados, observaciones, recomendaciones, derivacionArea);
        redirect.addFlashAttribute("ok", "Entrevista y ficha registradas.");
        return "redirect:/tutoria";
    }

    @PostMapping("/inasistencia")
    public String registrarInasistencia(@RequestParam String codigoEstudiante, @RequestParam Integer idCurso,
                                        @RequestParam Integer idDocente, @RequestParam String fecha,
                                        @RequestParam(required = false) String motivo, RedirectAttributes redirect) {
        service.registrarInasistencia(codigoEstudiante, idCurso, idDocente, fecha, motivo);
        redirect.addFlashAttribute("ok", "Inasistencia registrada.");
        return "redirect:/tutoria";
    }

    @PostMapping("/justificacion")
    public String registrarJustificacion(@RequestParam String codigoEstudiante, @RequestParam Integer idCurso,
                                          @RequestParam Integer idDocente, @RequestParam String fechaReincorporacion,
                                          @RequestParam String fechaPresentacion, @RequestParam Integer diasFaltados,
                                          @RequestParam String motivo, @RequestParam(required = false) String evidencia,
                                          Authentication authentication, RedirectAttributes redirect) {
        var usuario = usuarioService.usuarioActual(authentication);
        if (usuario != null && "ALUMNO".equalsIgnoreCase(usuario.getTipoUsuario())) {
            Map<String, Object> alumno = service.estudiantePorLogin(authentication.getName());
            if (alumno == null) {
                redirect.addFlashAttribute("error", "No se encontro un estudiante asociado a su cuenta.");
                return "redirect:/tutoria";
            }
            codigoEstudiante = String.valueOf(alumno.get("codigo"));
        }
        service.registrarJustificacion(codigoEstudiante, idCurso, idDocente, fechaReincorporacion, fechaPresentacion, diasFaltados, motivo, evidencia);
        redirect.addFlashAttribute("ok", "Justificación registrada y plazo validado.");
        return "redirect:/tutoria";
    }

    @PostMapping("/justificacion/revisar")
    public String revisarJustificacion(@RequestParam Long idJustificacion,
                                       @RequestParam String estadoRevision,
                                       @RequestParam(required = false) String observacionRevision,
                                       RedirectAttributes redirect) {
        service.revisarJustificacion(idJustificacion, estadoRevision, observacionRevision);
        redirect.addFlashAttribute("ok", "Justificacion revisada correctamente.");
        return "redirect:/tutoria";
    }

    @PostMapping("/charla")
    public String registrarCharla(@RequestParam String titulo, @RequestParam String tema,
                                  @RequestParam String ciclosDirigidos, @RequestParam String fecha,
                                  @RequestParam String responsable, RedirectAttributes redirect) {
        service.registrarCharla(titulo, tema, ciclosDirigidos, fecha, responsable);
        redirect.addFlashAttribute("ok", "Charla de inducción/tutoría registrada.");
        return "redirect:/tutoria";
    }

    @PostMapping("/comunicado")
    public String registrarComunicado(@RequestParam String titulo, @RequestParam String mensaje,
                                       @RequestParam String fecha, @RequestParam String destinatarios,
                                       RedirectAttributes redirect) {
        service.registrarComunicado(titulo, mensaje, fecha, destinatarios);
        redirect.addFlashAttribute("ok", "Comunicado registrado.");
        return "redirect:/tutoria";
    }

    @GetMapping("/calificaciones")
    public String calificaciones(@RequestParam(required = false) Integer idCurso, Model model, Authentication authentication) {
        cargarModelo(model, authentication);
        var usuario = usuarioService.usuarioActual(authentication);
        boolean admin = usuario != null && "ADMIN".equalsIgnoreCase(usuario.getTipoUsuario());
        model.addAttribute("idCursoCalificar", idCurso);
        model.addAttribute("alumnosCalificar", service.alumnosParaCalificar(idCurso, usuario == null ? null : usuario.getDocumento(), admin));
        return "tutoria/index";
    }

    @PostMapping("/calificaciones/guardar")
    public String guardarCalificacion(@RequestParam Integer idCurso,
                                      @RequestParam String codigoEstudiante,
                                      @RequestParam Double unidad1,
                                      @RequestParam Double unidad2,
                                      @RequestParam Double unidad3,
                                      Authentication authentication,
                                      RedirectAttributes redirect) {
        var usuario = usuarioService.usuarioActual(authentication);
        boolean admin = usuario != null && "ADMIN".equalsIgnoreCase(usuario.getTipoUsuario());
        try {
            service.guardarCalificacion(codigoEstudiante, idCurso, unidad1, unidad2, unidad3, usuario == null ? null : usuario.getDocumento(), admin);
            redirect.addFlashAttribute("ok", "Calificacion registrada correctamente.");
        } catch (Exception ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/tutoria/calificaciones?idCurso=" + idCurso;
    }

    private void cargarModelo(Model model, Authentication authentication) {
        var usuario = usuarioService.usuarioActual(authentication);
        boolean alumno = usuario != null && "ALUMNO".equalsIgnoreCase(usuario.getTipoUsuario());
        boolean admin = usuario != null && "ADMIN".equalsIgnoreCase(usuario.getTipoUsuario());
        boolean tutor = usuario != null && "TUTOR".equalsIgnoreCase(usuario.getTipoUsuario());
        boolean docente = usuario != null && "DOCENTE".equalsIgnoreCase(usuario.getTipoUsuario());
        Map<String, Object> alumnoActual = alumno ? service.estudiantePorLogin(authentication.getName()) : null;

        model.addAttribute("resumen", service.resumen());
        model.addAttribute("estudiantes", service.estudiantes());
        model.addAttribute("cursos", service.cursos());
        model.addAttribute("docentes", service.docentes());
        model.addAttribute("seguimientos", service.estudiantesSeguimiento());
        model.addAttribute("riesgos", service.estudiantesRiesgo());
        model.addAttribute("notas", service.notas());
        model.addAttribute("citaciones", service.citaciones());
        model.addAttribute("entrevistas", service.entrevistas());
        model.addAttribute("alertas", service.inasistenciasFrecuentes());
        model.addAttribute("justificaciones", service.justificaciones());
        model.addAttribute("charlas", service.charlas());
        model.addAttribute("comunicados", service.comunicados());
        model.addAttribute("esAlumno", alumno);
        model.addAttribute("esDocente", docente);
        model.addAttribute("puedeGestionarTutoria", admin || tutor);
        model.addAttribute("puedeCalificar", admin || docente);
        model.addAttribute("cursosCalificar", service.cursosParaCalificar(usuario == null ? null : usuario.getDocumento(), admin));
        model.addAttribute("alumnoActual", alumnoActual);
        model.addAttribute("misNotas", alumnoActual == null ? java.util.List.of() : service.notasPorEstudiante(String.valueOf(alumnoActual.get("codigo"))));
        model.addAttribute("misJustificaciones", alumnoActual == null ? java.util.List.of() : service.justificacionesPorEstudiante(String.valueOf(alumnoActual.get("codigo"))));
    }

    @GetMapping("/consulta-notas")
    public String consultarNotas(@RequestParam(required = false) String codigoEstudiante, Model model, Authentication authentication) {
        cargarModelo(model, authentication);
        var usuario = usuarioService.usuarioActual(authentication);
        if (usuario != null && "ALUMNO".equalsIgnoreCase(usuario.getTipoUsuario())) {
            Map<String, Object> alumno = service.estudiantePorLogin(authentication.getName());
            codigoEstudiante = alumno == null ? null : String.valueOf(alumno.get("codigo"));
        }
        model.addAttribute("codigoConsulta", codigoEstudiante);
        model.addAttribute("notasConsulta", service.notasPorEstudiante(codigoEstudiante));
        model.addAttribute("historialNotas", service.historialNotas(codigoEstudiante));
        return "tutoria/index";
    }

    @GetMapping("/api/consulta-notas")
    @ResponseBody
    public ResponseEntity<?> apiConsultarNotas(@RequestParam String codigoEstudiante) {
        return ResponseEntity.ok(Map.of(
            "notas", service.notasPorEstudiante(codigoEstudiante),
            "historial", service.historialNotas(codigoEstudiante)
        ));
    }
}
