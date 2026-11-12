package com.localrepair.services;

import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.RolUsuario;
import com.localrepair.models.Notificacion;
import com.localrepair.models.Usuario;
import com.localrepair.repository.NotificacionDAO;
import com.localrepair.repository.jdbc.NotificacionDAOJdbc;
import com.localrepair.security.Rbac;
import java.sql.Connection;
import java.util.List;
import java.util.logging.Logger;

// Notificaciones internas (RF-30). El envío de email o SMS está simulado: solo se escribe en el log.
public class NotificacionService {
    private static final Logger LOG = LoggerConfig.getLogger(NotificacionService.class);

    private final NotificacionDAO notificacionDAO;

    public NotificacionService() {
        this(new NotificacionDAOJdbc());
    }

    public NotificacionService(NotificacionDAO notificacionDAO) {
        this.notificacionDAO = notificacionDAO;
    }

    // Uso interno de otros servicios (package-private): no exige rol porque el emisor es el sistema.
    void notificar(int idUsuario, String titulo, String mensaje) {
        notificacionDAO.insertar(crear(idUsuario, titulo, mensaje));
        LOG.info("Notificación simulada (email/SMS) para el usuario id " + idUsuario + ": " + titulo);
    }

    // Misma notificación dentro de la transacción del servicio que la llama.
    void notificar(int idUsuario, String titulo, String mensaje, Connection conn) {
        notificacionDAO.insertar(crear(idUsuario, titulo, mensaje), conn);
        LOG.info("Notificación simulada (email/SMS) para el usuario id " + idUsuario + ": " + titulo);
    }

    public List<Notificacion> misNotificaciones() {
        Usuario u = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL, RolUsuario.ADMINISTRADOR);
        return notificacionDAO.listarPorUsuario(u.getIdUsuario());
    }

    public int contarNoLeidas() {
        Usuario u = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL, RolUsuario.ADMINISTRADOR);
        return notificacionDAO.contarNoLeidas(u.getIdUsuario());
    }

    public void marcarTodasLeidas() {
        Usuario u = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL, RolUsuario.ADMINISTRADOR);
        notificacionDAO.marcarTodasLeidas(u.getIdUsuario());
    }

    private Notificacion crear(int idUsuario, String titulo, String mensaje) {
        Notificacion n = new Notificacion();
        n.setIdUsuario(idUsuario);
        n.setTitulo(titulo);
        n.setMensaje(mensaje);
        return n;
    }
}
