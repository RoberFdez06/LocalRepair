package com.localrepair.repository;

import java.util.List;
import java.util.Optional;

import com.localrepair.dto.ContactoObraDTO;

// Datos de contacto del cliente y de la vivienda de una obra. Solo lectura: el control de acceso lo hace el servicio.
public interface ContactoObraDAO {

    // Contacto de una solicitud. Si tiene presupuesto ACEPTADO trae también su profesional y su cita.
    Optional<ContactoObraDTO> buscarPorSolicitud(int idSolicitud);

    // Contactos de varias citas en una sola consulta. Las citas que no existan no aparecen en la lista.
    List<ContactoObraDTO> listarPorCitas(List<Integer> idsCita);
}
