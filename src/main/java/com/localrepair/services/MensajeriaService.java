package com.localrepair.services;

import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.Mensaje;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.repository.MensajeDAO;
import com.localrepair.repository.PresupuestoDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.jdbc.MensajeDAOJdbc;
import com.localrepair.repository.jdbc.PresupuestoDAOJdbc;
import com.localrepair.repository.jdbc.SolicitudDAOJdbc;
import com.localrepair.security.Rbac;
import java.util.List;
import java.util.logging.Logger;

// Mensajes entre cliente y profesional ligados a una solicitud (RF-31).
// Participan solo el cliente dueño de la solicitud y los profesionales que le han enviado un presupuesto.
public class MensajeriaService {
    private static final Logger LOG = LoggerConfig.getLogger(MensajeriaService.class);

    static final int MAX_CARACTERES = 2000;

    private final MensajeDAO mensajeDAO;
    private final SolicitudDAO solicitudDAO;
    private final PresupuestoDAO presupuestoDAO;
    private final NotificacionService notificacionService;

    public MensajeriaService() {
        this(new MensajeDAOJdbc(), new SolicitudDAOJdbc(), new PresupuestoDAOJdbc(), new NotificacionService());
    }

    public MensajeriaService(MensajeDAO mensajeDAO, SolicitudDAO solicitudDAO, PresupuestoDAO presupuestoDAO,
                             NotificacionService notificacionService) {
        this.mensajeDAO = mensajeDAO;
        this.solicitudDAO = solicitudDAO;
        this.presupuestoDAO = presupuestoDAO;
        this.notificacionService = notificacionService;
    }

    public Mensaje enviar(int idSolicitud, int idReceptor, String contenido) {
        Usuario emisor = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL);
        if (contenido == null || contenido.isBlank()) {
            throw new ValidationException("El mensaje no puede estar vacío.");
        }
        if (contenido.length() > MAX_CARACTERES) {
            throw new ValidationException("El mensaje no puede superar los " + MAX_CARACTERES + " caracteres.");
        }
        SolicitudAveria solicitud = cargarSolicitud(idSolicitud);
        exigirConversacionValida(solicitud, emisor.getIdUsuario(), idReceptor);

        Mensaje m = new Mensaje();
        m.setIdSolicitud(idSolicitud);
        m.setIdEmisor(emisor.getIdUsuario());
        m.setIdReceptor(idReceptor);
        m.setContenido(contenido.trim());
        mensajeDAO.insertar(m);
        notificacionService.notificar(idReceptor, "Mensaje nuevo",
            emisor.getNombre() + " te ha enviado un mensaje sobre la solicitud \"" + solicitud.getTitulo() + "\".");
        LOG.info("Mensaje enviado en solicitud id " + idSolicitud);
        return m;
    }

    // Solo los mensajes entre el usuario actual y el otro participante, del más antiguo al más reciente.
    public List<Mensaje> listarConversacion(int idSolicitud, int idOtroUsuario) {
        Usuario yo = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL);
        SolicitudAveria solicitud = cargarSolicitud(idSolicitud);
        exigirConversacionValida(solicitud, yo.getIdUsuario(), idOtroUsuario);
        int idYo = yo.getIdUsuario();
        return mensajeDAO.listarPorSolicitud(idSolicitud).stream()
            .filter(m -> (m.getIdEmisor() == idYo && m.getIdReceptor() == idOtroUsuario)
                || (m.getIdEmisor() == idOtroUsuario && m.getIdReceptor() == idYo))
            .toList();
    }

    // Marca como leídos los mensajes de la solicitud dirigidos al usuario actual.
    public int marcarLeidos(int idSolicitud) {
        Usuario yo = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL);
        SolicitudAveria solicitud = cargarSolicitud(idSolicitud);
        if (!esParticipante(solicitud, yo.getIdUsuario())) {
            throw new AccessDeniedException("No participas en esta conversación.");
        }
        return mensajeDAO.marcarLeidos(idSolicitud, yo.getIdUsuario());
    }

    private SolicitudAveria cargarSolicitud(int idSolicitud) {
        return solicitudDAO.buscarPorId(idSolicitud)
            .orElseThrow(() -> new EntityNotFoundException("La solicitud ya no está disponible."));
    }

    // Uno de los dos debe ser el cliente dueño y el otro un profesional con presupuesto en la solicitud.
    private void exigirConversacionValida(SolicitudAveria solicitud, int idEmisor, int idReceptor) {
        if (idEmisor == idReceptor) {
            throw new ValidationException("No puedes enviarte mensajes a ti mismo.");
        }
        int idCliente = solicitud.getIdCliente();
        boolean clienteEnConversacion = idEmisor == idCliente || idReceptor == idCliente;
        int idOtro = idEmisor == idCliente ? idReceptor : idEmisor;
        if (!clienteEnConversacion || !tienePresupuesto(solicitud.getIdSolicitud(), idOtro)) {
            throw new AccessDeniedException("Solo pueden hablar el cliente y un profesional con presupuesto "
                + "en esta solicitud.");
        }
    }

    private boolean esParticipante(SolicitudAveria solicitud, int idUsuario) {
        return idUsuario == solicitud.getIdCliente() || tienePresupuesto(solicitud.getIdSolicitud(), idUsuario);
    }

    private boolean tienePresupuesto(int idSolicitud, int idProfesional) {
        for (Presupuesto p : presupuestoDAO.listarPorSolicitud(idSolicitud)) {
            if (p.getIdProfesional() == idProfesional) {
                return true;
            }
        }
        return false;
    }
}
