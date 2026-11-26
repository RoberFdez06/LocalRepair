package com.localrepair.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.NivelUrgencia;

// Ficha de solo lectura de una solicitud del cliente: datos, pasos de la obra, cita y profesional.
// aviso es null salvo en pausa, cancelación o disputa. Los datos de la cita son null si no hay cita.
// nombreProfesional e importe son null si aún no hay presupuesto aceptado.
public record FichaSolicitudDTO(int idSolicitud, String titulo, String descripcion, NivelUrgencia urgencia,
                                EstadoSolicitud estado, LocalDateTime fechaCreacion, String vivienda,
                                String categoria, List<PasoObraDTO> pasos, String aviso, LocalDate fechaCita,
                                LocalTime horaInicio, LocalTime horaFin, boolean citaCancelada,
                                String nombreProfesional, BigDecimal importe) {

    public boolean tieneCita() {
        return fechaCita != null;
    }
}
