package com.localrepair.repository;

import java.sql.Connection;
import java.util.List;

import com.localrepair.models.Notificacion;

public interface NotificacionDAO {

    int insertar(Notificacion notificacion);

    int insertar(Notificacion notificacion, Connection conn);

    // Las más recientes primero.
    List<Notificacion> listarPorUsuario(int idUsuario);

    int contarNoLeidas(int idUsuario);

    boolean marcarLeida(int idNotificacion);

    // Devuelve cuántas cambió.
    int marcarTodasLeidas(int idUsuario);
}
