package com.localrepair.repository;

import java.util.List;

import com.localrepair.models.Mensaje;

public interface MensajeDAO {

    int insertar(Mensaje mensaje);

    // Orden cronológico (el más antiguo primero).
    List<Mensaje> listarPorSolicitud(int idSolicitud);

    // Marca como leídos los mensajes de la solicitud dirigidos a ese receptor. Devuelve cuántos cambió.
    int marcarLeidos(int idSolicitud, int idReceptor);
}
