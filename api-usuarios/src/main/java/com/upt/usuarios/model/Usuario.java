package com.upt.usuarios.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;

import java.util.Objects;

@Entity
@Table(name = "usuarios")
@JsonIgnoreProperties({"nombreCompleto", "rolEtiqueta"})
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Long id;

    @Column(nullable = false, length = 50)
    private String nombre;

    @Column(nullable = false, length = 80)
    private String apellidos;

    @Column(name = "tipo_usuario", nullable = false, length = 30)
    private String tipoUsuario;

    @Column(name = "codigo_alumno", length = 20)
    private String codigoAlumno;

    @Column(nullable = false, unique = true, length = 20)
    private String documento;

    @Column(nullable = false, length = 15)
    private String telefono;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @OneToOne(mappedBy = "usuario", fetch = FetchType.LAZY)
    private UsuarioLogin login;

    public Usuario() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }

    public String getTipoUsuario() { return tipoUsuario; }
    public void setTipoUsuario(String tipoUsuario) { this.tipoUsuario = tipoUsuario; }

    public String getCodigoAlumno() { return codigoAlumno; }
    public void setCodigoAlumno(String codigoAlumno) { this.codigoAlumno = codigoAlumno; }

    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public UsuarioLogin getLogin() { return login; }
    public void setLogin(UsuarioLogin login) { this.login = login; }

    public String getNombreCompleto() {
        return (nombre == null ? "" : nombre) + " " + (apellidos == null ? "" : apellidos);
    }

    public String getRolEtiqueta() {
        if (tipoUsuario == null) return "";
        return switch (tipoUsuario) {
            case "ADMIN" -> "Administrador";
            case "DOCENTE" -> "Docente";
            case "TUTOR" -> "Tutor";
            case "ALUMNO" -> "Alumno";
            default -> tipoUsuario;
        };
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Usuario usuario = (Usuario) o;
        return Objects.equals(id, usuario.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Usuario{" + "id=" + id + ", nombre='" + nombre + '\'' + ", apellidos='" + apellidos + '\'' + '}';
    }
}
