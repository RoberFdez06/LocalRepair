package com.localrepair.dto;

import java.math.BigDecimal;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoSolicitud;

// Datos que necesita el administrador para mediar una disputa (CU-24).
// motivo es null si no quedó registrado. profesional, importeTotal y comision son null si no hay presupuesto
// aceptado, y estadoPago es null si el cliente no llegó a pagar.
public record DetalleDisputaDTO(int idSolicitud, EstadoSolicitud estadoSolicitud, String descripcion, String motivo,
                                String cliente, String profesional, BigDecimal importeTotal, BigDecimal comision,
                                EstadoPago estadoPago) {
}
