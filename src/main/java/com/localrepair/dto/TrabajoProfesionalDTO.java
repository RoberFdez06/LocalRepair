package com.localrepair.dto;

import com.localrepair.enums.EstadoSolicitud;

// Una solicitud con presupuesto ACEPTADO de un profesional, con lo que dicen sus cancelaciones.
// Solo datos: qué cuenta como éxito o fallo lo decide MatchingService.
public record TrabajoProfesionalDTO(int idProfesional, int idSolicitud, EstadoSolicitud estado,
                                    boolean canceladaPorCliente, boolean cancelacionProfesionalInjustificada) {
}
