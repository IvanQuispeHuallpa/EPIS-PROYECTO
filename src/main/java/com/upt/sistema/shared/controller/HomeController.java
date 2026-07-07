package com.upt.sistema.shared.controller;

import com.upt.sistema.shared.service.DashboardService;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final DashboardService dashboardService;

    public HomeController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/")
    public String inicio() {
        return "redirect:/dashboard";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model, Authentication authentication) {
        boolean alumno = hasRole(authentication, "ROLE_ALUMNO");
        boolean admin = hasRole(authentication, "ROLE_ADMIN");
        boolean docente = hasRole(authentication, "ROLE_DOCENTE");
        boolean tutor = hasRole(authentication, "ROLE_TUTOR");

        List<Map<String, Object>> modulos = (List<Map<String, Object>>) model.getAttribute("modulosSistema");
        if (modulos != null) {
            model.addAttribute("modulos", modulos.stream()
                .filter(m -> admin || tutor || "TUT".equals(m.get("codigo"))
                    || (docente && "/tutoria".equals(m.get("rutaBase")))
                    || (alumno && ("/objetos-embed".equals(m.get("rutaBase")) || "/tutoria".equals(m.get("rutaBase")))))
                .toList());
        }
        model.addAttribute("metricas", dashboardService.obtenerMetricasResumen());
        model.addAttribute("stats", dashboardService.obtenerEstadisticas());
        model.addAttribute("actividadOperativa", dashboardService.obtenerActividadOperativa());
        model.addAttribute("ultimosMovimientos", dashboardService.obtenerUltimosMovimientos());
        return "dashboard";
    }

    @GetMapping("/acceso-denegado")
    public String accesoDenegado() {
        return "error/403";
    }

    private boolean hasRole(Authentication auth, String role) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> role.equals(a.getAuthority()));
    }
}
