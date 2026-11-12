package com.localrepair.dto;

import com.localrepair.enums.NivelUrgencia;
import java.time.LocalDateTime;

// acreditado = el profesional puede presupuestar en esa categoría (acreditación VALIDADO o categoría
// sin licencia). Si es false la vista la muestra con candado (V-08).
public record ResumenMarketplaceDTO(int idSolicitud, String titulo, String nombreCategoria, NivelUrgencia urgencia,
                                    String poblacion, LocalDateTime fechaCreacion, boolean acreditado) {

    // Sin dato de acreditación se supone que sí lo está.
    public ResumenMarketplaceDTO(int idSolicitud, String titulo, String nombreCategoria, NivelUrgencia urgencia,
                                 String poblacion, LocalDateTime fechaCreacion) {
        this(idSolicitud, titulo, nombreCategoria, urgencia, poblacion, fechaCreacion, true);
    }
}
