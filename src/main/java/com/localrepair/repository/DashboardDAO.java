package com.localrepair.repository;

import java.math.BigDecimal;
import java.util.Map;

import com.localrepair.dto.MetricasDashboardDTO;

public interface DashboardDAO {

    // Población -> número de solicitudes.
    Map<String, Integer> incidenciasPorZona();

    // Suma de importe_total de presupuestos ACEPTADO que tienen pago.
    BigDecimal facturacionTotal();

    // Suma de comision_plataforma de esos mismos presupuestos.
    BigDecimal comisionesTotal();

    // Media de horas entre fecha_creacion y fecha_actualizacion de solicitudes PAGADO o FINALIZADO.
    double tiempoMedioResolucionHoras();

    // Junta las cuatro consultas anteriores.
    MetricasDashboardDTO obtenerMetricas();
}
