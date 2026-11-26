package com.localrepair.dto;

// Un paso de la obra en la ficha del cliente. DETENIDO: el paso no llegará a hacerse
// porque la obra está cancelada o parada por una disputa.
public record PasoObraDTO(String nombre, Situacion situacion) {

    public enum Situacion { HECHO, ACTUAL, PENDIENTE, DETENIDO }
}
