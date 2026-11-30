package com.localrepair.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.NivelUrgencia;

// Ficha de solo lectura de una solicitud del cliente: datos, pasos de la obra, cita, profesional y pago.
// aviso es null salvo en pausa, cancelación o disputa. Los datos de la cita son null si no hay cita.
// nombreProfesional e importe son null si aún no hay presupuesto aceptado.
// estadoPago e importePagado son null si el cliente aún no ha pagado. adelantoTecnico es null mientras
// no se ha enviado el adelanto al técnico. importeReembolsado solo tiene valor si se devolvió el pago.
public record FichaSolicitudDTO(int idSolicitud, String titulo, String descripcion, NivelUrgencia urgencia,
                                EstadoSolicitud estado, LocalDateTime fechaCreacion, String vivienda,
                                String categoria, List<PasoObraDTO> pasos, String aviso, LocalDate fechaCita,
                                LocalTime horaInicio, LocalTime horaFin, boolean citaCancelada,
                                String nombreProfesional, BigDecimal importe, EstadoPago estadoPago,
                                BigDecimal importePagado, BigDecimal adelantoTecnico,
                                BigDecimal importeReembolsado) {

    public boolean tieneCita() {
        return fechaCita != null;
    }
}
