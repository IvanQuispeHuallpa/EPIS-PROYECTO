package com.upt.usuarios.controller;

import com.upt.usuarios.model.Usuario;
import com.upt.usuarios.service.UsuarioService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioRestController {

    private final UsuarioService usuarioService;

    public UsuarioRestController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public ResponseEntity<?> listAll() {
        try {
            return ResponseEntity.ok(usuarioService.listAll());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error al listar usuarios: " + e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> findById(@PathVariable Long id) {
        try {
            return usuarioService.findById(id)
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/username/{username}")
    public ResponseEntity<?> findByUsername(@PathVariable String username) {
        try {
            return usuarioService.findByUsername(username)
                    .map(l -> ResponseEntity.ok(l.getUsuario()))
                    .orElse(ResponseEntity.notFound().build());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody Map<String, Object> body) {
        try {
            Usuario usuario = new Usuario();
            usuario.setNombre((String) body.get("nombre"));
            usuario.setApellidos((String) body.get("apellidos"));
            usuario.setTipoUsuario((String) body.get("tipoUsuario"));
            usuario.setCodigoAlumno((String) body.get("codigoAlumno"));
            usuario.setDocumento((String) body.get("documento"));
            usuario.setTelefono((String) body.get("telefono"));
            usuario.setEmail((String) body.get("email"));

            String username = (String) body.get("username");
            String password = (String) body.get("password");

            Usuario saved = usuarioService.saveUsuarioWithLogin(usuario, username, password);
            return ResponseEntity.status(HttpStatus.CREATED).body(saved);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error al crear usuario: " + e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        try {
            Usuario data = new Usuario();
            data.setNombre((String) body.get("nombre"));
            data.setApellidos((String) body.get("apellidos"));
            data.setTipoUsuario((String) body.get("tipoUsuario"));
            data.setCodigoAlumno((String) body.get("codigoAlumno"));
            data.setDocumento((String) body.get("documento"));
            data.setTelefono((String) body.get("telefono"));
            data.setEmail((String) body.get("email"));

            String username = (String) body.get("username");
            String password = (String) body.get("password");

            Usuario updated = usuarioService.updateUsuario(id, data, username, password);
            return ResponseEntity.ok(updated);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error al actualizar usuario: " + e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        try {
            usuarioService.deleteUsuario(id);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error al eliminar usuario: " + e.getMessage()));
        }
    }

    @PutMapping("/{id}/toggle-login")
    public ResponseEntity<?> toggleLoginStatus(@PathVariable Long id) {
        try {
            usuarioService.toggleLoginStatus(id);
            return ResponseEntity.ok(Map.of("message", "Estado de login actualizado"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error al cambiar estado: " + e.getMessage()));
        }
    }

    @PostMapping("/authenticate")
    public ResponseEntity<?> authenticate(@RequestBody Map<String, String> creds) {
        try {
            String username = creds.get("username");
            String password = creds.get("password");
            Usuario usuario = usuarioService.authenticate(username, password);
            if (usuario == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("error", "Credenciales inválidas o cuenta inactiva"));
            }
            return ResponseEntity.ok(usuario);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error en autenticación: " + e.getMessage()));
        }
    }
}
