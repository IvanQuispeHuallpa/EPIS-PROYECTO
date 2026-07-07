package com.upt.sistema.modules.objetos.service;

import com.upt.sistema.modules.objetos.model.*;
import com.upt.sistema.modules.objetos.repository.*;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class CatalogoService {
    private final EscuelaRepository escuelaRepository;
    private final AulaRepository aulaRepository;
    private final LaboratorioRepository laboratorioRepository;
    private final AmbienteGeneralRepository ambienteGeneralRepository;
    private final ClaseObjetoRepository claseObjetoRepository;

    public CatalogoService(EscuelaRepository escuelaRepository, AulaRepository aulaRepository,
                           LaboratorioRepository laboratorioRepository,
                           AmbienteGeneralRepository ambienteGeneralRepository,
                           ClaseObjetoRepository claseObjetoRepository) {
        this.escuelaRepository = escuelaRepository;
        this.aulaRepository = aulaRepository;
        this.laboratorioRepository = laboratorioRepository;
        this.ambienteGeneralRepository = ambienteGeneralRepository;
        this.claseObjetoRepository = claseObjetoRepository;
    }

    public List<ClaseObjeto> listarClases() { return claseObjetoRepository.findAllByOrderByNombreClaseAsc(); }
    public List<Aula> listarAulas() { return aulaRepository.findAllByOrderByCodigoAulaAsc(); }
    public List<Laboratorio> listarLaboratorios() { return laboratorioRepository.findAllByOrderByCodigoLaboratorioAsc(); }
    public List<AmbienteGeneral> listarAmbientes() { return ambienteGeneralRepository.findAllByOrderByTipoAmbienteAscNombreAmbienteAsc(); }
    public ClaseObjeto buscarClase(Long id) { return claseObjetoRepository.findById(id).orElseThrow(); }
    public Aula buscarAula(Long id) { return aulaRepository.findById(id).orElseThrow(); }
    public Laboratorio buscarLaboratorio(Long id) { return laboratorioRepository.findById(id).orElseThrow(); }
    public AmbienteGeneral buscarAmbiente(Long id) { return ambienteGeneralRepository.findById(id).orElseThrow(); }
}
