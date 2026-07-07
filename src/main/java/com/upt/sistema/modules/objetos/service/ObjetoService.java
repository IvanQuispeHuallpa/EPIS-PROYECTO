package com.upt.sistema.modules.objetos.service;

import com.upt.sistema.modules.objetos.model.*;
import com.upt.sistema.modules.objetos.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ObjetoService {
    private final ObjetoRepository objetoRepository;
    private final EntregaObjetoRepository entregaObjetoRepository;
    private final ObjetoEvidenciaRepository objetoEvidenciaRepository;
    private final HistorialObjetoRepository historialObjetoRepository;
    private final CatalogoService catalogoService;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    public ObjetoService(ObjetoRepository objetoRepository, EntregaObjetoRepository entregaObjetoRepository,
                         ObjetoEvidenciaRepository objetoEvidenciaRepository,
                         HistorialObjetoRepository historialObjetoRepository,
                         CatalogoService catalogoService) {
        this.objetoRepository = objetoRepository;
        this.entregaObjetoRepository = entregaObjetoRepository;
        this.objetoEvidenciaRepository = objetoEvidenciaRepository;
        this.historialObjetoRepository = historialObjetoRepository;
        this.catalogoService = catalogoService;
    }

    public List<Objeto> listar(String buscar, String estado, Usuario usuario) {
        String filtro = (buscar == null || buscar.isBlank()) ? null : buscar.trim();
        String est = (estado == null || estado.isBlank()) ? null : estado;
        if (esAlumno(usuario)) {
            if (Objeto.ESTADO_PENDIENTE.equals(est) || Objeto.ESTADO_RECHAZADO.equals(est)) est = null;
            return objetoRepository.filtrarPublicos(filtro, est);
        }
        return objetoRepository.filtrar(filtro, est);
    }

    public List<Objeto> listarTodos() { return objetoRepository.findAllByOrderByIdObjetoDesc(); }
    public List<Objeto> listarNoEntregados() { return objetoRepository.findByEstadoOrderByIdObjetoDesc(Objeto.ESTADO_NO_ENTREGADO); }
    public List<Objeto> listarPendientesConfirmacion() { return objetoRepository.findByEstadoOrderByIdObjetoDesc(Objeto.ESTADO_PENDIENTE); }

    public Objeto buscar(Long id) {
        return objetoRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Objeto no encontrado"));
    }

    public Objeto nuevoObjeto() {
        Objeto objeto = new Objeto();
        objeto.setCodigo(generarCodigo());
        objeto.setFechaEncontrado(LocalDate.now());
        objeto.setEstado(Objeto.ESTADO_PENDIENTE);
        return objeto;
    }

    @Transactional
    public Objeto registrar(Objeto objeto, String tipoUbicacion, Long idUbicacion, Long idClaseObjeto, Usuario usuario, MultipartFile[] fotos) {
        if (usuario == null) throw new IllegalStateException("No se pudo identificar al usuario autenticado.");
        if (objeto.getCodigo() == null || objeto.getCodigo().isBlank()) objeto.setCodigo(generarCodigo());
        objeto.setClaseObjeto(catalogoService.buscarClase(idClaseObjeto));
        objeto.setUsuarioReporto(usuario);
        objeto.setFechaReporte(LocalDateTime.now());
        if (esTutor(usuario)) {
            objeto.setEstado(Objeto.ESTADO_NO_ENTREGADO);
            objeto.setUsuarioConfirmo(usuario);
            objeto.setFechaPublicacion(LocalDateTime.now());
            objeto.setObservacionRevision("Reporte registrado directamente por tutoria.");
        } else {
            objeto.setEstado(Objeto.ESTADO_PENDIENTE);
            objeto.setFechaPublicacion(null);
            objeto.setUsuarioConfirmo(null);
        }
        asignarUbicacion(objeto, tipoUbicacion, idUbicacion);
        Objeto guardado = objetoRepository.save(objeto);
        guardarEvidencias(guardado, null, usuario, ObjetoEvidencia.TIPO_REPORTE, fotos, fotos != null);
        registrarHistorial(guardado, usuario, "Reportado", esTutor(usuario) ? "Objeto registrado y publicado por tutoria." : "Objeto pendiente de confirmacion por tutoria.");
        if (esTutor(usuario)) {
            registrarHistorial(guardado, usuario, "Confirmado", "Confirmacion automatica por registro directo de tutoria.");
        }
        return guardado;
    }

    @Transactional
    public Objeto actualizar(Long id, Objeto datos, String tipoUbicacion, Long idUbicacion, Long idClaseObjeto, Usuario usuario) {
        Objeto objeto = buscar(id);
        objeto.setCodigo(datos.getCodigo());
        objeto.setNombreObjeto(datos.getNombreObjeto());
        objeto.setDescripcion(datos.getDescripcion());
        objeto.setFechaEncontrado(datos.getFechaEncontrado());
        objeto.setPersonaEncontro(datos.getPersonaEncontro());
        objeto.setClaseObjeto(catalogoService.buscarClase(idClaseObjeto));
        asignarUbicacion(objeto, tipoUbicacion, idUbicacion);
        Objeto guardado = objetoRepository.save(objeto);
        registrarHistorial(guardado, usuario, "Modificado", null);
        return guardado;
    }

    @Transactional
    public void confirmar(Long idObjeto, Usuario tutor, String observacion) {
        if (tutor == null) throw new IllegalStateException("No se pudo identificar al usuario.");
        if (!esTutor(tutor)) throw new IllegalStateException("Esta accion solo puede realizarla la tutora.");
        Objeto objeto = buscar(idObjeto);
        if (!objeto.isPendienteConfirmacion()) {
            throw new IllegalStateException("Solo se pueden confirmar objetos pendientes.");
        }
        objeto.setEstado(Objeto.ESTADO_NO_ENTREGADO);
        objeto.setUsuarioConfirmo(tutor);
        objeto.setFechaPublicacion(LocalDateTime.now());
        objeto.setObservacionRevision(limpiarObservacion(observacion));
        objetoRepository.save(objeto);
        registrarHistorial(objeto, tutor, "Confirmado", objeto.getObservacionRevision());
    }

    @Transactional
    public void rechazar(Long idObjeto, Usuario tutor, String observacion) {
        if (tutor == null || !esTutor(tutor)) throw new IllegalStateException("Esta accion solo puede realizarla la tutora.");
        Objeto objeto = buscar(idObjeto);
        if (!objeto.isPendienteConfirmacion()) {
            throw new IllegalStateException("Solo se pueden rechazar objetos pendientes.");
        }
        objeto.setEstado(Objeto.ESTADO_RECHAZADO);
        objeto.setUsuarioConfirmo(tutor);
        objeto.setObservacionRevision(limpiarObservacion(observacion));
        objetoRepository.save(objeto);
        registrarHistorial(objeto, tutor, "Rechazado", objeto.getObservacionRevision());
    }

    @Transactional
    public EntregaObjeto entregar(Long idObjeto, EntregaObjeto entrega, Usuario usuarioEntrego, MultipartFile[] fotos) {
        if (usuarioEntrego == null || !esTutor(usuarioEntrego))
            throw new IllegalStateException("Esta accion solo puede realizarla la tutora.");
        Objeto objeto = buscar(idObjeto);
        if (!objeto.isNoEntregado()) {
            throw new IllegalStateException("Solo se pueden entregar objetos confirmados y no entregados.");
        }
        if (entregaObjetoRepository.existsByObjetoIdObjetoAndAnuladaFalse(idObjeto)) {
            throw new IllegalStateException("El objeto ya tiene una entrega activa.");
        }
        entrega.setObjeto(objeto);
        entrega.setUsuarioEntrego(usuarioEntrego);
        entrega.setAnulada(false);
        EntregaObjeto guardada = entregaObjetoRepository.save(entrega);
        guardarEvidencias(objeto, guardada, usuarioEntrego, ObjetoEvidencia.TIPO_ENTREGA, fotos, fotos != null);
        objeto.setEstado(Objeto.ESTADO_ENTREGADO);
        objetoRepository.save(objeto);
        registrarHistorial(objeto, usuarioEntrego, "Entregado", "Entrega registrada por tutoria.");
        return guardada;
    }

    @Transactional
    public void anularEntrega(Long idEntrega, Usuario tutor, String motivo) {
        if (tutor == null || !esTutor(tutor)) throw new IllegalStateException("Esta accion solo puede realizarla la tutora.");
        EntregaObjeto entrega = entregaObjetoRepository.findById(idEntrega)
                .orElseThrow(() -> new IllegalArgumentException("Entrega no encontrada"));
        if (Boolean.TRUE.equals(entrega.getAnulada())) {
            throw new IllegalStateException("La entrega ya fue anulada.");
        }
        Objeto objeto = entrega.getObjeto();
        entrega.setAnulada(true);
        entrega.setFechaAnulacion(LocalDateTime.now());
        entrega.setMotivoAnulacion(limpiarObservacion(motivo));
        entrega.setUsuarioAnulo(tutor);
        entregaObjetoRepository.save(entrega);
        objeto.setEstado(Objeto.ESTADO_NO_ENTREGADO);
        objetoRepository.save(objeto);
        registrarHistorial(objeto, tutor, "Entrega anulada", entrega.getMotivoAnulacion());
    }

    public List<ObjetoEvidencia> fotosReporte(Long idObjeto) {
        return objetoEvidenciaRepository.findByObjetoIdObjetoAndTipoOrderByFechaSubidaAsc(idObjeto, ObjetoEvidencia.TIPO_REPORTE);
    }

    public List<ObjetoEvidencia> fotosEntrega(Long idEntrega) {
        return objetoEvidenciaRepository.findByEntregaIdEntregaAndTipoOrderByFechaSubidaAsc(idEntrega, ObjetoEvidencia.TIPO_ENTREGA);
    }

    public EntregaObjeto entregaActiva(Long idObjeto) {
        return entregaObjetoRepository.findByObjetoIdObjetoAndAnuladaFalse(idObjeto).orElse(null);
    }

    public List<EntregaObjeto> listarEntregas() {
        return entregaObjetoRepository.findAllByOrderByFechaEntregaDesc();
    }

    public List<HistorialObjeto> listarHistorial() {
        return historialObjetoRepository.findAllByOrderByFechaDesc();
    }

    public List<Objeto> listarSolicitados() {
        return objetoRepository.findByEstadoAndUsuarioSolicitanteIsNotNullOrderByIdObjetoDesc(Objeto.ESTADO_NO_ENTREGADO);
    }

    @Transactional
    public void solicitar(Long idObjeto, Usuario alumno) {
        Objeto objeto = buscar(idObjeto);
        if (!objeto.isNoEntregado()) {
            throw new IllegalStateException("Solo se pueden solicitar objetos en estado 'No entregado'.");
        }
        if (objeto.getUsuarioSolicitante() != null) {
            throw new IllegalStateException("Este objeto ya fue solicitado por otro alumno.");
        }
        objeto.setUsuarioSolicitante(alumno);
        objeto.setFechaSolicitud(LocalDateTime.now());
        objetoRepository.save(objeto);
        registrarHistorial(objeto, alumno, "Solicitado", "El alumno reclamo el objeto.");
    }

    @Transactional
    public void aceptarSolicitud(Long idObjeto, Usuario tutor) {
        if (tutor == null || !esTutor(tutor)) throw new IllegalStateException("Esta accion solo puede realizarla la tutora.");
        Objeto objeto = buscar(idObjeto);
        if (objeto.getUsuarioSolicitante() == null) {
            throw new IllegalStateException("Este objeto no tiene ninguna solicitud pendiente.");
        }
        if (!objeto.isNoEntregado()) {
            throw new IllegalStateException("El objeto ya no esta disponible.");
        }
        if (entregaObjetoRepository.existsByObjetoIdObjetoAndAnuladaFalse(idObjeto)) {
            throw new IllegalStateException("El objeto ya tiene una entrega activa.");
        }
        Usuario solicitante = objeto.getUsuarioSolicitante();
        EntregaObjeto entrega = new EntregaObjeto();
        entrega.setObjeto(objeto);
        entrega.setUsuarioEntrego(tutor);
        entrega.setTipoReceptor("Estudiante");
        entrega.setNombreReceptor(solicitante.getNombre());
        entrega.setApellidosReceptor(solicitante.getApellidos());
        entrega.setDocumentoReceptor(solicitante.getDocumento());
        entrega.setCodigoEstudiante(solicitante.getCodigoAlumno());
        entrega.setEmail(solicitante.getEmail());
        entrega.setTelefono(solicitante.getTelefono());
        entrega.setAnulada(false);
        entregaObjetoRepository.save(entrega);
        objeto.setEstado(Objeto.ESTADO_ENTREGADO);
        objetoRepository.save(objeto);
        registrarHistorial(objeto, tutor, "Entregado", "Entrega por solicitud de alumno: " + solicitante.getNombreCompleto());
    }

    public long total() { return objetoRepository.count(); }
    public long totalEntregados() { return objetoRepository.countByEstado(Objeto.ESTADO_ENTREGADO); }
    public long totalNoEntregados() { return objetoRepository.countByEstado(Objeto.ESTADO_NO_ENTREGADO); }
    public long totalPendientes() { return objetoRepository.countByEstado(Objeto.ESTADO_PENDIENTE); }

    public String generarCodigo() {
        long numero = objetoRepository.count() + 1;
        String codigo;
        do {
            codigo = String.format("%04d", numero++);
        } while (objetoRepository.existsByCodigo(codigo));
        return codigo;
    }

    private void asignarUbicacion(Objeto objeto, String tipoUbicacion, Long idUbicacion) {
        objeto.setAula(null);
        objeto.setLaboratorio(null);
        objeto.setAmbienteGeneral(null);
        if (idUbicacion == null) throw new IllegalArgumentException("Debe seleccionar una ubicacion.");
        if ("AULA".equalsIgnoreCase(tipoUbicacion)) objeto.setAula(catalogoService.buscarAula(idUbicacion));
        else if ("LABORATORIO".equalsIgnoreCase(tipoUbicacion)) objeto.setLaboratorio(catalogoService.buscarLaboratorio(idUbicacion));
        else if ("AMBIENTE".equalsIgnoreCase(tipoUbicacion)) objeto.setAmbienteGeneral(catalogoService.buscarAmbiente(idUbicacion));
        else throw new IllegalArgumentException("Tipo de ubicacion invalido.");
    }

    private void guardarEvidencias(Objeto objeto, EntregaObjeto entrega, Usuario usuario, String tipo, MultipartFile[] fotos, boolean obligatorio) {
        List<MultipartFile> validas = fotos == null ? List.of() : java.util.Arrays.stream(fotos)
                .filter(f -> f != null && !f.isEmpty())
                .toList();
        if (obligatorio && validas.isEmpty()) {
            throw new IllegalArgumentException("Debe adjuntar al menos una foto como evidencia.");
        }
        if (validas.size() > 2) {
            throw new IllegalArgumentException("Solo puede adjuntar una o dos fotos como evidencia.");
        }
        for (MultipartFile foto : validas) {
            ObjetoEvidencia evidencia = new ObjetoEvidencia();
            evidencia.setObjeto(objeto);
            evidencia.setEntrega(entrega);
            evidencia.setUsuario(usuario);
            evidencia.setTipo(tipo);
            evidencia.setNombreArchivo(foto.getOriginalFilename());
            evidencia.setRutaArchivo(guardarArchivo(foto));
            objetoEvidenciaRepository.save(evidencia);
        }
    }

    private String guardarArchivo(MultipartFile foto) {
        String contentType = foto.getContentType();
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            throw new IllegalArgumentException("Las evidencias deben ser imagenes.");
        }
        String extension = extension(foto.getOriginalFilename());
        String nombre = UUID.randomUUID() + extension;
        try {
            Path carpeta = Paths.get(uploadDir, "objetos").toAbsolutePath().normalize();
            Files.createDirectories(carpeta);
            Files.copy(foto.getInputStream(), carpeta.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
            return "/uploads/objetos/" + nombre;
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo guardar la evidencia fotografica.");
        }
    }

    private String extension(String nombreOriginal) {
        if (nombreOriginal == null || !nombreOriginal.contains(".")) return ".jpg";
        String ext = nombreOriginal.substring(nombreOriginal.lastIndexOf('.')).toLowerCase(Locale.ROOT);
        if (!List.of(".jpg", ".jpeg", ".png", ".gif", ".webp").contains(ext)) {
            throw new IllegalArgumentException("Formato de imagen no permitido. Use JPG, PNG, GIF o WEBP.");
        }
        return ext;
    }

    private String limpiarObservacion(String observacion) {
        if (observacion == null || observacion.isBlank()) return null;
        String texto = observacion.trim();
        return texto.length() > 300 ? texto.substring(0, 300) : texto;
    }

    private void registrarHistorial(Objeto objeto, Usuario usuario, String accion, String detalle) {
        HistorialObjeto historial = new HistorialObjeto();
        historial.setObjeto(objeto);
        historial.setUsuario(usuario);
        historial.setAccion(accion);
        historial.setDetalle(detalle);
        historialObjetoRepository.save(historial);
    }

    private boolean esTutor(Usuario usuario) {
        return usuario != null && "TUTOR".equalsIgnoreCase(usuario.getTipoUsuario());
    }

    private boolean esAlumno(Usuario usuario) {
        return usuario != null && "ALUMNO".equalsIgnoreCase(usuario.getTipoUsuario());
    }
}
