package com.localrepair.exceptions;

public class AgendaConflictException extends LocalRepairException {
    public AgendaConflictException(String mensaje) {
        super(mensaje);
    }

    public AgendaConflictException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
