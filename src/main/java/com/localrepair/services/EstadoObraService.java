package com.localrepair.services;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.EstadoCita;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.AccountFrozenException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.InvalidStateTransitionException;
import com.localrepair.exceptions.ValidationException;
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
    private final NotificacionService notificacionService;

    public EstadoObraService() {
        this(new SolicitudDAOJdbc(), new PresupuestoDAOJdbc(), new CitaDAOJdbc(), new ProfesionalDAOJdbc(),
            new NotificacionService());
    }

    public EstadoObraService(SolicitudDAO solicitudDAO, PresupuestoDAO presupuestoDAO, CitaDAO citaDAO,
                             ProfesionalDAO profesionalDAO, NotificacionService notificacionService) {
        this.solicitudDAO = solicitudDAO;
        this.presupuestoDAO = presupuestoDAO;
        this.citaDAO = citaDAO;
        this.profesionalDAO = profesionalDAO;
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

        SolicitudAveria s;
        Connection c = TransaccionUtil.abrir();
        try {
            s = solicitudDAO.buscarPorIdParaActualizar(idSolicitud, c)
                .orElseThrow(() -> new EntityNotFoundException("La obra ya no está disponible."));
            Presupuesto aceptado = presupuestoDAO.buscarAceptadoPorSolicitud(idSolicitud, c)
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
            s.transicionarEstado(nuevo);
            solicitudDAO.actualizarEstado(idSolicitud, nuevo, c);
            actualizarCita(aceptado.getIdPresupuesto(), nuevo, c);
            notificacionService.notificar(s.getIdCliente(), "Avance de tu reparación",
                "La obra \"" + s.getTitulo() + "\" ha pasado de " + TextosEnum.solicitud(anterior) + " a "
                    + TextosEnum.solicitud(nuevo) + ".", c);
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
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
