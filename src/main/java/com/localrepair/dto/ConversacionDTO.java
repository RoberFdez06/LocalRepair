package com.localrepair.dto;

import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;

// Una conversación de la bandeja de mensajes: una solicitud y la otra persona con la que se habla.
// estadoPresupuesto es el del presupuesto del técnico en esa solicitud.
public record ConversacionDTO(int idSolicitud, String tituloSolicitud, EstadoSolicitud estadoSolicitud,
                              int idOtroUsuario, String nombreOtro, EstadoPresupuesto estadoPresupuesto,
                              int noLeidos) {
}
