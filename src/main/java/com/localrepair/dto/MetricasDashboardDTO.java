package com.localrepair.dto;

import com.localrepair.enums.PeriodoDashboard;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Map;

// Métricas del periodo elegido y su comparación con el periodo anterior (RF-26).
// Las variaciones son null cuando el periodo anterior no tiene datos.
// El tiempo medio vale 0 cuando no hay obras resueltas.
// facturacionPorMes siempre trae los últimos 6 meses, en orden y con 0 en los meses sin cobros.
public record MetricasDashboardDTO(PeriodoDashboard periodo,
                                   BigDecimal facturacion, Double variacionFacturacion,
                                   BigDecimal comisiones, Double variacionComisiones,
                                   int averias, Double variacionAverias,
                                   double tiempoMedioHoras, double tiempoMedioAnteriorHoras,
                                   Long diferenciaTiempoMinutos,
                                   Map<String, Integer> incidenciasPorZona,
                                   Map<YearMonth, BigDecimal> facturacionPorMes) {
}
