package com.localrepair.dto;

import com.localrepair.enums.NivelUrgencia;
import java.time.LocalDateTime;

public record ResumenMarketplaceDTO(int idSolicitud, String titulo, String nombreCategoria, NivelUrgencia urgencia,
                                    String poblacion, LocalDateTime fechaCreacion) {
}
