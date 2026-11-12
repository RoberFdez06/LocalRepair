package com.localrepair.exceptions;

public class LocalRepairException extends RuntimeException {
    public LocalRepairException(String mensaje) {
        super(mensaje);
    }

    public LocalRepairException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
