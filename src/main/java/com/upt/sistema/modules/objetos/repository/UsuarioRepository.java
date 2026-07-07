package com.upt.sistema.modules.objetos.repository;

import com.upt.sistema.modules.objetos.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import java.util.List;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    List<Usuario> findAllByOrderByApellidosAscNombreAsc();
    
    @Query("SELECT u FROM Usuario u WHERE " +
           "(:buscar IS NULL OR LOWER(u.nombre) LIKE LOWER(CONCAT('%', :buscar, '%')) OR " +
           "LOWER(u.apellidos) LIKE LOWER(CONCAT('%', :buscar, '%')) OR " +
           "LOWER(u.email) LIKE LOWER(CONCAT('%', :buscar, '%')) OR " +
           "u.documento LIKE CONCAT('%', :buscar, '%')) " +
           "AND (:rol IS NULL OR u.tipoUsuario = :rol)")
    Page<Usuario> filtrarUsuarios(@Param("buscar") String buscar, @Param("rol") String rol, Pageable pageable);

    @Query("SELECT u FROM Usuario u WHERE " +
           "(:buscar IS NULL OR LOWER(u.nombre) LIKE LOWER(CONCAT('%', :buscar, '%')) OR " +
           "LOWER(u.apellidos) LIKE LOWER(CONCAT('%', :buscar, '%')) OR " +
           "LOWER(u.email) LIKE LOWER(CONCAT('%', :buscar, '%')) OR " +
           "u.documento LIKE CONCAT('%', :buscar, '%')) " +
           "AND (:rol IS NULL OR u.tipoUsuario = :rol)")
    List<Usuario> filtrarUsuariosSinPaginacion(@Param("buscar") String buscar, @Param("rol") String rol, Sort sort);

    long countByTipoUsuario(String tipoUsuario);
    boolean existsByCodigoAlumno(String codigoAlumno);
    boolean existsByCodigoAlumnoAndIdUsuarioNot(String codigoAlumno, Long idUsuario);
    boolean existsByDocumento(String documento);
    boolean existsByDocumentoAndIdUsuarioNot(String documento, Long idUsuario);
    boolean existsByEmail(String email);
    boolean existsByEmailAndIdUsuarioNot(String email, Long idUsuario);
}
