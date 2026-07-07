package com.upt.sistema.modules.objetos.service;

import com.upt.sistema.modules.objetos.model.Usuario;
import com.upt.sistema.modules.objetos.model.UsuarioLogin;
import com.upt.sistema.modules.objetos.repository.LogInicioSesionRepository;
import com.upt.sistema.modules.objetos.repository.UsuarioLoginRepository;
import com.upt.sistema.modules.objetos.repository.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import java.util.List;
import java.util.Optional;

@Service
public class UsuarioService {
    public static final String EMAIL_INSTITUCIONAL_REGEX = "^[A-Za-z0-9._%+-]+@(virtual\\.)?upt\\.pe$";

    private final UsuarioRepository usuarioRepository;
    private final UsuarioLoginRepository usuarioLoginRepository;
    private final LogInicioSesionRepository logInicioSesionRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          UsuarioLoginRepository usuarioLoginRepository,
                          LogInicioSesionRepository logInicioSesionRepository,
                          PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioLoginRepository = usuarioLoginRepository;
        this.logInicioSesionRepository = logInicioSesionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<Usuario> listarUsuarios() {
        return usuarioRepository.findAllByOrderByApellidosAscNombreAsc();
    }

    public Page<Usuario> filtrarUsuarios(String buscar, String rol, String orden, int pagina, int tamano) {
        String buscarParam = (buscar == null || buscar.trim().isEmpty()) ? null : buscar.trim();
        String rolParam = (rol == null || rol.trim().isEmpty() || "TODOS".equalsIgnoreCase(rol.trim()) || "ALL".equalsIgnoreCase(rol.trim())) ? null : rol.trim().toUpperCase();
        
        Sort sort = Sort.by(Sort.Direction.ASC, "apellidos", "nombre");
        if ("desc".equalsIgnoreCase(orden)) {
            sort = Sort.by(Sort.Direction.DESC, "apellidos", "nombre");
        }
        
        Pageable pageable = PageRequest.of(pagina, tamano, sort);
        return usuarioRepository.filtrarUsuarios(buscarParam, rolParam, pageable);
    }

    public List<Usuario> filtrarUsuariosSinPaginacion(String buscar, String rol, String orden) {
        String buscarParam = (buscar == null || buscar.trim().isEmpty()) ? null : buscar.trim();
        String rolParam = (rol == null || rol.trim().isEmpty() || "TODOS".equalsIgnoreCase(rol.trim()) || "ALL".equalsIgnoreCase(rol.trim())) ? null : rol.trim().toUpperCase();
        
        Sort sort = Sort.by(Sort.Direction.ASC, "apellidos", "nombre");
        if ("desc".equalsIgnoreCase(orden)) {
            sort = Sort.by(Sort.Direction.DESC, "apellidos", "nombre");
        }
        
        return usuarioRepository.filtrarUsuariosSinPaginacion(buscarParam, rolParam, sort);
    }

    public Optional<Usuario> buscarUsuario(Long id) {
        return usuarioRepository.findById(id);
    }

    public Optional<UsuarioLogin> buscarLoginPorUsername(String username) {
        return usuarioLoginRepository.findByUsername(username);
    }

    public Usuario usuarioActual(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) return null;
        return usuarioLoginRepository.findByUsername(authentication.getName())
                .map(UsuarioLogin::getUsuario)
                .orElse(null);
    }

    @Transactional
    public Usuario guardarUsuarioConLogin(Usuario usuario, String username, String password) {
        usuario.setTipoUsuario(normalizarRol(usuario.getTipoUsuario()));
        normalizarDatosUsuario(usuario);
        validarDatosUsuario(usuario, null);
        validarUsername(username, null);
        validarPasswordNuevo(password);
        Usuario guardado = usuarioRepository.save(usuario);
        if (username != null && !username.isBlank()) {
            UsuarioLogin login = new UsuarioLogin();
            login.setUsuario(guardado);
            login.setUsername(username.trim().toLowerCase());
            login.setPasswordHash(passwordEncoder.encode((password == null || password.isBlank()) ? "123456" : password));
            login.setActivo(true);
            usuarioLoginRepository.save(login);
        }
        return guardado;
    }

    @Transactional
    public Usuario actualizarUsuario(Long id, Usuario datos, String username, String password) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        usuario.setNombre(datos.getNombre());
        usuario.setApellidos(datos.getApellidos());
        usuario.setTipoUsuario(normalizarRol(datos.getTipoUsuario()));
        usuario.setCodigoAlumno(datos.getCodigoAlumno());
        usuario.setDocumento(datos.getDocumento());
        usuario.setTelefono(datos.getTelefono());
        usuario.setEmail(datos.getEmail());
        normalizarDatosUsuario(usuario);
        validarDatosUsuario(usuario, id);
        Usuario guardado = usuarioRepository.save(usuario);
        UsuarioLogin login = guardado.getLogin();
        if (login != null) {
            if (username != null && !username.isBlank()) {
                validarUsername(username, login.getIdLogin());
                login.setUsername(username.trim().toLowerCase());
            }
            if (password != null && !password.isBlank()) {
                validarPasswordOpcional(password);
                login.setPasswordHash(passwordEncoder.encode(password));
            }
            usuarioLoginRepository.save(login);
        }
        return guardado;
    }

    @Transactional
    public void eliminarUsuario(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        logInicioSesionRepository.eliminarPorUsuarioId(id);
        if (usuario.getLogin() != null) {
            usuarioLoginRepository.delete(usuario.getLogin());
        }
        usuarioRepository.delete(usuario);
    }

    @Transactional
    public void cambiarEstadoLogin(Long idLogin) {
        UsuarioLogin login = usuarioLoginRepository.findById(idLogin)
                .orElseThrow(() -> new IllegalArgumentException("Login no encontrado"));
        login.setActivo(!Boolean.TRUE.equals(login.getActivo()));
        usuarioLoginRepository.save(login);
    }

    public boolean existeUsername(String username) {
        return usuarioLoginRepository.existsByUsername(username);
    }

    public long contarUsuarios() {
        return usuarioRepository.count();
    }

    private String normalizarRol(String rol) {
        if (rol == null) return "ALUMNO";
        return rol.trim().toUpperCase();
    }

    private void normalizarDatosUsuario(Usuario usuario) {
        usuario.setNombre(limpiar(usuario.getNombre()));
        usuario.setApellidos(limpiar(usuario.getApellidos()));
        usuario.setDocumento(limpiar(usuario.getDocumento()));
        usuario.setTelefono(limpiar(usuario.getTelefono()));
        String email = limpiar(usuario.getEmail());
        usuario.setEmail(email == null ? null : email.toLowerCase());
        if ("ALUMNO".equals(usuario.getTipoUsuario())) {
            usuario.setCodigoAlumno(limpiar(usuario.getCodigoAlumno()));
        } else {
            usuario.setCodigoAlumno(null);
        }
    }

    private void validarDatosUsuario(Usuario usuario, Long idUsuarioActual) {
        validarTexto(usuario.getNombre(), 2, 50, "Los nombres deben tener entre 2 y 50 letras.");
        validarTexto(usuario.getApellidos(), 2, 80, "Los apellidos deben tener entre 2 y 80 letras.");

        if (usuario.getDocumento() == null || !usuario.getDocumento().matches("\\d{8}")) {
            throw new IllegalArgumentException("El DNI debe tener exactamente 8 numeros.");
        }
        if (existeDocumento(usuario.getDocumento(), idUsuarioActual)) {
            throw new IllegalArgumentException("El DNI ya esta registrado.");
        }

        if (usuario.getTelefono() == null || !usuario.getTelefono().matches("\\d{9}")) {
            throw new IllegalArgumentException("El telefono debe tener exactamente 9 numeros.");
        }

        if (usuario.getEmail() == null || !usuario.getEmail().matches(EMAIL_INSTITUCIONAL_REGEX)) {
            throw new IllegalArgumentException("El email institucional debe ser usuario@virtual.upt.pe.");
        }
        if (existeEmail(usuario.getEmail(), idUsuarioActual)) {
            throw new IllegalArgumentException("El email institucional ya esta registrado.");
        }

        if ("ALUMNO".equals(usuario.getTipoUsuario())) {
            if (usuario.getCodigoAlumno() == null || !usuario.getCodigoAlumno().matches("\\d{10}")) {
                throw new IllegalArgumentException("El codigo de alumno debe tener exactamente 10 numeros.");
            }
            if (existeCodigoAlumno(usuario.getCodigoAlumno(), idUsuarioActual)) {
                throw new IllegalArgumentException("El codigo de alumno ya esta registrado.");
            }
        }
    }

    private void validarUsername(String username, Long idLoginActual) {
        if (username == null || !username.trim().toLowerCase().matches(EMAIL_INSTITUCIONAL_REGEX)) {
            throw new IllegalArgumentException("El acceso debe ser un correo usuario@virtual.upt.pe");
        }
        String normalizado = username.trim().toLowerCase();
        boolean repetido = idLoginActual == null
                ? usuarioLoginRepository.existsByUsername(normalizado)
                : usuarioLoginRepository.existsByUsernameAndIdLoginNot(normalizado, idLoginActual);
        if (repetido) {
            throw new IllegalArgumentException("El correo de acceso ya existe.");
        }
    }

    private void validarPasswordNuevo(String password) {
        if (password == null || password.trim().length() < 8) {
            throw new IllegalArgumentException("La contrasena debe tener al menos 8 caracteres.");
        }
    }

    private void validarPasswordOpcional(String password) {
        if (password != null && !password.isBlank() && password.trim().length() < 8) {
            throw new IllegalArgumentException("La contrasena debe tener al menos 8 caracteres.");
        }
    }

    private void validarTexto(String valor, int min, int max, String mensaje) {
        if (valor == null || valor.length() < min || valor.length() > max || !valor.matches("[\\p{L} ]+")) {
            throw new IllegalArgumentException(mensaje);
        }
    }

    private boolean existeCodigoAlumno(String codigoAlumno, Long idUsuarioActual) {
        return idUsuarioActual == null
                ? usuarioRepository.existsByCodigoAlumno(codigoAlumno)
                : usuarioRepository.existsByCodigoAlumnoAndIdUsuarioNot(codigoAlumno, idUsuarioActual);
    }

    private boolean existeDocumento(String documento, Long idUsuarioActual) {
        return idUsuarioActual == null
                ? usuarioRepository.existsByDocumento(documento)
                : usuarioRepository.existsByDocumentoAndIdUsuarioNot(documento, idUsuarioActual);
    }

    private boolean existeEmail(String email, Long idUsuarioActual) {
        return idUsuarioActual == null
                ? usuarioRepository.existsByEmail(email)
                : usuarioRepository.existsByEmailAndIdUsuarioNot(email, idUsuarioActual);
    }

    private String limpiar(String valor) {
        return valor == null || valor.trim().isEmpty() ? null : valor.trim();
    }
}
