package com.upt.sistema.modules.objetos.service;

import com.upt.sistema.modules.objetos.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class UsuarioServiceTest {

    @Autowired
    private UsuarioService usuarioService;

    @Test
    void testFiltrarUsuariosBuscarYRol() {
        // We know from epis.sql that the database has a user 'Sebastian' who is an ALUMNO
        Page<Usuario> page = usuarioService.filtrarUsuarios("Sebastian", "ALUMNO", "asc", 0, 10);
        List<Usuario> alumnos = page.getContent();
        assertFalse(alumnos.isEmpty(), "Deberia encontrar al menos al alumno Sebastian");
        
        Usuario sebastian = alumnos.get(0);
        assertEquals("Sebastian", sebastian.getNombre());
        assertEquals("ALUMNO", sebastian.getTipoUsuario());
    }

    @Test
    void testFiltrarUsuariosOrdenAsc() {
        Page<Usuario> page = usuarioService.filtrarUsuarios(null, null, "asc", 0, 10);
        List<Usuario> usuarios = page.getContent();
        assertFalse(usuarios.isEmpty(), "El listado de usuarios no debe estar vacio");
        
        // Assert sorting is ASC by apellidos, then nombre
        for (int i = 0; i < usuarios.size() - 1; i++) {
            Usuario current = usuarios.get(i);
            Usuario next = usuarios.get(i + 1);
            int comp = current.getApellidos().compareToIgnoreCase(next.getApellidos());
            if (comp == 0) {
                comp = current.getNombre().compareToIgnoreCase(next.getNombre());
            }
            assertTrue(comp <= 0, "El ordenamiento ascendente por apellidos y nombre es incorrecto en el indice " + i);
        }
    }

    @Test
    void testFiltrarUsuariosOrdenDesc() {
        Page<Usuario> page = usuarioService.filtrarUsuarios(null, null, "desc", 0, 10);
        List<Usuario> usuarios = page.getContent();
        assertFalse(usuarios.isEmpty(), "El listado de usuarios no debe estar vacio");
        
        // Assert sorting is DESC by apellidos, then nombre
        for (int i = 0; i < usuarios.size() - 1; i++) {
            Usuario current = usuarios.get(i);
            Usuario next = usuarios.get(i + 1);
            int comp = current.getApellidos().compareToIgnoreCase(next.getApellidos());
            if (comp == 0) {
                comp = current.getNombre().compareToIgnoreCase(next.getNombre());
            }
            assertTrue(comp >= 0, "El ordenamiento descendente por apellidos y nombre es incorrecto en el indice " + i);
        }
    }

    @Test
    void testFiltrarUsuariosSinPaginacion() {
        List<Usuario> usuarios = usuarioService.filtrarUsuariosSinPaginacion("Sebastian", "ALUMNO", "asc");
        assertFalse(usuarios.isEmpty(), "El listado sin paginar no debe estar vacio");
        assertEquals(1, usuarios.size());
        assertEquals("Sebastian", usuarios.get(0).getNombre());
    }
}
