package com.localrepair.dto;

import java.math.BigDecimal;

public record RecomendacionDTO(int idProfesional, String nombreProfesional, BigDecimal puntuacionMedia,
                               Double distanciaKm, double puntuacionCalculada, String motivo) {
}
