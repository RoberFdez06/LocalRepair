package com.localrepair.dto;

import com.localrepair.enums.NivelUrgencia;

// Un campo nulo significa sin filtro.
public record FiltroMarketplaceDTO(Integer idCategoria, NivelUrgencia urgencia, String codigoPostal, String textoLibre) {
}
