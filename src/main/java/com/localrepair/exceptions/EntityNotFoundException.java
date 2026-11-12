package com.localrepair.exceptions;

public class EntityNotFoundException extends LocalRepairException {
    public EntityNotFoundException(String mensaje) {
        super(mensaje);
    }

    public EntityNotFoundException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
