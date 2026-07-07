package com.upt.usuarios.repository;

import com.upt.usuarios.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByDocumento(String documento);

    Optional<Usuario> findByCodigoAlumno(String codigoAlumno);

    List<Usuario> findAllByOrderByApellidosAscNombreAsc();

    boolean existsByEmail(String email);

    boolean existsByDocumento(String documento);

    boolean existsByCodigoAlumno(String codigoAlumno);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByDocumentoAndIdNot(String documento, Long id);

    boolean existsByCodigoAlumnoAndIdNot(String codigoAlumno, Long id);
}
