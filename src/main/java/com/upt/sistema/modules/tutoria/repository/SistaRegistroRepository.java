package com.upt.sistema.modules.tutoria.repository;

import com.upt.sistema.modules.tutoria.entity.SistaRegistro;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SistaRegistroRepository extends JpaRepository<SistaRegistro, Long> {
    List<SistaRegistro> findByEstado(String estado);
}
