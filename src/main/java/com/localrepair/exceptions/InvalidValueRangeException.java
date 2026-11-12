package com.localrepair.exceptions;

public class InvalidValueRangeException extends LocalRepairException {
    public InvalidValueRangeException(String mensaje) {
        super(mensaje);
    }

    public InvalidValueRangeException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
