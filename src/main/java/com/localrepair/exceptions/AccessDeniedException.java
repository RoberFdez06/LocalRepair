package com.localrepair.exceptions;

public class AccessDeniedException extends LocalRepairException {
    public AccessDeniedException(String mensaje) {
        super(mensaje);
    }

    public AccessDeniedException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
