package com.localrepair.exceptions;

import java.util.List;

public class ValidationException extends LocalRepairException {
    private final List<String> campos;

    public ValidationException(String mensaje) {
        super(mensaje);
        this.campos = List.of();
    }

    public ValidationException(String mensaje, Throwable causa) {
        super(mensaje, causa);
        this.campos = List.of();
    }

    public ValidationException(String mensaje, List<String> campos) {
        super(mensaje);
        this.campos = List.copyOf(campos);
    }

    // Campos que fallaron, para resaltarlos en el formulario.
    public List<String> getCampos() {
        return campos;
    }
}
