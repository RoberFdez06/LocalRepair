package com.localrepair.views.components;

import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.EstadoValidacion;
import java.awt.Color;
import java.util.function.Supplier;
import javax.swing.table.TableCellRenderer;

/** Pastilla de estado con color y texto para solicitudes, presupuestos, cuentas y acreditaciones. */
public class InsigniaEstado extends Pastilla {

    public InsigniaEstado(Enum<?> estado) {
        actualizar(estado);
    }

    public void actualizar(Enum<?> estado) {
        configurar(texto(estado), color(estado), false);
    }

    public static String texto(Enum<?> e) {
        if (e == null) {
            return "-";
        }
        if (e == EstadoSolicitud.SOLICITUD_ABIERTA) {
            return "ABIERTA";
        }
        if (e == EstadoCuenta.CONGELADO_REVISION) {
            return "CONGELADO";
        }
        return e.name().replace('_', ' ');
    }

    public static Supplier<Color> color(Enum<?> e) {
        if (e instanceof EstadoSolicitud s) {
            return switch (s) {
                case SOLICITUD_ABIERTA -> Tema::gris;
                case PRESUPUESTADA, CITA_CONFIRMADA, EN_CAMINO -> Tema::azul;
                case EN_PROCESO, PENDIENTE_REPUESTO -> Tema::naranja;
                case FINALIZADO, PAGADO -> Tema::verde;
                case CANCELADO_CLIENTE, CANCELADO_PRO, EN_DISPUTA -> Tema::rojoUrgencia;
            };
        }
        if (e instanceof EstadoPresupuesto p) {
            return switch (p) {
                case EMITIDO -> Tema::azul;
                case ACEPTADO -> Tema::verde;
                case RECHAZADO -> Tema::rojoUrgencia;
                case CADUCADO -> Tema::gris;
            };
        }
        if (e instanceof EstadoCuenta c) {
            return switch (c) {
                case ACTIVO -> Tema::verde;
                case CONGELADO_REVISION -> Tema::naranja;
                case BLOQUEADO -> Tema::rojoUrgencia;
            };
        }
        if (e instanceof EstadoValidacion v) {
            return switch (v) {
                case PENDIENTE -> Tema::naranja;
                case VALIDADO -> Tema::verde;
                case RECHAZADO -> Tema::rojoUrgencia;
            };
        }
        return Tema::gris;
    }

    /** Renderer para celdas de tabla que contienen un enum de estado. */
    public static TableCellRenderer renderer() {
        return new InsigniaUrgencia.RendererPastilla() {
            @Override
            protected Pastilla crear(Object valor) {
                return valor instanceof Enum<?> e ? new InsigniaEstado(e) : null;
            }
        };
    }
}
