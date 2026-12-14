package com.localrepair.services;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.PresupuestoConProfesionalDTO;
import com.localrepair.dto.PresupuestoDTO;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccountFrozenException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.InvalidStateTransitionException;
import com.localrepair.exceptions.UnaccreditedProfessionalException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.Profesional;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.models.Vivienda;
import com.localrepair.repository.CategoriaDAO;
import com.localrepair.repository.PresupuestoDAO;
import com.localrepair.repository.ProfesionalDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.ViviendaDAO;
import com.localrepair.repository.jdbc.CategoriaDAOJdbc;
import com.localrepair.repository.jdbc.PresupuestoDAOJdbc;
import com.localrepair.repository.jdbc.ProfesionalDAOJdbc;
import com.localrepair.repository.jdbc.SolicitudDAOJdbc;
import com.localrepair.repository.jdbc.ViviendaDAOJdbc;
import com.localrepair.security.Rbac;
import com.localrepair.services.ai.AsistenteIA;
import com.localrepair.services.ai.AIServiceFactory;
import com.localrepair.util.TextosEnum;
import com.localrepair.util.Validador;

// Presupuestos (CU-14, RF-14, RF-06, RF-24). Aplica RN-01 (acreditación), RN-03 (importes) y RN-05 (72 h).
public class PresupuestoService {

    private static final Logger LOG = LoggerConfig.getLogger(PresupuestoService.class);
    private static final int HORAS_VALIDEZ = 72;

    private final PresupuestoDAO presupuestoDAO;
    private final ProfesionalDAO profesionalDAO;
    private final CategoriaDAO categoriaDAO;
    private final SolicitudDAO solicitudDAO;
    private final NotificacionService notificacionService;
    private final AsistenteService asistenteService;
    private final ViviendaDAO viviendaDAO;

    public PresupuestoService() {
        this(new PresupuestoDAOJdbc(), new ProfesionalDAOJdbc(), new CategoriaDAOJdbc(), new SolicitudDAOJdbc(),
            new ViviendaDAOJdbc(), new NotificacionService(), AIServiceFactory.crearSegunConfig());
    }

    public PresupuestoService(PresupuestoDAO presupuestoDAO, ProfesionalDAO profesionalDAO, CategoriaDAO categoriaDAO,
                              SolicitudDAO solicitudDAO, ViviendaDAO viviendaDAO,
                              NotificacionService notificacionService, AsistenteIA asistente) {
        this.presupuestoDAO = presupuestoDAO;
        this.profesionalDAO = profesionalDAO;
        this.categoriaDAO = categoriaDAO;
        this.solicitudDAO = solicitudDAO;
        this.viviendaDAO = viviendaDAO;
        this.notificacionService = notificacionService;
        this.asistenteService = new AsistenteService(asistente);
    }

    // CU-14: valida cuenta, estado de la solicitud y acreditación; calcula importes y guarda en EMITIDO.
    public Presupuesto emitirPresupuesto(PresupuestoDTO dto) {
        Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL);
        if (dto == null) {
            throw new ValidationException("Faltan los datos del presupuesto.");
        }
        Profesional pro = buscarProfesional(u.getIdUsuario());
        SolicitudAveria solicitud = solicitudDAO.buscarPorId(dto.idSolicitud())
            .orElseThrow(() -> new EntityNotFoundException("La solicitud ya no está disponible."));
        CategoriaServicio categoria = buscarCategoria(solicitud.getIdCategoria());
        Vivienda vivienda = viviendaDAO.buscarPorId(solicitud.getIdVivienda())
            .orElseThrow(() -> new EntityNotFoundException("La vivienda de la avería ya no está disponible."));

        validarPrecondicionesEmision(pro, solicitud, categoria, vivienda);
        Presupuesto p = construirPresupuestoEmitido(dto, pro, categoria, solicitud.getIdSolicitud());
        persistirEmisionTransaccional(p, pro, solicitud.getIdSolicitud());

        LOG.info("Presupuesto emitido: id " + p.getIdPresupuesto() + ", solicitud " + p.getIdSolicitud());
        return p;
    }

    private void validarPrecondicionesEmision(Profesional pro, SolicitudAveria solicitud, CategoriaServicio categoria,
                                              Vivienda vivienda) {
        exigirCuentaActiva(pro);
        exigirSolicitudPresupuestable(solicitud);
        exigirZona(pro, vivienda);
        exigirAcreditacion(pro, categoria);
    }

    // CU-14 precondición: la avería tiene que estar en la zona del profesional.
    // Misma regla que el marketplace y el aviso de nuevas averías (SolicitudService.estaEnZona).
    private void exigirZona(Profesional pro, Vivienda vivienda) {
        if (!SolicitudService.estaEnZona(pro, vivienda)) {
            LOG.warning("CU-14: profesional id " + pro.getIdUsuario() + " fuera de zona para la vivienda id "
                + vivienda.getIdVivienda());
            throw new ValidationException("Esta avería no está en tu zona de cobertura. Su código postal tiene "
                + "que empezar por los mismos " + SolicitudService.LONGITUD_PREFIJO_ZONA
                + " dígitos que tu código postal base.");
        }
    }

    private Presupuesto construirPresupuestoEmitido(PresupuestoDTO dto, Profesional pro, CategoriaServicio categoria,
                                                   int idSolicitud) {
        Presupuesto p = construir(dto, pro, categoria);
        p.setIdSolicitud(idSolicitud);
        p.setIdProfesional(pro.getIdUsuario());
        p.setEstado(EstadoPresupuesto.EMITIDO);
        p.setFechaCaducidad(LocalDateTime.now().plusHours(HORAS_VALIDEZ));
        return p;
    }

    private void persistirEmisionTransaccional(Presupuesto p, Profesional pro, int idSolicitud) {
        Connection c = TransaccionUtil.abrir();
        try {
            // Se vuelve a leer con bloqueo por si otro proceso cambió la solicitud.
            SolicitudAveria bloqueada = solicitudDAO.buscarPorIdParaActualizar(idSolicitud, c)
                .orElseThrow(() -> new EntityNotFoundException("La solicitud ya no está disponible."));
            exigirSolicitudPresupuestable(bloqueada);
            // Con la solicitud bloqueada, dos envíos a la vez del mismo profesional no pueden colarse los dos.
            if (presupuestoDAO.existeActivoDeProfesional(bloqueada.getIdSolicitud(), pro.getIdUsuario(), c)) {
                throw new ValidationException("Ya tienes un presupuesto activo para esta solicitud.");
            }
            presupuestoDAO.insertar(p, c);
            if (bloqueada.getEstado() == EstadoSolicitud.SOLICITUD_ABIERTA) {
                bloqueada.transicionarEstado(EstadoSolicitud.PRESUPUESTADA);
                solicitudDAO.actualizarEstado(bloqueada.getIdSolicitud(), bloqueada.getEstado(), c);
            }
            notificacionService.notificar(bloqueada.getIdCliente(), "Nuevo presupuesto recibido",
                "Has recibido un presupuesto de " + p.getImporteTotal() + " EUR para \"" + bloqueada.getTitulo()
                    + "\". Es válido durante 72 horas.", c);
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
    }

    // Cálculo en vivo para el formulario (RN-03). No guarda nada.
    public Presupuesto calcularVistaPrevia(BigDecimal horas, BigDecimal tarifa, BigDecimal materiales,
                                           int idCategoria) {
        Rbac.exigirRol(RolUsuario.PROFESIONAL);
        BigDecimal mat = materiales == null ? BigDecimal.ZERO : materiales;
        Validador.exigirDatosPresupuesto(horas, tarifa, mat);
        CategoriaServicio categoria = buscarCategoria(idCategoria);
        Presupuesto p = new Presupuesto();
        p.setHorasEstimadas(horas);
        p.setTarifaHoraAplicada(tarifa);
        p.setCosteMateriales(mat);
        p.calcularTotales(categoria.getPorcentajeComision());
        return p;
    }

    // RF-06: comparador del cliente. Antes marca como CADUCADO lo que haya pasado de 72 h (RN-05).
    public List<PresupuestoConProfesionalDTO> compararPresupuestos(int idSolicitud) {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        SolicitudAveria s = solicitudDAO.buscarPorId(idSolicitud)
            .orElseThrow(() -> new EntityNotFoundException("La solicitud ya no está disponible."));
        Rbac.exigirPropietario(cliente, s.getIdCliente());
        caducarVencidos();
        return presupuestoDAO.listarPorSolicitudConProfesional(idSolicitud);
    }

    // Uso interno (sin Rbac): lo llaman compararPresupuestos y la tarea programada de PenalizacionService.
    // RN-05: marca CADUCADO lo que pasó de 72 h y devuelve a SOLICITUD_ABIERTA las solicitudes
    // PRESUPUESTADA que se han quedado sin ningún presupuesto EMITIDO ni ACEPTADO.
    // Devuelve cuántos presupuestos han caducado ahora.
    int caducarVencidos() {
        int caducados = presupuestoDAO.marcarCaducados();
        for (SolicitudAveria s : solicitudDAO.listarPresupuestadasSinPresupuestoVigente()) {
            try {
                reabrirSiSinPresupuestos(s.getIdSolicitud());
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "RN-05: no se pudo reabrir la solicitud id " + s.getIdSolicitud());
            }
        }
        return caducados;
    }

    // Se vuelve a comprobar con la solicitud bloqueada: entre la consulta y aquí pudo llegar otro presupuesto.
    private void reabrirSiSinPresupuestos(int idSolicitud) {
        boolean reabierta = false;
        Connection c = TransaccionUtil.abrir();
        try {
            SolicitudAveria s = solicitudDAO.buscarPorIdParaActualizar(idSolicitud, c).orElse(null);
            if (s != null && s.getEstado() == EstadoSolicitud.PRESUPUESTADA
                && presupuestoDAO.contarVigentesPorSolicitud(idSolicitud, c) == 0) {
                s.transicionarEstado(EstadoSolicitud.SOLICITUD_ABIERTA);
                solicitudDAO.actualizarEstado(idSolicitud, EstadoSolicitud.SOLICITUD_ABIERTA, c);
                notificacionService.notificar(s.getIdCliente(), "Presupuestos caducados",
                    "Los presupuestos de \"" + s.getTitulo() + "\" han caducado (72 h). La solicitud vuelve a "
                        + "estar abierta para recibir nuevos presupuestos.", c);
                reabierta = true;
            }
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
        if (reabierta) {
            LOG.info("RN-05: solicitud id " + idSolicitud + " vuelve a SOLICITUD_ABIERTA");
        }
    }

    public List<Presupuesto> misPresupuestos() {
        Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL);
        return presupuestoDAO.listarPorProfesional(u.getIdUsuario());
    }

    // FA-01 del CU-14. Si el asistente no está, AIServiceUnavailableException sube y el controlador
    // deja seguir en modo manual con las notas intactas. AsistenteService guarda la auditoría (RF-27).
    public String redactarConAsistente(String notas) {
        Rbac.exigirRol(RolUsuario.PROFESIONAL);
        Validador.exigirNoVacio("notas", notas);
        return asistenteService.redactarPresupuesto(notas);
    }

    // RF-27: el profesional dice si le sirvió el texto redactado por el asistente.
    public void valorarRedaccion(boolean aceptada) {
        asistenteService.registrarDecision(com.localrepair.enums.TipoOperacionIA.REDACCION_PRESUPUESTO, aceptada);
    }

    private Presupuesto construir(PresupuestoDTO dto, Profesional pro, CategoriaServicio categoria) {
        BigDecimal tarifa = dto.tarifaHora() == null ? pro.getTarifaHoraBase() : dto.tarifaHora();
        BigDecimal materiales = dto.costeMateriales() == null ? BigDecimal.ZERO : dto.costeMateriales();
        Validador.exigirDatosPresupuesto(dto.horasEstimadas(), tarifa, materiales);
        Presupuesto p = new Presupuesto();
        p.setHorasEstimadas(dto.horasEstimadas());
        p.setTarifaHoraAplicada(tarifa);
        p.setCosteMateriales(materiales);
        p.setDescripcion(dto.descripcion());
        p.calcularTotales(categoria.getPorcentajeComision());
        return p;
    }

    // CU-14 E-02: una cuenta congelada o bloqueada no emite presupuestos (RN-04).
    private void exigirCuentaActiva(Profesional pro) {
        if (pro.getEstadoCuenta() != EstadoCuenta.ACTIVO) {
            throw new AccountFrozenException(TextosEnum.avisoCuentaNoActiva(pro.getEstadoCuenta(),
                "no puedes emitir presupuestos"));
        }
    }

    // RN-01: si la categoría exige licencia, hace falta una acreditación VALIDADO.
    private void exigirAcreditacion(Profesional pro, CategoriaServicio categoria) {
        if (categoria.isRequiereLicencia()
            && !profesionalDAO.estaAcreditadoEnCategoria(pro.getIdUsuario(), categoria.getIdCategoria())) {
            LOG.warning("RN-01: profesional id " + pro.getIdUsuario() + " sin acreditación en categoría "
                + categoria.getIdCategoria());
            throw new UnaccreditedProfessionalException(
                "Acceso denegado: Requiere acreditación validada para esta categoría");
        }
    }

    private void exigirSolicitudPresupuestable(SolicitudAveria s) {
        if (s.getEstado() != EstadoSolicitud.SOLICITUD_ABIERTA && s.getEstado() != EstadoSolicitud.PRESUPUESTADA) {
            throw new InvalidStateTransitionException(
                "La solicitud ya no admite presupuestos (estado " + TextosEnum.solicitud(s.getEstado()) + ").");
        }
    }

    private Profesional buscarProfesional(int idProfesional) {
        return profesionalDAO.buscarPorId(idProfesional)
            .orElseThrow(() -> new EntityNotFoundException("No se encontró el perfil profesional."));
    }

    private CategoriaServicio buscarCategoria(int idCategoria) {
        return categoriaDAO.buscarPorId(idCategoria)
            .orElseThrow(() -> new EntityNotFoundException("La categoría ya no está disponible."));
    }
}
