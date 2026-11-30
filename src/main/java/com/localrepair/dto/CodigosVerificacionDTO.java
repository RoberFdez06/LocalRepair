package com.localrepair.dto;

// Códigos del registro que se enseñan en la ventana que imita el correo y el SMS. No hay envío real.
public record CodigosVerificacionDTO(String email, String telefono, String codigoCorreo, String codigoSms,
                                     int minutosValidez) {

    // Los códigos nunca deben llegar a un log (RNF-10).
    @Override
    public String toString() {
        return "CodigosVerificacionDTO[codigoCorreo=***, codigoSms=***, minutosValidez=" + minutosValidez + "]";
    }
}
