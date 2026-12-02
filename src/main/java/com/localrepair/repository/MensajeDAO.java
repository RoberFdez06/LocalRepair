package com.localrepair.repository;

import java.util.List;
import java.util.Map;

import com.localrepair.models.Mensaje;

public interface MensajeDAO {

    int insertar(Mensaje mensaje);

    // Orden cronológico (el más antiguo primero).
    List<Mensaje> listarPorSolicitud(int idSolicitud);

    // Marca como leídos los mensajes de la solicitud dirigidos a ese receptor. Devuelve cuántos cambió.
    int marcarLeidos(int idSolicitud, int idReceptor);

    // Igual, pero solo los que envió esa persona. Así no se marcan los de otra conversación de la misma solicitud.
    int marcarLeidosDe(int idSolicitud, int idReceptor, int idEmisor);

    // Mensajes sin leer del receptor agrupados por conversación. Clave: la que da clave(idSolicitud, idEmisor).
    Map<String, Integer> contarNoLeidosPorConversacion(int idReceptor);

    static String clave(int idSolicitud, int idEmisor) {
        return idSolicitud + "-" + idEmisor;
    }
}
