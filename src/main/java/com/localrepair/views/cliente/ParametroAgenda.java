package com.localrepair.views.cliente;

import com.localrepair.dto.PresupuestoConProfesionalDTO;
import com.localrepair.models.SolicitudAveria;

/** Lo que el comparador entrega al panel de reserva: el presupuesto elegido y su solicitud. */
public record ParametroAgenda(PresupuestoConProfesionalDTO presupuesto, SolicitudAveria solicitud) {
}
