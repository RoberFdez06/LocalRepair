package com.localrepair.services;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.InvalidStateTransitionException;
import com.localrepair.exceptions.InvalidValueRangeException;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.models.Valoracion;
import com.localrepair.repository.PresupuestoDAO;
import com.localrepair.repository.ProfesionalDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.ValoracionDAO;
import com.localrepair.repository.jdbc.PresupuestoDAOJdbc;
import com.localrepair.repository.jdbc.ProfesionalDAOJdbc;
import com.localrepair.repository.jdbc.SolicitudDAOJdbc;
import com.localrepair.repository.jdbc.ValoracionDAOJdbc;
import com.localrepair.security.Rbac;
import com.localrepair.util.TextosEnum;

// Valoraciones (CU-09, RF-08). Tras cada valoración se revisa la RN-04.
public class ValoracionService {

    private static final Logger LOG = LoggerConfig.getLogger(ValoracionService.class);

    private final ValoracionDAO valoracionDAO;
    private final SolicitudDAO solicitudDAO;
    private final PresupuestoDAO presupuestoDAO;
    private final ProfesionalDAO profesionalDAO;
    private final PenalizacionService penalizacionService;
    private final NotificacionService notificacionService;

    public ValoracionService() {
        this(new ValoracionDAOJdbc(), new SolicitudDAOJdbc(), new PresupuestoDAOJdbc(), new ProfesionalDAOJdbc(),
            new PenalizacionService(), new NotificacionService());
    }

    public ValoracionService(ValoracionDAO valoracionDAO, SolicitudDAO solicitudDAO, PresupuestoDAO presupuestoDAO,
                             ProfesionalDAO profesionalDAO, PenalizacionService penalizacionService,
                             NotificacionService notificacionService) {
        this.valoracionDAO = valoracionDAO;
        this.solicitudDAO = solicitudDAO;
        this.presupuestoDAO = presupuestoDAO;
        this.profesionalDAO = profesionalDAO;
        this.penalizacionService = penalizacionService;
        this.notificacionService = notificacionService;
    }

    public Valoracion valorar(int idSolicitud, int puntuacion, String comentario) {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        if (puntuacion < 1 || puntuacion > 5) {
            throw new InvalidValueRangeException("La puntuación debe estar entre 1 y 5 estrellas.");
        }
        SolicitudAveria s = solicitudDAO.buscarPorId(idSolicitud)
            .orElseThrow(() -> new EntityNotFoundException("La solicitud ya no está disponible."));
        Rbac.exigirPropietario(cliente, s.getIdCliente());
        if (s.getEstado() != EstadoSolicitud.FINALIZADO && s.getEstado() != EstadoSolicitud.PAGADO) {
            throw new InvalidStateTransitionException("Solo se puede valorar un servicio finalizado o pagado "
                + "(estado actual " + TextosEnum.solicitud(s.getEstado()) + ").");
        }
        if (valoracionDAO.existePorSolicitud(idSolicitud)) {
            throw new DuplicateKeyException("Ya has valorado este servicio.");
        }
        Presupuesto aceptado = presupuestoDAO.buscarAceptadoPorSolicitud(idSolicitud)
            .orElseThrow(() -> new EntityNotFoundException("La solicitud no tiene un presupuesto aceptado."));
        int idProfesional = aceptado.getIdProfesional();

        Valoracion v = new Valoracion();
        v.setIdSolicitud(idSolicitud);
        v.setIdCliente(cliente.getIdUsuario());
        v.setIdProfesional(idProfesional);
        v.setPuntuacion(puntuacion);
        v.setComentario(comentario == null || comentario.isBlank() ? null : comentario.trim());

        Connection c = TransaccionUtil.abrir();
        try {
            valoracionDAO.insertar(v, c);
            BigDecimal media = valoracionDAO.promedioDelProfesional(idProfesional, c);
            profesionalDAO.actualizarPuntuacionMedia(idProfesional, media, c);
            notificacionService.notificar(idProfesional, "Nueva valoración",
                "Has recibido " + puntuacion + " estrellas por \"" + s.getTitulo() + "\".", c);
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
        LOG.info("Valoración guardada: solicitud id " + idSolicitud);
        revisarPenalizacion(idProfesional);
        return v;
    }

    public List<Valoracion> misValoraciones() {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        return valoracionDAO.listarPorCliente(cliente.getIdUsuario());
    }

    public List<Valoracion> valoracionesDeProfesional(int idProfesional) {
        Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL, RolUsuario.ADMINISTRADOR);
        return valoracionDAO.listarPorProfesional(idProfesional);
    }

    // La valoración ya está guardada: si la revisión falla, se registra y la tarea programada lo reintentará.
    private void revisarPenalizacion(int idProfesional) {
        try {
            penalizacionService.evaluarPenalizacionAutomatica(idProfesional);
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "No se pudo evaluar RN-04 para el profesional id " + idProfesional);
        }
    }
}
