package com.localrepair.services;

import com.localrepair.dto.DetalleDisputaDTO;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.InvalidStateTransitionException;
import com.localrepair.repository.DisputaDAO;
import com.localrepair.repository.jdbc.DisputaDAOJdbc;
import com.localrepair.security.Rbac;

// Consulta para la mediación (CU-24). Abrir y resolver disputas sigue en PagoService.
public class DisputaService {

    private final DisputaDAO disputaDAO;

    public DisputaService() {
        this(new DisputaDAOJdbc());
    }

    public DisputaService(DisputaDAO disputaDAO) {
        this.disputaDAO = disputaDAO;
    }

    // Solo el administrador, y solo mientras la disputa está pendiente.
    public DetalleDisputaDTO detalle(int idSolicitud) {
        Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        DetalleDisputaDTO d = disputaDAO.buscarDetalle(idSolicitud)
            .orElseThrow(() -> new EntityNotFoundException("La solicitud ya no está disponible."));
        if (d.estadoSolicitud() != EstadoSolicitud.EN_DISPUTA) {
            throw new InvalidStateTransitionException("La solicitud no está en disputa.");
        }
        return new DetalleDisputaDTO(d.idSolicitud(), d.estadoSolicitud(), d.descripcion(),
            limpiarMotivo(idSolicitud, d.motivo()), d.cliente(), d.profesional(), d.importeTotal(), d.comision(),
            d.estadoPago(), d.adelanto());
    }

    // PagoService guarda el motivo como "Solicitud 5: texto"; al administrador solo le interesa el texto.
    private String limpiarMotivo(int idSolicitud, String guardado) {
        if (guardado == null) {
            return null;
        }
        String prefijo = "Solicitud " + idSolicitud + ": ";
        String texto = (guardado.startsWith(prefijo) ? guardado.substring(prefijo.length()) : guardado).trim();
        return texto.isEmpty() ? null : texto;
    }
}
