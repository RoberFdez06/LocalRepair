package com.localrepair.services;

import com.localrepair.exceptions.ValidationException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

// Regla única de franja de una cita: la usan la reserva (AgendaService) y la reprogramación (CancelacionService).
public final class FranjaHoraria {
    public static final LocalTime INICIO_JORNADA = LocalTime.of(8, 0);
    public static final LocalTime FIN_JORNADA = LocalTime.of(20, 0);
    public static final long DURACION_MIN_HORAS = 1;
    public static final long DURACION_MAX_HORAS = 8;

    private FranjaHoraria() {
    }

    // Fecha y horas obligatorias, inicio antes que fin, dentro de la jornada, de 1 a 8 h y en el futuro.
    public static void validar(LocalDate fecha, LocalTime inicio, LocalTime fin) {
        if (fecha == null || inicio == null || fin == null) {
            throw new ValidationException("Indica la fecha, la hora de inicio y la hora de fin.");
        }
        if (!inicio.isBefore(fin)) {
            throw new ValidationException("La hora de inicio debe ser anterior a la hora de fin.");
        }
        if (inicio.isBefore(INICIO_JORNADA) || fin.isAfter(FIN_JORNADA)) {
            throw new ValidationException("La cita debe estar dentro de la jornada, de " + INICIO_JORNADA
                + " a " + FIN_JORNADA + ".");
        }
        long minutos = Duration.between(inicio, fin).toMinutes();
        if (minutos < DURACION_MIN_HORAS * 60 || minutos > DURACION_MAX_HORAS * 60) {
            throw new ValidationException("La cita debe durar entre " + DURACION_MIN_HORAS + " y "
                + DURACION_MAX_HORAS + " horas.");
        }
        if (!fecha.atTime(inicio).isAfter(LocalDateTime.now())) {
            throw new ValidationException("La cita no puede quedar en una fecha u hora pasada.");
        }
    }
}
