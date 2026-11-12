package com.localrepair.exceptions;

public class DuplicateKeyException extends LocalRepairException {
    public DuplicateKeyException(String mensaje) {
        super(mensaje);
    }

    public DuplicateKeyException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
