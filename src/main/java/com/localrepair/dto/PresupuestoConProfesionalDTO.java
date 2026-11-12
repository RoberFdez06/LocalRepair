package com.localrepair.dto;

import com.localrepair.models.Presupuesto;
import java.math.BigDecimal;

public record PresupuestoConProfesionalDTO(Presupuesto presupuesto, String nombreProfesional,
                                           BigDecimal puntuacionMedia) {
}
