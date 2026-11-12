package com.localrepair.enums;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum EstadoSolicitud {
    SOLICITUD_ABIERTA, PRESUPUESTADA, CITA_CONFIRMADA, EN_CAMINO, EN_PROCESO,
    PENDIENTE_REPUESTO, FINALIZADO, PAGADO, CANCELADO_CLIENTE, CANCELADO_PRO, EN_DISPUTA;

    // Transiciones validas desde cada estado. Lo que no aparece es terminal.
    // EN_DISPUTA sale por mediacion del admin (CU-24): pago liberado (PAGADO) o reembolso (CANCELADO_CLIENTE).
    private static final Map<EstadoSolicitud, Set<EstadoSolicitud>> TRANSICIONES = Map.of(
        SOLICITUD_ABIERTA, EnumSet.of(PRESUPUESTADA, CANCELADO_CLIENTE),
        PRESUPUESTADA, EnumSet.of(CITA_CONFIRMADA, SOLICITUD_ABIERTA, CANCELADO_CLIENTE),
        CITA_CONFIRMADA, EnumSet.of(EN_CAMINO, CANCELADO_CLIENTE, CANCELADO_PRO, EN_DISPUTA),
        EN_CAMINO, EnumSet.of(EN_PROCESO, CANCELADO_CLIENTE, CANCELADO_PRO, EN_DISPUTA),
        EN_PROCESO, EnumSet.of(FINALIZADO, PENDIENTE_REPUESTO, CANCELADO_PRO, EN_DISPUTA),
        PENDIENTE_REPUESTO, EnumSet.of(EN_PROCESO, CANCELADO_PRO, EN_DISPUTA),
        FINALIZADO, EnumSet.of(PAGADO, EN_DISPUTA),
        EN_DISPUTA, EnumSet.of(PAGADO, CANCELADO_CLIENTE)
    );

    public boolean puedeIrA(EstadoSolicitud destino) {
        return TRANSICIONES.getOrDefault(this, Set.of()).contains(destino);
    }

    public boolean esTerminal() {
        return !TRANSICIONES.containsKey(this);
    }
}
