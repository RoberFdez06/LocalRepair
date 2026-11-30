package com.localrepair.services;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.EstadoCita;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.AccountFrozenException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.InvalidStateTransitionException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.Pago;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.Profesional;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.repository.CitaDAO;
import com.localrepair.repository.PagoDAO;
import com.localrepair.repository.PresupuestoDAO;
import com.localrepair.repository.ProfesionalDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.jdbc.CitaDAOJdbc;
import com.localrepair.repository.jdbc.PagoDAOJdbc;
import com.localrepair.repository.jdbc.PresupuestoDAOJdbc;
import com.localrepair.repository.jdbc.ProfesionalDAOJdbc;
import com.localrepair.repository.jdbc.SolicitudDAOJdbc;
import com.localrepair.security.Rbac;
import com.localrepair.util.TextosEnum;

// Máquina de estados de la obra (CU-16, RF-17). Las transiciones válidas están en EstadoSolicitud.puedeIrA.
// El profesional solo mueve la obra hacia delante o la pausa; PAGADO, cancelaciones y disputas van por otros servicios.
public class EstadoObraService {

    private static final Logger LOG = LoggerConfig.getLogger(EstadoObraService.class);
    private static final Set<EstadoSolicitud> ESTADOS_DEL_PROFESIONAL = EnumSet.of(
        EstadoSolicitud.EN_CAMINO, EstadoSolicitud.EN_PROCESO,
        EstadoSolicitud.PENDIENTE_REPUESTO, EstadoSolicitud.FINALIZADO);
    // Obras que un profesional congelado todavía puede llevar hasta FINALIZADO.
    private static final Set<EstadoSolicitud> OBRAS_EMPEZADAS = EnumSet.of(
        EstadoSolicitud.EN_CAMINO, EstadoSolicitud.EN_PROCESO, EstadoSolicitud.PENDIENTE_REPUESTO);

    private final SolicitudDAO solicitudDAO;
    private final PresupuestoDAO presupuestoDAO;
    private final CitaDAO citaDAO;
    private final ProfesionalDAO profesionalDAO;
    private final PagoDAO pagoDAO;
    private final NotificacionService notificacionService;

    public EstadoObraService() {
        this(new SolicitudDAOJdbc(), new PresupuestoDAOJdbc(), new CitaDAOJdbc(), new ProfesionalDAOJdbc(),
            new PagoDAOJdbc(), new NotificacionService());
    }

    public EstadoObraService(SolicitudDAO solicitudDAO, PresupuestoDAO presupuestoDAO, CitaDAO citaDAO,
                             ProfesionalDAO profesionalDAO, PagoDAO pagoDAO, NotificacionService notificacionService) {
        this.solicitudDAO = solicitudDAO;
        this.presupuestoDAO = presupuestoDAO;
        this.citaDAO = citaDAO;
        this.profesionalDAO = profesionalDAO;
        this.pagoDAO = pagoDAO;
        this.notificacionService = notificacionService;
    }

    public SolicitudAveria avanzarEstado(int idSolicitud, EstadoSolicitud nuevo) {
        Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL);
        if (nuevo == null) {
            throw new ValidationException("Indica el nuevo estado de la obra.");
        }
        if (!ESTADOS_DEL_PROFESIONAL.contains(nuevo)) {
            throw new InvalidStateTransitionException(
                "El profesional no puede pasar la obra a " + TextosEnum.solicitud(nuevo) + " desde aquí.");
        }
        // CU-23 E-01: una cuenta bloqueada no mueve ninguna obra.
        EstadoCuenta estadoCuenta = estadoCuentaNoBloqueada(u.getIdUsuario());

        SolicitudAveria s = null;
        Presupuesto aceptado = null;
        boolean faltaPago = false;
        Connection c = TransaccionUtil.abrir();
        try {
            s = solicitudDAO.buscarPorIdParaActualizar(idSolicitud, c)
                .orElseThrow(() -> new EntityNotFoundException("La obra ya no está disponible."));
            aceptado = presupuestoDAO.buscarAceptadoPorSolicitud(idSolicitud, c)
                .orElseThrow(() -> new AccessDeniedException("Esta obra no tiene un profesional asignado."));
            if (aceptado.getIdProfesional() != u.getIdUsuario()) {
                throw new AccessDeniedException("Solo el profesional asignado puede cambiar el estado de la obra.");
            }
            EstadoSolicitud anterior = s.getEstado();
            // CU-23 E-01 / RN-04: una cuenta congelada solo termina lo que ya empezó (no sale de CITA_CONFIRMADA).
            if (estadoCuenta == EstadoCuenta.CONGELADO_REVISION && !OBRAS_EMPEZADAS.contains(anterior)) {
                throw new AccountFrozenException("Tu cuenta está congelada en revisión. Un administrador revisará "
                    + "tu caso. Puedes terminar las obras ya empezadas, pero no iniciar nuevas.");
            }
            if (!anterior.puedeIrA(nuevo)) {
                throw new InvalidStateTransitionException("No se puede pasar de " + TextosEnum.solicitud(anterior)
                    + " a " + TextosEnum.solicitud(nuevo) + ".");
            }
            // Cambio v2: sin pago retenido no se empieza la obra, porque al empezar se envía el adelanto.
            Pago pago = null;
            if (nuevo == EstadoSolicitud.EN_PROCESO) {
                pago = pagoDAO.buscarPorPresupuesto(aceptado.getIdPresupuesto(), c).orElse(null);
                if (pago == null || pago.getEstado() != EstadoPago.RETENIDO) {
                    faltaPago = true;
                    throw new InvalidStateTransitionException("No puedes empezar la obra porque el cliente aún no "
                        + "ha pagado. Le hemos enviado un aviso para que pague.");
                }
            }
            s.transicionarEstado(nuevo);
            solicitudDAO.actualizarEstado(idSolicitud, nuevo, c);
            actualizarCita(aceptado.getIdPresupuesto(), nuevo, c);
            notificacionService.notificar(s.getIdCliente(), "Avance de tu reparación",
                "La obra \"" + s.getTitulo() + "\" ha pasado de " + TextosEnum.solicitud(anterior) + " a "
                    + TextosEnum.solicitud(nuevo) + ".", c);
            // El adelanto solo se envía la primera vez que empieza la obra, desde En camino.
            // Al reanudar tras una pausa no se envía, aunque una obra antigua no lo tuviera.
            if (pago != null && anterior == EstadoSolicitud.EN_CAMINO && !pago.tieneAdelanto()) {
                enviarAdelanto(s, aceptado.getIdProfesional(), pago, c);
            }
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            // El aviso va fuera de la transacción deshecha para que quede guardado.
            if (faltaPago) {
                avisarFaltaPago(s, aceptado.getIdProfesional());
            }
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
        LOG.info("Obra id " + idSolicitud + " pasa a " + nuevo);
        return s;
    }

    // Para el botón "Avanzar estado": lo que el profesional puede elegir desde el estado actual.
    public List<EstadoSolicitud> siguientesEstadosValidos(EstadoSolicitud actual) {
        Rbac.exigirRol(RolUsuario.PROFESIONAL);
        List<EstadoSolicitud> siguientes = new ArrayList<>();
        if (actual == null) {
            return siguientes;
        }
        for (EstadoSolicitud e : ESTADOS_DEL_PROFESIONAL) {
            if (actual.puedeIrA(e)) {
                siguientes.add(e);
            }
        }
        return siguientes;
    }

    // Obras con presupuesto aceptado del profesional que aún no están pagadas ni canceladas.
    public List<SolicitudAveria> misObrasActivas() {
        Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL);
        return solicitudDAO.listarPorEstadoYProfesional(u.getIdUsuario(), null);
    }

    // Pago de una obra del profesional en sesión, para ver en su obra si cobró el adelanto y cuánto queda.
    // Vacío si el cliente aún no ha pagado.
    public Optional<Pago> pagoDeMiObra(int idSolicitud) {
        Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL);
        Presupuesto aceptado = presupuestoDAO.buscarAceptadoPorSolicitud(idSolicitud)
            .orElseThrow(() -> new EntityNotFoundException("Esta obra no tiene un presupuesto aceptado."));
        if (aceptado.getIdProfesional() != u.getIdUsuario()) {
            throw new AccessDeniedException("Esta obra no es tuya.");
        }
        return pagoDAO.buscarPorPresupuesto(aceptado.getIdPresupuesto());
    }

    // Primera vez que la obra pasa a EN_PROCESO: la mitad del neto va al técnico y el resto sigue retenido.
    private void enviarAdelanto(SolicitudAveria s, int idProfesional, Pago pago, Connection c) {
        BigDecimal adelanto = pago.calcularAdelanto();
        if (!pagoDAO.registrarAdelanto(pago.getIdPago(), adelanto, c)) {
            return;
        }
        pago.setImporteAdelanto(adelanto);
        pago.setFechaAdelanto(LocalDateTime.now());
        notificacionService.notificar(idProfesional, "Adelanto recibido",
            "Has empezado \"" + s.getTitulo() + "\". Se te envía un adelanto de " + TextosEnum.euros(adelanto)
                + " para los materiales. Los otros " + TextosEnum.euros(pago.getSegundaParte())
                + " los recibes cuando el cliente dé su conformidad.", c);
        notificacionService.notificar(s.getIdCliente(), "Adelanto al técnico",
            "El técnico ha empezado \"" + s.getTitulo() + "\". Se le envía un adelanto de "
                + TextosEnum.euros(adelanto) + ", la mitad de su parte. El resto sigue retenido hasta que "
                + "confirmes el trabajo.", c);
        LOG.info("Adelanto enviado: pago id " + pago.getIdPago());
    }

    // Sin conexión de la transacción: cada aviso se guarda por su cuenta aunque el cambio se haya deshecho.
    private void avisarFaltaPago(SolicitudAveria s, int idProfesional) {
        try {
            notificacionService.notificar(s.getIdCliente(), "Falta tu pago",
                "El técnico quiere empezar la obra \"" + s.getTitulo() + "\", pero aún no has pagado. "
                    + "Ve a Mis solicitudes y pulsa Pagar ahora.");
            notificacionService.notificar(idProfesional, "Falta el pago del cliente",
                "No puedes empezar \"" + s.getTitulo() + "\" hasta que el cliente pague. Ya le hemos avisado.");
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "No se pudo avisar de la falta de pago de la obra id " + s.getIdSolicitud()
                + " (" + e.getClass().getSimpleName() + ")");
        }
    }

    private EstadoCuenta estadoCuentaNoBloqueada(int idProfesional) {
        Profesional pro = profesionalDAO.buscarPorId(idProfesional)
            .orElseThrow(() -> new EntityNotFoundException("No se encontró tu perfil profesional."));
        if (pro.getEstadoCuenta() == EstadoCuenta.BLOQUEADO) {
            throw new AccountFrozenException("Tu cuenta está bloqueada: no puedes actualizar obras.");
        }
        return pro.getEstadoCuenta();
    }

    // La cita acompaña a la obra: en ejecución al empezar y completada al terminar.
    private void actualizarCita(int idPresupuesto, EstadoSolicitud nuevo, Connection c) {
        EstadoCita estadoCita = switch (nuevo) {
            case EN_PROCESO -> EstadoCita.EN_EJECUCION;
            case FINALIZADO -> EstadoCita.COMPLETADA;
            default -> null;
        };
        if (estadoCita != null) {
            citaDAO.buscarPorPresupuesto(idPresupuesto, c)
                .ifPresent(cita -> citaDAO.actualizarEstado(cita.getIdCita(), estadoCita, c));
        }
    }
}
