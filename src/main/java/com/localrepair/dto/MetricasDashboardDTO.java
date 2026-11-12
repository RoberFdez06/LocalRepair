package com.localrepair.dto;

import java.math.BigDecimal;
import java.util.Map;

public record MetricasDashboardDTO(Map<String, Integer> incidenciasPorZona, BigDecimal facturacionTotal,
                                   BigDecimal comisionesTotal, double tiempoMedioResolucionHoras) {
}
