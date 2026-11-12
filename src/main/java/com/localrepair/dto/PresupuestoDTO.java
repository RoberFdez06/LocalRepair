package com.localrepair.dto;

import java.math.BigDecimal;

public record PresupuestoDTO(int idSolicitud, BigDecimal horasEstimadas, BigDecimal tarifaHora,
                             BigDecimal costeMateriales, String descripcion) {
}
