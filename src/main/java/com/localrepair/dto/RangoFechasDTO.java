package com.localrepair.dto;

import java.time.LocalDateTime;

// Tramo de fechas para las consultas de la analítica. Incluye desde y excluye hasta.
public record RangoFechasDTO(LocalDateTime desde, LocalDateTime hasta) {
}
