package com.localrepair.exceptions;

public class AIServiceUnavailableException extends LocalRepairException {
    public AIServiceUnavailableException(String mensaje) {
        super(mensaje);
    }

    public AIServiceUnavailableException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
