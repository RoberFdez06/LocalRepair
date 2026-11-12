package com.localrepair.repository;

import java.sql.Connection;
import java.util.List;

import com.localrepair.models.AdjuntoSolicitud;

public interface AdjuntoDAO {

    int insertar(AdjuntoSolicitud adjunto);

    int insertar(AdjuntoSolicitud adjunto, Connection conn);

    List<AdjuntoSolicitud> listarPorSolicitud(int idSolicitud);
}
