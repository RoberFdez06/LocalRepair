package com.localrepair.exceptions;

// El registro no se puede borrar porque otros lo referencian (clave foránea, error MySQL 1451).
public class ReferencedEntityException extends LocalRepairException {
    public ReferencedEntityException(String mensaje) {
        super(mensaje);
    }

    public ReferencedEntityException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
