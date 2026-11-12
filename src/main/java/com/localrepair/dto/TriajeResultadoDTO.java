package com.localrepair.dto;

import com.localrepair.enums.NivelUrgencia;
import java.util.List;

// usaIA es false cuando el resultado viene del modo manual.
public record TriajeResultadoDTO(String categoria, NivelUrgencia urgencia, List<String> repuestos, boolean usaIA) {
}
