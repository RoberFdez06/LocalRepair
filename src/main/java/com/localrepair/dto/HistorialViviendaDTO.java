package com.localrepair.dto;

import java.math.BigDecimal;

import com.localrepair.models.SolicitudAveria;

// Una línea del libro técnico de la vivienda (RF-09): la obra, quién la hizo y cuánto costó.
public record HistorialViviendaDTO(SolicitudAveria solicitud, String nombreProfesional, BigDecimal importeTotal,
                                   BigDecimal costeMateriales, String descripcionPresupuesto) {
}
