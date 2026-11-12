package com.localrepair.exceptions;

public class UnaccreditedProfessionalException extends LocalRepairException {
    public UnaccreditedProfessionalException(String mensaje) {
        super(mensaje);
    }

    public UnaccreditedProfessionalException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
