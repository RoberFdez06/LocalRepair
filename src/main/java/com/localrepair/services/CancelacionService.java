package com.localrepair.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.FranjaDTO;
import com.localrepair.enums.EstadoCita;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.AgendaConflictException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.InvalidStateTransitionException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.Cancelacion;
import com.localrepair.models.Cita;
import com.localrepair.models.Pago;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.Reprogramacion;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.repository.CancelacionDAO;
import com.localrepair.repository.CitaDAO;
import com.localrepair.repository.PagoDAO;
import com.localrepair.repository.PresupuestoDAO;
import com.localrepair.repository.ProfesionalDAO;
import com.localrepair.repository.ReprogramacionDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.jdbc.CancelacionDAOJdbc;
import com.localrepair.repository.jdbc.CitaDAOJdbc;
import com.localrepair.repository.jdbc.PagoDAOJdbc;
import com.localrepair.repository.jdbc.PresupuestoDAOJdbc;
import com.localrepair.repository.jdbc.ProfesionalDAOJdbc;
import com.localrepair.repository.jdbc.ReprogramacionDAOJdbc;
import com.localrepair.repository.jdbc.SolicitudDAOJdbc;
import com.localrepair.security.Rbac;
import com.localrepair.util.TextosEnum;
import com.localrepair.util.Validador;

// Cancelaciones y reprogramaciones (RF-10, RF-18, CU-11) con la política RN-07 de retención escalonada:
// cliente con más de 48 h 0 %, entre 24 y 48 h 10 %, con menos de 24 h 30 % del importe total.
// El profesional no genera retención; si su cancelación es injustificada, cuenta para RN-04.
public class CancelacionService {

    private static final Logger LOG = LoggerConfig.getLogger(CancelacionService.class);
    private static final int MAX_MOTIVO = 255;
    private static final BigDecimal HORAS_SIN_RETENCION = new BigDecimal("48");
    private static final BigDecimal HORAS_RETENCION_BAJA = new BigDecimal("24");
    private static final BigDecimal RETENCION_BAJA = new BigDecimal("10");
    private static final BigDecimal RETENCION_ALTA = new BigDecimal("30");
    private static final BigDecimal HORAS_MAXIMAS_GUARDADAS = new BigDecimal("99999.99");
    private static final long HORAS_MINIMAS_REPROGRAMAR = 24;
    // Veces que se puede mover una misma cita. Decisión de Roberto del 02/12/2026.
    public static final int MAX_REPROGRAMACIONES = 2;

    private static final Set<EstadoSolicitud> SIN_CITA = EnumSet.of(
        EstadoSolicitud.SOLICITUD_ABIERTA, EstadoSolicitud.PRESUPUESTADA);
    private static final Set<EstadoSolicitud> CON_CITA_SIN_EMPEZAR = EnumSet.of(
        EstadoSolicitud.CITA_CONFIRMADA, EstadoSolicitud.EN_CAMINO);
    private static final Set<EstadoSolicitud> CANCELABLES_POR_PROFESIONAL = EnumSet.of(
        EstadoSolicitud.CITA_CONFIRMADA, EstadoSolicitud.EN_CAMINO,
        EstadoSolicitud.EN_PROCESO, EstadoSolicitud.PENDIENTE_REPUESTO);

    private final SolicitudDAO solicitudDAO;
    private final PresupuestoDAO presupuestoDAO;
    private final CitaDAO citaDAO;
    private final PagoDAO pagoDAO;
    private final CancelacionDAO cancelacionDAO;
    private final ProfesionalDAO profesionalDAO;
    private final PenalizacionService penalizacionService;
    private final NotificacionService notificacionService;
    private final ReprogramacionDAO reprogramacionDAO;

    public CancelacionService() {
        this(new SolicitudDAOJdbc(), new PresupuestoDAOJdbc(), new CitaDAOJdbc(), new PagoDAOJdbc(),
            new CancelacionDAOJdbc(), new ProfesionalDAOJdbc(), new PenalizacionService(), new NotificacionService(),
            new ReprogramacionDAOJdbc());
    }

    public CancelacionService(SolicitudDAO solicitudDAO, PresupuestoDAO presupuestoDAO, CitaDAO citaDAO,
                              PagoDAO pagoDAO, CancelacionDAO cancelacionDAO, ProfesionalDAO profesionalDAO,
                              PenalizacionService penalizacionService, NotificacionService notificacionService,
                              ReprogramacionDAO reprogramacionDAO) {
        this.solicitudDAO = solicitudDAO;
        this.presupuestoDAO = presupuestoDAO;
        this.citaDAO = citaDAO;
        this.pagoDAO = pagoDAO;
        this.cancelacionDAO = cancelacionDAO;
        this.profesionalDAO = profesionalDAO;
        this.penalizacionService = penalizacionService;
        this.notificacionService = notificacionService;
        this.reprogramacionDAO = reprogramacionDAO;
    }

    // RF-10. Devuelve la cancelación guardada (con el porcentaje y el importe retenido).
    public Cancelacion cancelarComoCliente(int idSolicitud, String motivo) {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        Validador.exigirTexto("motivo", motivo, MAX_MOTIVO);
        Cancelacion cancelacion = nuevaCancelacion(idSolicitud, cliente, RolUsuario.CLIENTE, false, motivo);
        Connection c = TransaccionUtil.abrir();
        try {
            SolicitudAveria s = bloquearSolicitud(idSolicitud, c);
            Rbac.exigirPropietario(cliente, s.getIdCliente());
            if (SIN_CITA.contains(s.getEstado())) {
                // Aún no hay cita: se cancela sin retención y se rechazan los presupuestos pendientes.
                presupuestoDAO.rechazarOtros(idSolicitud, 0, c);
            } else if (CON_CITA_SIN_EMPEZAR.contains(s.getEstado())) {
                aplicarCancelacionConCita(s, cancelacion, c);
            } else {
                throw new InvalidStateTransitionException("No se puede cancelar una obra en estado "
                    + TextosEnum.solicitud(s.getEstado()) + ". Si hay un problema, abre una disputa.");
            }
            s.transicionarEstado(EstadoSolicitud.CANCELADO_CLIENTE);
            solicitudDAO.actualizarEstado(idSolicitud, EstadoSolicitud.CANCELADO_CLIENTE, c);
            cancelacionDAO.insertar(cancelacion, c);
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
        LOG.info("Cancelación del cliente: solicitud id " + idSolicitud + ", retención "
            + cancelacion.getPorcentajeRetencion() + " %");
        return cancelacion;
    }

    // RF-18. El motivo es obligatorio y la justificación se guarda tal como la declara el profesional;
    // el administrador puede corregirla después (PenalizacionService.revisarCancelacion).
    // Si no es justificada suma al contador de RN-04 y se evalúa la congelación tras el commit.
    public Cancelacion cancelarComoProfesional(int idSolicitud, String motivo, boolean justificada) {
        Usuario pro = Rbac.exigirRol(RolUsuario.PROFESIONAL);
        Validador.exigirTexto("motivo", motivo, MAX_MOTIVO);
        Cancelacion cancelacion = nuevaCancelacion(idSolicitud, pro, RolUsuario.PROFESIONAL, justificada, motivo);
        Connection c = TransaccionUtil.abrir();
        try {
            SolicitudAveria s = bloquearSolicitud(idSolicitud, c);
            Presupuesto p = aceptadoDe(idSolicitud, c);
            exigirProfesionalAsignado(pro, p);
            if (!CANCELABLES_POR_PROFESIONAL.contains(s.getEstado())) {
                throw new InvalidStateTransitionException(
                    "No se puede cancelar una obra en estado " + TextosEnum.solicitud(s.getEstado()) + ".");
            }
            Optional<Cita> cita = citaDAO.buscarPorPresupuesto(p.getIdPresupuesto(), c);
            cita.ifPresent(ci -> cancelacion.setHorasAntelacion(horasHasta(ci)));
            cita.ifPresent(ci -> citaDAO.actualizarEstado(ci.getIdCita(), EstadoCita.CANCELADA, c));
            // El profesional cancela: el cliente recupera todo lo pagado y el técnico devuelve el adelanto.
            Optional<Pago> reembolsado = reembolsarSiRetenido(p.getIdPresupuesto(), BigDecimal.ZERO, c);
            s.transicionarEstado(EstadoSolicitud.CANCELADO_PRO);
            solicitudDAO.actualizarEstado(idSolicitud, EstadoSolicitud.CANCELADO_PRO, c);
            cancelacionDAO.insertar(cancelacion, c);
            if (!justificada) {
                profesionalDAO.incrementarCancelaciones(pro.getIdUsuario(), c);
            }
            String aviso = "La obra \"" + s.getTitulo() + "\" ha sido cancelada por el profesional.";
            if (reembolsado.isPresent()) {
                aviso += " Se te devuelven " + TextosEnum.euros(reembolsado.get().getImporteBruto()) + ".";
                String devolver = PagoService.textoDevolverAdelanto(reembolsado.get());
                if (!devolver.isEmpty()) {
                    notificacionService.notificar(pro.getIdUsuario(), "Devolución del adelanto",
                        "Has cancelado \"" + s.getTitulo() + "\" y al cliente se le devuelve todo." + devolver, c);
                }
            }
            notificacionService.notificar(s.getIdCliente(), "El profesional ha cancelado la cita", aviso, c);
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
        LOG.info("Cancelación del profesional id " + pro.getIdUsuario() + ": solicitud id " + idSolicitud
            + ", justificada " + justificada);
        if (!justificada) {
            revisarPenalizacion(pro.getIdUsuario());
        }
        return cancelacion;
    }

    // CU-11 sin causa justificada.
    public Cita reprogramarCita(int idSolicitud, LocalDate nuevaFecha, LocalTime nuevoInicio, LocalTime nuevoFin) {
        return reprogramarCita(idSolicitud, nuevaFecha, nuevoInicio, nuevoFin, null, false);
    }

    // CU-11. Gratis si faltan más de 24 h para la cita actual. Con menos hay que cancelar (RN-07), salvo que el
    // técnico dé una causa justificada con su motivo (RF-18). Esa causa queda apuntada para el administrador.
    // Una misma cita se puede mover como mucho MAX_REPROGRAMACIONES veces. El cliente no da causa: se ignora.
    public Cita reprogramarCita(int idSolicitud, LocalDate nuevaFecha, LocalTime nuevoInicio, LocalTime nuevoFin,
                                String motivo, boolean justificada) {
        Usuario u = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL);
        FranjaHoraria.validar(nuevaFecha, nuevoInicio, nuevoFin);
        boolean conCausa = justificada && u.getRol() == RolUsuario.PROFESIONAL;
        if (conCausa) {
            Validador.exigirTexto("motivo", motivo, MAX_MOTIVO);
        }
        Cita cita;
        boolean urgente;
        Connection c = TransaccionUtil.abrir();
        try {
            SolicitudAveria s = bloquearSolicitud(idSolicitud, c);
            Presupuesto p = aceptadoDe(idSolicitud, c);
            if (u.getRol() == RolUsuario.CLIENTE) {
                Rbac.exigirPropietario(u, s.getIdCliente());
            } else {
                exigirProfesionalAsignado(u, p);
            }
            if (s.getEstado() != EstadoSolicitud.CITA_CONFIRMADA) {
                throw new InvalidStateTransitionException(
                    "Solo se puede reprogramar una cita confirmada (estado actual "
                        + TextosEnum.solicitud(s.getEstado()) + ").");
            }
            cita = citaDAO.buscarPorPresupuesto(p.getIdPresupuesto(), c)
                .orElseThrow(() -> new EntityNotFoundException("La cita ya no está disponible."));
            BigDecimal horas = horasHasta(cita);
            urgente = horas.compareTo(BigDecimal.valueOf(HORAS_MINIMAS_REPROGRAMAR)) < 0;
            if (urgente && !conCausa) {
                throw new ValidationException(u.getRol() == RolUsuario.PROFESIONAL
                    ? "Faltan menos de 24 h para la cita. Solo puedes cambiarla con una causa justificada, "
                        + "como una avería del vehículo o fuerza mayor. Márcala y escribe el motivo."
                    : "Faltan menos de 24 h para la cita: no se puede reprogramar, tienes que cancelarla.");
            }
            if (reprogramacionDAO.contarPorCita(cita.getIdCita(), c) >= MAX_REPROGRAMACIONES) {
                throw new ValidationException("Esta cita ya se ha cambiado de fecha " + MAX_REPROGRAMACIONES
                    + " veces y no se puede cambiar más. Si no se puede hacer ese día, hay que cancelarla.");
            }
            // RN-02: la nueva franja no puede chocar con otra cita del profesional (sin contar esta).
            if (citaDAO.existeSolapamientoExcluyendo(p.getIdProfesional(), nuevaFecha, nuevoInicio, nuevoFin,
                cita.getIdCita(), c)) {
                throw new AgendaConflictException(
                    "La franja horaria seleccionada ya no está disponible. Por favor, elija otro horario.");
            }
            reprogramacionDAO.insertar(nuevaReprogramacion(cita, s, u, urgente && conCausa,
                conCausa ? motivo.trim() : null, horas), c);
            citaDAO.actualizarFechaHora(cita.getIdCita(), nuevaFecha, nuevoInicio, nuevoFin, c);
            cita.setFechaIntervencion(nuevaFecha);
            cita.setHoraInicio(nuevoInicio);
            cita.setHoraFin(nuevoFin);
            int otraParte = u.getRol() == RolUsuario.CLIENTE ? p.getIdProfesional() : s.getIdCliente();
            String aviso = "La cita de \"" + s.getTitulo() + "\" pasa al " + TextosEnum.fecha(nuevaFecha) + " de "
                + TextosEnum.hora(nuevoInicio) + " a " + TextosEnum.hora(nuevoFin) + ".";
            if (urgente && conCausa) {
                aviso += " El técnico la ha cambiado con menos de 24 h por esta causa: " + motivo.trim();
            }
            notificacionService.notificar(otraParte, "Cita reprogramada", aviso, c);
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
        LOG.info("Cita reprogramada: solicitud id " + idSolicitud + (urgente ? ", urgente con causa justificada" : ""));
        return cita;
    }

    // Franjas para mover una cita en ese día. Cada franja dura lo mismo que la cita, así lo que se ve libre es
    // lo que el servicio deja guardar. La propia cita no cuenta como ocupada.
    public List<FranjaDTO> franjasParaReprogramar(int idSolicitud, LocalDate fecha) {
        Usuario u = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL);
        if (fecha == null) {
            throw new ValidationException("Indica una fecha.", List.of("fecha"));
        }
        SolicitudAveria s = solicitudDAO.buscarPorId(idSolicitud)
            .orElseThrow(() -> new EntityNotFoundException("La solicitud ya no está disponible."));
        Presupuesto p = presupuestoDAO.buscarAceptadoPorSolicitud(idSolicitud)
            .orElseThrow(() -> new EntityNotFoundException("La solicitud no tiene un presupuesto aceptado."));
        if (u.getRol() == RolUsuario.CLIENTE) {
            Rbac.exigirPropietario(u, s.getIdCliente());
        } else {
            exigirProfesionalAsignado(u, p);
        }
        Cita cita = citaDAO.buscarPorPresupuesto(p.getIdPresupuesto())
            .orElseThrow(() -> new EntityNotFoundException("La cita ya no está disponible."));
        Duration duracion = Duration.between(cita.getHoraInicio(), cita.getHoraFin());
        List<Cita> otras = citaDAO.listarPorProfesional(p.getIdProfesional(), fecha).stream()
            .filter(o -> o.getIdCita() != cita.getIdCita() && o.getEstado() != EstadoCita.CANCELADA)
            .toList();
        LocalDateTime ahora = LocalDateTime.now();
        List<FranjaDTO> franjas = new ArrayList<>();
        for (LocalTime h = FranjaHoraria.INICIO_JORNADA; !h.plus(duracion).isAfter(FranjaHoraria.FIN_JORNADA)
            && !h.isBefore(FranjaHoraria.INICIO_JORNADA); h = h.plusHours(1)) {
            LocalTime fin = h.plus(duracion);
            boolean pasada = !fecha.atTime(h).isAfter(ahora);
            LocalTime ini = h;
            boolean choca = otras.stream().anyMatch(o -> ini.isBefore(o.getHoraFin()) && o.getHoraInicio().isBefore(fin));
            franjas.add(new FranjaDTO(h, fin, !pasada && !choca));
        }
        return franjas;
    }

    private Reprogramacion nuevaReprogramacion(Cita cita, SolicitudAveria s, Usuario u, boolean justificada,
                                               String motivo, BigDecimal horas) {
        Reprogramacion r = new Reprogramacion();
        r.setIdCita(cita.getIdCita());
        r.setIdSolicitud(s.getIdSolicitud());
        r.setIdUsuario(u.getIdUsuario());
        r.setRolReprograma(u.getRol());
        r.setJustificada(justificada);
        r.setMotivo(motivo);
        r.setHorasAntelacion(horas);
        r.setFechaAnterior(cita.getFechaIntervencion());
        r.setHoraInicioAnterior(cita.getHoraInicio());
        return r;
    }

    // Para el expediente del administrador: cambios urgentes del técnico con causa justificada.
    public List<Reprogramacion> listarReprogramacionesJustificadas(int idProfesional) {
        Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        return reprogramacionDAO.listarJustificadasDeProfesional(idProfesional, 50);
    }

    // RN-07: porcentaje retenido al cliente según las horas que faltan para la cita.
    static BigDecimal porcentajeRetencion(BigDecimal horasAntelacion) {
        if (horasAntelacion.compareTo(HORAS_SIN_RETENCION) > 0) {
            return BigDecimal.ZERO;
        }
        if (horasAntelacion.compareTo(HORAS_RETENCION_BAJA) >= 0) {
            return RETENCION_BAJA;
        }
        return RETENCION_ALTA;
    }

    // Cita confirmada o profesional en camino: retención escalonada, cita cancelada y reembolso del pago.
    private void aplicarCancelacionConCita(SolicitudAveria s, Cancelacion cancelacion, Connection c) {
        Presupuesto p = aceptadoDe(s.getIdSolicitud(), c);
        Cita cita = citaDAO.buscarPorPresupuesto(p.getIdPresupuesto(), c)
            .orElseThrow(() -> new EntityNotFoundException("La cita ya no está disponible."));
        BigDecimal horas = horasHasta(cita);
        BigDecimal porcentaje = porcentajeRetencion(horas);
        cancelacion.setHorasAntelacion(horas);
        cancelacion.setPorcentajeRetencion(porcentaje);
        cancelacion.setImporteRetenido(p.getImporteTotal().multiply(porcentaje)
            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
        citaDAO.actualizarEstado(cita.getIdCita(), EstadoCita.CANCELADA, c);
        reembolsarSiRetenido(p.getIdPresupuesto(), cancelacion.getImporteRetenido(), c);
        notificacionService.notificar(p.getIdProfesional(), "El cliente ha cancelado la cita",
            "La cita del " + TextosEnum.fecha(cita.getFechaIntervencion()) + " para \"" + s.getTitulo()
                + "\" ha sido cancelada. Retención aplicada: " + porcentaje.toPlainString() + " %.", c);
    }

    // RN-07: si el cliente ya pagó, se le devuelve el importe bruto menos la retención (0 = reembolso total).
    // La parte retenida queda anotada en cancelaciones.importe_retenido.
    // Devuelve el pago reembolsado, o vacío si no había pago retenido.
    private Optional<Pago> reembolsarSiRetenido(int idPresupuesto, BigDecimal retencion, Connection c) {
        Optional<Pago> pago = pagoDAO.buscarPorPresupuesto(idPresupuesto, c);
        if (pago.isPresent() && pago.get().getEstado() == EstadoPago.RETENIDO) {
            BigDecimal devuelto = pago.get().getImporteBruto().subtract(retencion).max(BigDecimal.ZERO);
            pagoDAO.reembolsar(pago.get().getIdPago(), devuelto, c);
            return pago;
        }
        return Optional.empty();
    }

    private BigDecimal horasHasta(Cita cita) {
        long minutos = Duration.between(ZonedDateTime.now(),
            cita.getFechaIntervencion().atTime(cita.getHoraInicio()).atZone(ZoneId.systemDefault())).toMinutes();
        BigDecimal horas = BigDecimal.valueOf(minutos).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        return horas.min(HORAS_MAXIMAS_GUARDADAS);
    }

    private Cancelacion nuevaCancelacion(int idSolicitud, Usuario u, RolUsuario rol, boolean justificada,
                                         String motivo) {
        Cancelacion cancelacion = new Cancelacion();
        cancelacion.setIdSolicitud(idSolicitud);
        cancelacion.setIdUsuario(u.getIdUsuario());
        cancelacion.setRolCancela(rol);
        cancelacion.setJustificada(justificada);
        cancelacion.setMotivo(motivo.trim());
        cancelacion.setPorcentajeRetencion(BigDecimal.ZERO);
        cancelacion.setImporteRetenido(BigDecimal.ZERO);
        return cancelacion;
    }

    private void exigirProfesionalAsignado(Usuario pro, Presupuesto p) {
        if (p.getIdProfesional() != pro.getIdUsuario()) {
            throw new AccessDeniedException("Solo el profesional asignado puede hacer esta operación.");
        }
    }

    private SolicitudAveria bloquearSolicitud(int idSolicitud, Connection c) {
        return solicitudDAO.buscarPorIdParaActualizar(idSolicitud, c)
            .orElseThrow(() -> new EntityNotFoundException("La solicitud ya no está disponible."));
    }

    private Presupuesto aceptadoDe(int idSolicitud, Connection c) {
        return presupuestoDAO.buscarAceptadoPorSolicitud(idSolicitud, c)
            .orElseThrow(() -> new EntityNotFoundException("La solicitud no tiene un presupuesto aceptado."));
    }

    private void revisarPenalizacion(int idProfesional) {
        try {
            penalizacionService.evaluarPenalizacionAutomatica(idProfesional);
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "No se pudo evaluar RN-04 para el profesional id " + idProfesional);
        }
    }
}
