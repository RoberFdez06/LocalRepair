package com.localrepair.services;

import java.sql.Connection;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.FranjaDTO;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccountFrozenException;
import com.localrepair.exceptions.AgendaConflictException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.InvalidStateTransitionException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.Cita;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.Profesional;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.repository.CitaDAO;
import com.localrepair.repository.PresupuestoDAO;
import com.localrepair.repository.ProfesionalDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.jdbc.CitaDAOJdbc;
import com.localrepair.repository.jdbc.PresupuestoDAOJdbc;
import com.localrepair.repository.jdbc.ProfesionalDAOJdbc;
import com.localrepair.repository.jdbc.SolicitudDAOJdbc;
import com.localrepair.security.Rbac;

// Agenda y reserva de citas (CU-07, RF-07, RF-15, RF-16). Aplica RN-02 (sin solapamientos).
public class AgendaService {

    private static final Logger LOG = LoggerConfig.getLogger(AgendaService.class);
    private static final LocalTime INICIO_JORNADA = LocalTime.of(8, 0);
    private static final LocalTime FIN_JORNADA = LocalTime.of(20, 0);
    private static final long DURACION_MIN_HORAS = 1;
    private static final long DURACION_MAX_HORAS = 8;
    private static final String MENSAJE_CONFLICTO =
        "La franja horaria seleccionada ya no está disponible. Por favor, elija otro horario.";

    private final CitaDAO citaDAO;
    private final PresupuestoDAO presupuestoDAO;
    private final SolicitudDAO solicitudDAO;
    private final ProfesionalDAO profesionalDAO;
    private final NotificacionService notificacionService;

    public AgendaService() {
        this(new CitaDAOJdbc(), new PresupuestoDAOJdbc(), new SolicitudDAOJdbc(), new ProfesionalDAOJdbc(),
            new NotificacionService());
    }

    public AgendaService(CitaDAO citaDAO, PresupuestoDAO presupuestoDAO, SolicitudDAO solicitudDAO,
                         ProfesionalDAO profesionalDAO, NotificacionService notificacionService) {
        this.citaDAO = citaDAO;
        this.presupuestoDAO = presupuestoDAO;
        this.solicitudDAO = solicitudDAO;
        this.profesionalDAO = profesionalDAO;
        this.notificacionService = notificacionService;
    }

    // CU-07: acepta el presupuesto y bloquea la franja del profesional en una sola transacción.
    // Orden de bloqueo: solicitud, presupuesto y citas del profesional (el mismo en todos los servicios).
    public Cita reservarCita(int idPresupuesto, LocalDate fecha, LocalTime inicio, LocalTime fin) {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        validarFranja(fecha, inicio, fin);
        Presupuesto previo = comprobarVigenciaPresupuesto(idPresupuesto);
        Cita cita = ejecutarReservaTransaccional(cliente, previo, idPresupuesto, fecha, inicio, fin);
        LOG.info("Cita reservada: id " + cita.getIdCita() + ", solicitud " + previo.getIdSolicitud());
        return cita;
    }

    private Presupuesto comprobarVigenciaPresupuesto(int idPresupuesto) {
        Presupuesto previo = presupuestoDAO.buscarPorId(idPresupuesto)
            .orElseThrow(() -> new EntityNotFoundException("El presupuesto ya no está disponible."));
        // E-02 (RN-05): se marca como CADUCADO fuera de la transacción de la reserva.
        if (previo.getEstado() == EstadoPresupuesto.EMITIDO && previo.estaCaducado()) {
            presupuestoDAO.actualizarEstado(idPresupuesto, EstadoPresupuesto.CADUCADO);
            throw new ValidationException("El presupuesto ha caducado (72 h)");
        }
        return previo;
    }

    private Cita ejecutarReservaTransaccional(Usuario cliente, Presupuesto previo, int idPresupuesto,
                                             LocalDate fecha, LocalTime inicio, LocalTime fin) {
        Cita cita;
        Connection c = TransaccionUtil.abrir();
        try {
            SolicitudAveria solicitud = solicitudDAO.buscarPorIdParaActualizar(previo.getIdSolicitud(), c)
                .orElseThrow(() -> new EntityNotFoundException("La solicitud ya no está disponible."));
            Rbac.exigirPropietario(cliente, solicitud.getIdCliente());

            Presupuesto p = presupuestoDAO.buscarPorIdParaActualizar(idPresupuesto, c)
                .orElseThrow(() -> new EntityNotFoundException("El presupuesto ya no está disponible."));
            if (p.getEstado() != EstadoPresupuesto.EMITIDO) {
                throw new InvalidStateTransitionException(
                    "El presupuesto ya no se puede aceptar (estado " + p.getEstado() + ").");
            }
            exigirProfesionalActivo(p.getIdProfesional());

            // RN-02: SELECT ... FOR UPDATE sobre las citas del profesional ese día.
            if (citaDAO.existeSolapamiento(p.getIdProfesional(), fecha, inicio, fin, c)) {
                throw new AgendaConflictException(MENSAJE_CONFLICTO);
            }

            solicitud.transicionarEstado(EstadoSolicitud.CITA_CONFIRMADA);
            presupuestoDAO.actualizarEstado(p.getIdPresupuesto(), EstadoPresupuesto.ACEPTADO, c);
            presupuestoDAO.rechazarOtros(solicitud.getIdSolicitud(), p.getIdPresupuesto(), c);

            cita = construirCita(p, cliente.getIdUsuario(), fecha, inicio, fin);
            citaDAO.guardarConTransaccion(cita, c);
            solicitudDAO.actualizarEstado(solicitud.getIdSolicitud(), solicitud.getEstado(), c);

            notificacionService.notificar(p.getIdProfesional(), "PRIORITARIA: nueva cita confirmada",
                "El cliente ha aceptado tu presupuesto para \"" + solicitud.getTitulo() + "\". Cita el "
                    + fecha + " de " + inicio + " a " + fin + ".", c);

            TransaccionUtil.commit(c);
            return cita;
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            if (e instanceof AgendaConflictException) {
                LOG.info("RN-02: franja ocupada al reservar el presupuesto id " + idPresupuesto);
            }
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
    }

    private static Cita construirCita(Presupuesto p, int idCliente, LocalDate fecha, LocalTime inicio, LocalTime fin) {
        Cita cita = new Cita();
        cita.setIdPresupuesto(p.getIdPresupuesto());
        cita.setIdProfesional(p.getIdProfesional());
        cita.setIdCliente(idCliente);
        cita.setFechaIntervencion(fecha);
        cita.setHoraInicio(inicio);
        cita.setHoraFin(fin);
        return cita;
    }

    // Tramos de 1 h entre las 08:00 y las 20:00. Ocupado si choca con una cita no cancelada o ya ha pasado.
    public List<FranjaDTO> franjasLibres(int idProfesional, LocalDate fecha) {
        Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL);
        if (fecha == null) {
            throw new ValidationException("Indica una fecha.", List.of("fecha"));
        }
        List<Cita> citas = citaDAO.listarPorProfesional(idProfesional, fecha);
        LocalDateTime ahora = LocalDateTime.now();
        List<FranjaDTO> franjas = new ArrayList<>();
        for (LocalTime h = INICIO_JORNADA; h.isBefore(FIN_JORNADA); h = h.plusHours(1)) {
            LocalTime finTramo = h.plusHours(1);
            boolean pasada = !fecha.atTime(h).isAfter(ahora);
            boolean libre = !pasada && !chocaCon(citas, h, finTramo);
            franjas.add(new FranjaDTO(h, finTramo, libre));
        }
        return franjas;
    }

    // RF-15: hoja de ruta del día, ordenada por hora.
    public List<Cita> miAgenda(LocalDate fecha) {
        Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL);
        LocalDate dia = fecha == null ? LocalDate.now() : fecha;
        return citaDAO.listarPorProfesional(u.getIdUsuario(), dia);
    }

    // Citas del profesional de todo un mes en una sola consulta.
    public List<Cita> miAgendaMes(java.time.YearMonth mes) {
        Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL);
        java.time.YearMonth m = mes == null ? java.time.YearMonth.now() : mes;
        return citaDAO.listarPorProfesionalEntre(u.getIdUsuario(), m.atDay(1), m.atEndOfMonth());
    }

    public List<Cita> misCitas() {
        Usuario u = Rbac.exigirRol(RolUsuario.CLIENTE);
        return citaDAO.listarPorCliente(u.getIdUsuario());
    }

    private void validarFranja(LocalDate fecha, LocalTime inicio, LocalTime fin) {
        if (fecha == null || inicio == null || fin == null) {
            throw new ValidationException("Indica la fecha, la hora de inicio y la hora de fin.");
        }
        if (!inicio.isBefore(fin)) {
            throw new ValidationException("La hora de inicio debe ser anterior a la hora de fin.");
        }
        if (inicio.isBefore(INICIO_JORNADA) || fin.isAfter(FIN_JORNADA)) {
            throw new ValidationException("La cita debe estar dentro de la jornada, de " + INICIO_JORNADA
                + " a " + FIN_JORNADA + ".");
        }
        long minutos = Duration.between(inicio, fin).toMinutes();
        if (minutos < DURACION_MIN_HORAS * 60 || minutos > DURACION_MAX_HORAS * 60) {
            throw new ValidationException("La cita debe durar entre " + DURACION_MIN_HORAS + " y "
                + DURACION_MAX_HORAS + " horas.");
        }
        if (!fecha.atTime(inicio).isAfter(LocalDateTime.now())) {
            throw new ValidationException("No se puede reservar una cita en una fecha u hora pasada.");
        }
    }

    // Un profesional congelado o bloqueado no acepta trabajos nuevos (RN-04, CU-23 E-01).
    private void exigirProfesionalActivo(int idProfesional) {
        Profesional pro = profesionalDAO.buscarPorId(idProfesional)
            .orElseThrow(() -> new EntityNotFoundException("El profesional ya no está disponible."));
        if (pro.getEstadoCuenta() != EstadoCuenta.ACTIVO) {
            throw new AccountFrozenException("El profesional no puede aceptar trabajos nuevos en este momento.");
        }
    }

    private boolean chocaCon(List<Cita> citas, LocalTime inicio, LocalTime fin) {
        for (Cita cita : citas) {
            if (inicio.isBefore(cita.getHoraFin()) && fin.isAfter(cita.getHoraInicio())) {
                return true;
            }
        }
        return false;
    }
}
