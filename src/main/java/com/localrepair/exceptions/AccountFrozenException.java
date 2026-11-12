package com.localrepair.exceptions;

public class AccountFrozenException extends LocalRepairException {
    public AccountFrozenException(String mensaje) {
        super(mensaje);
    }

    public AccountFrozenException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
