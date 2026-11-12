package com.localrepair.exceptions;

public class InvalidStateTransitionException extends LocalRepairException {
    public InvalidStateTransitionException(String mensaje) {
        super(mensaje);
    }

    public InvalidStateTransitionException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
