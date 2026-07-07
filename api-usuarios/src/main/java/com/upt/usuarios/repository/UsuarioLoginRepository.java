package com.upt.usuarios.repository;

import com.upt.usuarios.model.UsuarioLogin;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UsuarioLoginRepository extends JpaRepository<UsuarioLogin, Long> {

    Optional<UsuarioLogin> findByUsername(String username);

    boolean existsByUsername(String username);
}
