package com.upt.sistema.shared.config;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalControllerAdvice {

    @ModelAttribute("modulosSistema")
    public List<Map<String, Object>> modulosSistema() {
        return List.of(
            Map.of("codigo", "TUT", "nombre", "Tutoria", "descripcion", "Gestion de solicitudes, seguimiento academico y acompanamiento tutorial.", "rutaBase", "/tutoria", "activo", true),
            Map.of("codigo", "RSU", "nombre", "RSU", "descripcion", "Proyectos sociales, voluntariado, beneficiarios, evidencias y horas de servicio.", "rutaBase", "/rsu", "activo", true),
            Map.of("codigo", "OBJ", "nombre", "Objetos Perdidos", "descripcion", "Gestion de objetos perdidos y encontrados en la facultad.", "rutaBase", "/objetos", "activo", true)
        );
    }
}
