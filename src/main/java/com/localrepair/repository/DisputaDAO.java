package com.localrepair.repository;

import java.util.Optional;

import com.localrepair.dto.DetalleDisputaDTO;

// Solo lectura: reúne en una consulta los datos de una disputa. El control de acceso lo hace el servicio.
public interface DisputaDAO {

    // El motivo llega tal como está en la auditoría ("Solicitud 5: texto") o null si no hay registro.
    Optional<DetalleDisputaDTO> buscarDetalle(int idSolicitud);
}
