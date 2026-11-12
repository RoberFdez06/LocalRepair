package com.localrepair.dto;

import com.localrepair.models.AcreditacionProfesional;

// Acreditación con los nombres que necesita el panel de verificación del admin (CU-21).
public record AcreditacionPendienteDTO(AcreditacionProfesional acreditacion, String nombreProfesional,
                                       String nombreCategoria) {
}
