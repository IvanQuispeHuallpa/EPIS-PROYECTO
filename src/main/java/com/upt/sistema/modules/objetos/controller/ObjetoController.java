package com.upt.sistema.modules.objetos.controller;

import com.upt.sistema.modules.objetos.model.EntregaObjeto;
import com.upt.sistema.modules.objetos.model.Objeto;
import com.upt.sistema.modules.objetos.model.Usuario;
import com.upt.sistema.modules.objetos.service.CatalogoService;
import com.upt.sistema.modules.objetos.service.ObjetoService;
import com.upt.sistema.modules.objetos.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ObjetoController {

    private final ObjetoService objetoService;
    private final CatalogoService catalogoService;
    private final UsuarioService usuarioService;

    public ObjetoController(ObjetoService objetoService, CatalogoService catalogoService,
                            UsuarioService usuarioService) {
        this.objetoService = objetoService;
        this.catalogoService = catalogoService;
        this.usuarioService = usuarioService;
    }

    private Usuario usuarioActual(Authentication auth) {
        return usuarioService.usuarioActual(auth);
    }

    private void addUserToModel(Model model, Usuario u) {
        model.addAttribute("usuarioActual", u);
        model.addAttribute("isAlumno", u != null && "ALUMNO".equalsIgnoreCase(u.getTipoUsuario()));
        model.addAttribute("isTutor", u != null && "TUTOR".equalsIgnoreCase(u.getTipoUsuario()));
        model.addAttribute("isDocente", u != null && "DOCENTE".equalsIgnoreCase(u.getTipoUsuario()));
        model.addAttribute("isAdmin", u != null && "ADMIN".equalsIgnoreCase(u.getTipoUsuario()));
    }

    @GetMapping({"/objetos", "/objetos/"})
    public String listar(@RequestParam(required = false) String buscar,
                         @RequestParam(required = false) String estado,
                         Model model, Authentication auth) {
        Usuario usuario = usuarioActual(auth);
        addUserToModel(model, usuario);
        List<Objeto> objetos = objetoService.listar(buscar, estado, usuario);
        model.addAttribute("objetos", objetos);
        model.addAttribute("noEntregados", objetos.stream().filter(Objeto::isNoEntregado).count());
        model.addAttribute("entregados", objetos.stream().filter(Objeto::isEntregado).count());
        model.addAttribute("pendientes", objetos.stream().filter(Objeto::isPendienteConfirmacion).count());
        model.addAttribute("totalObjetos", objetos.size());
        model.addAttribute("buscar", buscar);
        model.addAttribute("estado", estado);
        model.addAttribute("fotosPorObjeto", objetos.stream().collect(Collectors.toMap(Objeto::getIdObjeto, o -> objetoService.fotosReporte(o.getIdObjeto()))));
        model.addAttribute("entregasPorObjeto", objetos.stream().collect(java.util.HashMap::new, (m, o) -> m.put(o.getIdObjeto(), objetoService.entregaActiva(o.getIdObjeto())), java.util.HashMap::putAll));
        return "objetos/lista";
    }

    @GetMapping("/objetos/nuevo")
    public String nuevo(Model model, Authentication auth) {
        addUserToModel(model, usuarioActual(auth));
        cargarCatalogos(model);
        model.addAttribute("objeto", objetoService.nuevoObjeto());
        model.addAttribute("modo", "nuevo");
        model.addAttribute("formAction", "/objetos/guardar");
        return "objetos/formulario";
    }

    @PostMapping("/objetos/guardar")
    public String guardar(@ModelAttribute Objeto objeto, @RequestParam String tipoUbicacion,
                          @RequestParam Long idUbicacion, @RequestParam Long idClaseObjeto,
                          @RequestParam(required = false) MultipartFile[] fotos,
                          Authentication auth, RedirectAttributes redirect) {
        try {
            Usuario usuario = usuarioActual(auth);
            Objeto guardado = objetoService.registrar(objeto, tipoUbicacion, idUbicacion, idClaseObjeto, usuario, fotos);
            redirect.addFlashAttribute("ok", guardado.isPendienteConfirmacion()
                    ? "Objeto reportado. Queda pendiente de confirmacion por la tutora."
                    : "Objeto registrado y publicado correctamente.");
            return "redirect:/objetos";
        } catch (Exception ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/objetos/nuevo";
        }
    }

    @GetMapping("/objetos/pendientes")
    public String pendientes(Model model, Authentication auth) {
        addUserToModel(model, usuarioActual(auth));
        List<Objeto> objetos = objetoService.listarPendientesConfirmacion();
        model.addAttribute("objetos", objetos);
        model.addAttribute("fotosPorObjeto", objetos.stream().collect(Collectors.toMap(Objeto::getIdObjeto, o -> objetoService.fotosReporte(o.getIdObjeto()))));
        return "objetos/pendientes";
    }

    @PostMapping("/objetos/confirmar/{id}")
    public String confirmar(@PathVariable Long id, @RequestParam(required = false) String observacion,
                            Authentication auth, RedirectAttributes redirect) {
        try {
            objetoService.confirmar(id, usuarioActual(auth), observacion);
            redirect.addFlashAttribute("ok", "Objeto confirmado y publicado en el catalogo.");
        } catch (Exception ex) { redirect.addFlashAttribute("error", ex.getMessage()); }
        return "redirect:/objetos/pendientes";
    }

    @PostMapping("/objetos/rechazar/{id}")
    public String rechazar(@PathVariable Long id, @RequestParam(required = false) String observacion,
                           Authentication auth, RedirectAttributes redirect) {
        try {
            objetoService.rechazar(id, usuarioActual(auth), observacion);
            redirect.addFlashAttribute("ok", "Reporte rechazado correctamente.");
        } catch (Exception ex) { redirect.addFlashAttribute("error", ex.getMessage()); }
        return "redirect:/objetos/pendientes";
    }

    @GetMapping("/objetos/editar/{id}")
    public String editar(@PathVariable Long id, Model model, Authentication auth) {
        addUserToModel(model, usuarioActual(auth));
        cargarCatalogos(model);
        model.addAttribute("objeto", objetoService.buscar(id));
        model.addAttribute("modo", "editar");
        model.addAttribute("formAction", "/objetos/actualizar/" + id);
        return "objetos/formulario";
    }

    @PostMapping("/objetos/actualizar/{id}")
    public String actualizar(@PathVariable Long id, @ModelAttribute Objeto objeto,
                             @RequestParam String tipoUbicacion, @RequestParam Long idUbicacion,
                             @RequestParam Long idClaseObjeto,
                             Authentication auth, RedirectAttributes redirect) {
        try {
            objetoService.actualizar(id, objeto, tipoUbicacion, idUbicacion, idClaseObjeto, usuarioActual(auth));
            redirect.addFlashAttribute("ok", "Objeto modificado correctamente.");
        } catch (Exception ex) { redirect.addFlashAttribute("error", ex.getMessage()); }
        return "redirect:/objetos";
    }

    @PostMapping("/objetos/{id}/solicitar")
    public String solicitar(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        try {
            Usuario usuario = usuarioActual(auth);
            if (usuario == null) throw new IllegalStateException("No se pudo identificar al usuario.");
            objetoService.solicitar(id, usuario);
            redirect.addFlashAttribute("ok", "Solicitud enviada. La tutora revisara su reclamo.");
        } catch (Exception ex) { redirect.addFlashAttribute("error", ex.getMessage()); }
        return "redirect:/objetos";
    }

    @GetMapping("/objetos/solicitudes")
    public String solicitudes(Model model, Authentication auth) {
        addUserToModel(model, usuarioActual(auth));
        model.addAttribute("solicitudes", objetoService.listarSolicitados());
        return "objetos/solicitudes";
    }

    @PostMapping("/objetos/{id}/aceptar-solicitud")
    public String aceptarSolicitud(@PathVariable Long id, Authentication auth, RedirectAttributes redirect) {
        try {
            objetoService.aceptarSolicitud(id, usuarioActual(auth));
            redirect.addFlashAttribute("ok", "Solicitud aceptada. Entrega registrada al solicitante.");
        } catch (Exception ex) { redirect.addFlashAttribute("error", ex.getMessage()); }
        return "redirect:/objetos/solicitudes";
    }

    @GetMapping("/entregas")
    public String listarEntregas(Model model, Authentication auth) {
        addUserToModel(model, usuarioActual(auth));
        try {
            List<EntregaObjeto> entregas = objetoService.listarEntregas();
            model.addAttribute("entregas", entregas);
            model.addAttribute("fotosPorEntrega", entregas.stream().collect(Collectors.toMap(EntregaObjeto::getIdEntrega, e -> objetoService.fotosEntrega(e.getIdEntrega()))));
            model.addAttribute("objetosPendientes", objetoService.listarNoEntregados());
        } catch (Exception ex) {
            model.addAttribute("entregas", List.of());
            model.addAttribute("objetosPendientes", List.of());
            model.addAttribute("error", "No se pudieron cargar las entregas. Intente nuevamente.");
        }
        return "entregas/lista";
    }

    @GetMapping("/entregas/nuevo/{idObjeto}")
    public String nuevaEntrega(@PathVariable Long idObjeto, Model model, Authentication auth,
                               RedirectAttributes redirect) {
        addUserToModel(model, usuarioActual(auth));
        try {
            model.addAttribute("objeto", objetoService.buscar(idObjeto));
            model.addAttribute("entrega", new EntregaObjeto());
            return "entregas/formulario";
        } catch (Exception ex) {
            redirect.addFlashAttribute("error", "Objeto no encontrado.");
            return "redirect:/entregas";
        }
    }

    @PostMapping("/entregas/guardar")
    public String guardarEntrega(@RequestParam Long idObjeto, @ModelAttribute EntregaObjeto entrega,
                                 @RequestParam(required = false) MultipartFile[] fotos,
                                 Authentication auth, RedirectAttributes redirect) {
        try {
            objetoService.entregar(idObjeto, entrega, usuarioActual(auth), fotos);
            redirect.addFlashAttribute("ok", "Entrega registrada correctamente.");
        } catch (Exception ex) { redirect.addFlashAttribute("error", ex.getMessage()); }
        return "redirect:/entregas";
    }

    @PostMapping("/entregas/anular/{idEntrega}")
    public String anularEntrega(@PathVariable Long idEntrega, @RequestParam String motivo,
                                Authentication auth, RedirectAttributes redirect) {
        try {
            objetoService.anularEntrega(idEntrega, usuarioActual(auth), motivo);
            redirect.addFlashAttribute("ok", "Entrega anulada. El objeto volvio a estado no entregado.");
        } catch (Exception ex) { redirect.addFlashAttribute("error", ex.getMessage()); }
        return "redirect:/entregas";
    }

    @GetMapping("/historial")
    public String listarHistorial(Model model, Authentication auth) {
        addUserToModel(model, usuarioActual(auth));
        model.addAttribute("historial", objetoService.listarHistorial());
        return "historial/lista";
    }

    private void cargarCatalogos(Model model) {
        model.addAttribute("clases", catalogoService.listarClases());
        model.addAttribute("aulas", catalogoService.listarAulas());
        model.addAttribute("laboratorios", catalogoService.listarLaboratorios());
        model.addAttribute("ambientes", catalogoService.listarAmbientes());
    }
}
