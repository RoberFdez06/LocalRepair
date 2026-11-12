package com.localrepair.dto;

import java.time.LocalTime;

// Un tramo de la agenda de un profesional y si está libre para reservar (CU-07).
public record FranjaDTO(LocalTime inicio, LocalTime fin, boolean libre) {
}
