package com.localrepair.views.components;

import com.localrepair.enums.EstadoCita;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.EstadoValidacion;
import com.localrepair.enums.NivelUrgencia;
import com.localrepair.enums.RolUsuario;
import com.localrepair.enums.TipoOperacionIA;

/** Atajo para las vistas: los textos están en com.localrepair.util.TextosEnum, que también usan los servicios. */
public final class TextosEnum {

    private TextosEnum() {
    }

    public static String rol(RolUsuario r) {
        return com.localrepair.util.TextosEnum.rol(r);
    }

    public static String cuenta(EstadoCuenta e) {
        return com.localrepair.util.TextosEnum.cuenta(e);
    }

    public static String solicitud(EstadoSolicitud e) {
        return com.localrepair.util.TextosEnum.solicitud(e);
    }

    public static String presupuesto(EstadoPresupuesto e) {
        return com.localrepair.util.TextosEnum.presupuesto(e);
    }

    public static String pago(EstadoPago e) {
        return com.localrepair.util.TextosEnum.pago(e);
    }

    public static String cita(EstadoCita e) {
        return com.localrepair.util.TextosEnum.cita(e);
    }

    public static String urgencia(NivelUrgencia n) {
        return com.localrepair.util.TextosEnum.urgencia(n);
    }

    public static String validacion(EstadoValidacion e) {
        return com.localrepair.util.TextosEnum.validacion(e);
    }

    public static String operacionIA(TipoOperacionIA t) {
        return com.localrepair.util.TextosEnum.operacionIA(t);
    }

    public static String de(Enum<?> e) {
        return com.localrepair.util.TextosEnum.de(e);
    }
}
