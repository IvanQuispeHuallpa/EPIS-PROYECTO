package com.upt.sistema.modules.objetos.repository;

import com.upt.sistema.modules.objetos.model.ObjetoEvidencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ObjetoEvidenciaRepository extends JpaRepository<ObjetoEvidencia, Long> {
    List<ObjetoEvidencia> findByObjetoIdObjetoAndTipoOrderByFechaSubidaAsc(Long idObjeto, String tipo);
    List<ObjetoEvidencia> findByEntregaIdEntregaAndTipoOrderByFechaSubidaAsc(Long idEntrega, String tipo);
    @Modifying @Query("DELETE FROM ObjetoEvidencia e WHERE e.usuario.idUsuario = :id")
    void eliminarPorUsuarioId(@Param("id") Long id);
}
