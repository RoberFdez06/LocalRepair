package com.localrepair.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Map;

// Consultas de la analítica. Todas reciben un tramo que incluye desde y excluye hasta.
public interface DashboardDAO {

    // Población -> número de solicitudes creadas en el tramo.
    Map<String, Integer> incidenciasPorZona(LocalDateTime desde, LocalDateTime hasta);

    // Solicitudes creadas en el tramo.
    int contarAverias(LocalDateTime desde, LocalDateTime hasta);

    // Suma de importe_total de presupuestos ACEPTADO con pago no reembolsado, por fecha de pago.
    BigDecimal facturacion(LocalDateTime desde, LocalDateTime hasta);

    // Suma de comision_plataforma de esos mismos presupuestos.
    BigDecimal comisiones(LocalDateTime desde, LocalDateTime hasta);

    // Media de horas entre fecha_creacion y fecha_actualizacion de las solicitudes PAGADO o FINALIZADO
    // cerradas en el tramo. Devuelve 0 si no hay ninguna.
    double tiempoMedioResolucionHoras(LocalDateTime desde, LocalDateTime hasta);

    // Misma facturación agrupada por mes de pago. Solo trae los meses que tienen cobros.
    Map<YearMonth, BigDecimal> facturacionPorMes(LocalDateTime desde, LocalDateTime hasta);
}
