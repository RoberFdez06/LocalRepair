package com.localrepair.dto;

// Código para restablecer la contraseña. Se enseña en la ventana que imita el correo. No hay envío real.
public record CodigoRecuperacionDTO(String email, String codigo, int minutosValidez) {

    // El código nunca debe llegar a un log (RNF-10).
    @Override
    public String toString() {
        return "CodigoRecuperacionDTO[codigo=***, minutosValidez=" + minutosValidez + "]";
    }
}
