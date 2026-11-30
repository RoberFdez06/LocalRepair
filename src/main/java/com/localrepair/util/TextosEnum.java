package com.localrepair.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import com.localrepair.enums.EstadoCita;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.EstadoValidacion;
import com.localrepair.enums.NivelUrgencia;
import com.localrepair.enums.RolUsuario;
import com.localrepair.enums.TipoOperacionIA;

/** Único sitio que traduce los enums y las fechas a texto legible en español (vistas y avisos de los servicios). */
public final class TextosEnum {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");

    private TextosEnum() {
    }

    /** Fecha como 23/11/2026. */
    public static String fecha(LocalDate f) {
        return f == null ? "-" : f.format(FORMATO_FECHA);
    }

    /** Fecha y hora como 23/11/2026 18:00. */
    public static String fechaHora(LocalDateTime f) {
        return f == null ? "-" : f.format(FORMATO_FECHA) + " " + f.format(FORMATO_HORA);
    }

    /** Aviso para un profesional que no está activo. Ejemplo: "Tu cuenta está congelada en revisión: no puedes...". */
    public static String avisoCuentaNoActiva(EstadoCuenta e, String loQueNoPuede) {
        String estado = e == null ? "inactiva" : switch (e) {
            case ACTIVO -> "activa";
            case CONGELADO_REVISION -> "congelada en revisión";
            case BLOQUEADO -> "bloqueada";
        };
        String texto = "Tu cuenta está " + estado + ": " + loQueNoPuede + ".";
        if (e == EstadoCuenta.CONGELADO_REVISION) {
            texto += " Un administrador revisará tu caso. Puedes terminar las obras en curso.";
        }
        return texto;
    }

    /** Importe para los avisos, como 45,50 EUR. */
    public static String euros(BigDecimal importe) {
        return importe == null ? "-" : importe.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',')
            + " EUR";
    }

    /** Hora como 09:30. */
    public static String hora(LocalTime h) {
        return h == null ? "-" : h.format(FORMATO_HORA);
    }

    public static String rol(RolUsuario r) {
        if (r == null) {
            return "-";
        }
        return switch (r) {
            case CLIENTE -> "Cliente";
            case PROFESIONAL -> "Profesional";
            case ADMINISTRADOR -> "Administrador";
        };
    }

    public static String cuenta(EstadoCuenta e) {
        if (e == null) {
            return "-";
        }
        return switch (e) {
            case ACTIVO -> "Activo";
            case CONGELADO_REVISION -> "Congelada en revisión";
            case BLOQUEADO -> "Bloqueado";
        };
    }

    public static String solicitud(EstadoSolicitud e) {
        if (e == null) {
            return "-";
        }
        return switch (e) {
            case SOLICITUD_ABIERTA -> "Abierta";
            case PRESUPUESTADA -> "Presupuestada";
            case CITA_CONFIRMADA -> "Cita confirmada";
            case EN_CAMINO -> "En camino";
            case EN_PROCESO -> "En proceso";
            case PENDIENTE_REPUESTO -> "Pendiente de repuesto";
            case FINALIZADO -> "Finalizado";
            case PAGADO -> "Pagado";
            case CANCELADO_CLIENTE -> "Cancelado por el cliente";
            case CANCELADO_PRO -> "Cancelado por el profesional";
            case EN_DISPUTA -> "En disputa";
        };
    }

    public static String presupuesto(EstadoPresupuesto e) {
        if (e == null) {
            return "-";
        }
        return switch (e) {
            case EMITIDO -> "Emitido";
            case ACEPTADO -> "Aceptado";
            case RECHAZADO -> "Rechazado";
            case CADUCADO -> "Caducado";
        };
    }

    public static String pago(EstadoPago e) {
        if (e == null) {
            return "-";
        }
        return switch (e) {
            case RETENIDO -> "Retenido";
            case LIBERADO -> "Liberado";
            case REEMBOLSADO -> "Reembolsado";
            case EN_DISPUTA -> "En disputa";
        };
    }

    public static String cita(EstadoCita e) {
        if (e == null) {
            return "-";
        }
        return switch (e) {
            case PROGRAMADA -> "Programada";
            case EN_EJECUCION -> "En ejecución";
            case COMPLETADA -> "Completada";
            case CANCELADA -> "Cancelada";
        };
    }

    public static String urgencia(NivelUrgencia n) {
        if (n == null) {
            return "-";
        }
        return switch (n) {
            case NORMAL -> "Normal";
            case URGENTE_24H -> "Urgente 24 h";
            case EMERGENCIA -> "Emergencia";
        };
    }

    public static String validacion(EstadoValidacion e) {
        if (e == null) {
            return "-";
        }
        return switch (e) {
            case PENDIENTE -> "Pendiente";
            case VALIDADO -> "Validada";
            case RECHAZADO -> "Rechazada";
        };
    }

    public static String operacionIA(TipoOperacionIA t) {
        if (t == null) {
            return "-";
        }
        return switch (t) {
            case TRIAJE -> "Triaje";
            case MATCHING -> "Recomendación de técnicos";
            case REDACCION_PRESUPUESTO -> "Redacción de presupuesto";
            case SERVIBOT -> "ServiBot";
        };
    }

    /** Traduce cualquier enum de estado o rol conocido. Para otros devuelve el nombre sin guiones bajos. */
    public static String de(Enum<?> e) {
        if (e == null) {
            return "-";
        }
        if (e instanceof RolUsuario r) {
            return rol(r);
        }
        if (e instanceof EstadoCuenta c) {
            return cuenta(c);
        }
        if (e instanceof EstadoSolicitud s) {
            return solicitud(s);
        }
        if (e instanceof EstadoPresupuesto p) {
            return presupuesto(p);
        }
        if (e instanceof EstadoPago p) {
            return pago(p);
        }
        if (e instanceof EstadoCita c) {
            return cita(c);
        }
        if (e instanceof NivelUrgencia n) {
            return urgencia(n);
        }
        if (e instanceof EstadoValidacion v) {
            return validacion(v);
        }
        if (e instanceof TipoOperacionIA t) {
            return operacionIA(t);
        }
        String s = e.name().replace('_', ' ').toLowerCase();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
