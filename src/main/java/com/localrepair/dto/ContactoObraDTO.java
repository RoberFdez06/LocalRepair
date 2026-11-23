package com.localrepair.dto;

import com.localrepair.enums.EstadoSolicitud;

// Datos que necesita el profesional para ir a una obra: quién es el cliente, cómo llamarle y dónde está la vivienda.
// idCita e idProfesional son null si la solicitud aún no tiene presupuesto aceptado.
public record ContactoObraDTO(int idSolicitud, Integer idCita, Integer idProfesional, EstadoSolicitud estadoSolicitud,
                              String nombreCliente, String apellidosCliente, String telefono, String aliasVivienda,
                              String direccion, String codigoPostal, String poblacion, String notasAcceso) {

    public String nombreCompleto() {
        return nombreCliente + " " + apellidosCliente;
    }

    // Ejemplo: "Calle Mayor 3, 28013 Madrid".
    public String direccionCompleta() {
        return direccion + ", " + codigoPostal + " " + poblacion;
    }
}
