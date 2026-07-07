package com.upt.usuarios.service;

import com.upt.usuarios.model.Usuario;
import com.upt.usuarios.model.UsuarioLogin;
import com.upt.usuarios.repository.UsuarioRepository;
import com.upt.usuarios.repository.UsuarioLoginRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
@Transactional
public class UsuarioService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@(virtual\\.)?upt\\.pe$");
    private static final Pattern LETTERS_SPACES = Pattern.compile("^[A-Za-zÁÉÍÓÚáéíóúÑñ ]+$");

    private final UsuarioRepository usuarioRepository;
    private final UsuarioLoginRepository loginRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          UsuarioLoginRepository loginRepository,
                          PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.loginRepository = loginRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<Usuario> listAll() {
        return usuarioRepository.findAllByOrderByApellidosAscNombreAsc();
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> findById(Long id) {
        return usuarioRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<UsuarioLogin> findByUsername(String username) {
        return loginRepository.findByUsername(username);
    }

    public Usuario saveUsuarioWithLogin(Usuario usuario, String username, String password) {
        validateNewUsuario(usuario, username);
        usuarioRepository.save(usuario);
        UsuarioLogin login = new UsuarioLogin();
        login.setUsuario(usuario);
        login.setUsername(username);
        login.setPasswordHash(passwordEncoder.encode(password));
        login.setActivo(true);
        loginRepository.save(login);
        return usuario;
    }

    public Usuario updateUsuario(Long id, Usuario data, String username, String password) {
        Usuario existing = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con ID: " + id));
        validateUpdateUsuario(data, id);
        existing.setNombre(data.getNombre());
        existing.setApellidos(data.getApellidos());
        existing.setTipoUsuario(data.getTipoUsuario());
        existing.setDocumento(data.getDocumento());
        existing.setTelefono(data.getTelefono());
        existing.setEmail(data.getEmail());
        existing.setCodigoAlumno(data.getCodigoAlumno());
        if (username != null && !username.isBlank()) {
            UsuarioLogin login = loginRepository.findByUsername(existing.getLogin().getUsername())
                    .orElseThrow(() -> new IllegalArgumentException("Login no encontrado"));
            if (!login.getUsername().equals(username)) {
                if (loginRepository.existsByUsername(username))
                    throw new IllegalArgumentException("El nombre de usuario ya está en uso");
                login.setUsername(username);
            }
            if (password != null && !password.isBlank())
                login.setPasswordHash(passwordEncoder.encode(password));
            loginRepository.save(login);
        }
        return usuarioRepository.save(existing);
    }

    public void deleteUsuario(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con ID: " + id));
        if (usuario.getLogin() != null)
            loginRepository.delete(usuario.getLogin());
        usuarioRepository.delete(usuario);
    }

    public void toggleLoginStatus(Long idUsuario) {
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con ID: " + idUsuario));
        UsuarioLogin login = usuario.getLogin();
        if (login == null) throw new IllegalArgumentException("El usuario no tiene credenciales de login");
        login.setActivo(!Boolean.TRUE.equals(login.getActivo()));
        loginRepository.save(login);
    }

    @Transactional(readOnly = true)
    public Usuario authenticate(String username, String password) {
        Optional<UsuarioLogin> loginOpt = loginRepository.findByUsername(username);
        if (loginOpt.isEmpty()) return null;
        UsuarioLogin login = loginOpt.get();
        if (!Boolean.TRUE.equals(login.getActivo())) return null;
        if (!passwordEncoder.matches(password, login.getPasswordHash())) return null;
        return login.getUsuario();
    }

    public String validateUsername(String username) {
        if (username == null || username.isBlank()) return "El nombre de usuario es obligatorio";
        if (!EMAIL_PATTERN.matcher(username).matches())
            return "Debe ser un correo institucional (@virtual.upt.pe o @upt.pe)";
        if (loginRepository.existsByUsername(username)) return "El nombre de usuario ya está en uso";
        return null;
    }

    public boolean existsByEmail(String email) {
        return usuarioRepository.existsByEmail(email);
    }

    public boolean existsByDocumento(String documento) {
        return usuarioRepository.existsByDocumento(documento);
    }

    private void validateNewUsuario(Usuario u, String username) {
        validateNombre(u.getNombre());
        validateApellidos(u.getApellidos());
        validateDocumento(u.getDocumento());
        validateTelefono(u.getTelefono());
        validateEmail(u.getEmail());
        if ("ALUMNO".equalsIgnoreCase(u.getTipoUsuario())) validateCodigoAlumno(u.getCodigoAlumno());
        String err = validateUsername(username);
        if (err != null) throw new IllegalArgumentException(err);
        if (usuarioRepository.existsByDocumento(u.getDocumento()))
            throw new IllegalArgumentException("El documento ya está registrado");
        if (usuarioRepository.existsByEmail(u.getEmail()))
            throw new IllegalArgumentException("El email ya está registrado");
    }

    private void validateUpdateUsuario(Usuario u, Long id) {
        validateNombre(u.getNombre());
        validateApellidos(u.getApellidos());
        validateDocumento(u.getDocumento());
        validateTelefono(u.getTelefono());
        validateEmail(u.getEmail());
        if ("ALUMNO".equalsIgnoreCase(u.getTipoUsuario())) validateCodigoAlumno(u.getCodigoAlumno());
        if (usuarioRepository.existsByDocumentoAndIdNot(u.getDocumento(), id))
            throw new IllegalArgumentException("El documento ya está registrado por otro usuario");
        if (usuarioRepository.existsByEmailAndIdNot(u.getEmail(), id))
            throw new IllegalArgumentException("El email ya está registrado por otro usuario");
        if ("ALUMNO".equalsIgnoreCase(u.getTipoUsuario()) && u.getCodigoAlumno() != null
                && usuarioRepository.existsByCodigoAlumnoAndIdNot(u.getCodigoAlumno(), id))
            throw new IllegalArgumentException("El código de alumno ya está registrado");
    }

    private void validateNombre(String nombre) {
        if (nombre == null || nombre.trim().length() < 2 || nombre.length() > 50)
            throw new IllegalArgumentException("El nombre debe tener entre 2 y 50 caracteres");
        if (!LETTERS_SPACES.matcher(nombre).matches())
            throw new IllegalArgumentException("El nombre solo puede contener letras y espacios");
    }

    private void validateApellidos(String apellidos) {
        if (apellidos == null || apellidos.trim().length() < 2 || apellidos.length() > 80)
            throw new IllegalArgumentException("Los apellidos deben tener entre 2 y 80 caracteres");
        if (!LETTERS_SPACES.matcher(apellidos).matches())
            throw new IllegalArgumentException("Los apellidos solo pueden contener letras y espacios");
    }

    private void validateDocumento(String documento) {
        if (documento == null || !documento.matches("\\d{8}"))
            throw new IllegalArgumentException("El documento debe tener exactamente 8 dígitos");
    }

    private void validateTelefono(String telefono) {
        if (telefono == null || !telefono.matches("\\d{9}"))
            throw new IllegalArgumentException("El teléfono debe tener exactamente 9 dígitos");
    }

    private void validateEmail(String email) {
        if (email == null || !EMAIL_PATTERN.matcher(email).matches())
            throw new IllegalArgumentException("Debe ser un correo institucional (@virtual.upt.pe o @upt.pe)");
    }

    private void validateCodigoAlumno(String codigo) {
        if (codigo == null || !codigo.matches("\\d{10}"))
            throw new IllegalArgumentException("El código de alumno debe tener exactamente 10 dígitos");
    }
}
