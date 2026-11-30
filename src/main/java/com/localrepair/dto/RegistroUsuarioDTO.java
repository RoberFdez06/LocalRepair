package com.localrepair.dto;

import com.localrepair.enums.RolUsuario;
import java.math.BigDecimal;

// El teléfono es obligatorio para los dos roles. Tarifa, radio y código postal van a null si el rol es CLIENTE.
// La dirección principal va a null si es PROFESIONAL.
public record RegistroUsuarioDTO(String nombre, String apellidos, String email, String nif, String password,
                                 RolUsuario rol, String telefono, String direccionPrincipal,
                                 BigDecimal tarifaHoraBase, Integer radioCoberturaKm, String codigoPostalBase) {

    // La contraseña y el NIF nunca deben llegar a un log (RNF-10).
    @Override
    public String toString() {
        return "RegistroUsuarioDTO[email=" + email + ", rol=" + rol + ", password=***]";
    }
}
