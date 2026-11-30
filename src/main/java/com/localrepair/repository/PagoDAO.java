package com.localrepair.repository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

import com.localrepair.enums.EstadoPago;
import com.localrepair.models.Pago;

public interface PagoDAO {

    int insertar(Pago pago);

    int insertar(Pago pago, Connection conn);

    boolean actualizarEstado(int idPago, EstadoPago estado);

    boolean actualizarEstado(int idPago, EstadoPago estado, Connection conn);

    // Pasa el pago a REEMBOLSADO guardando cuánto se devuelve al cliente.
    boolean reembolsar(int idPago, BigDecimal importeReembolsado, Connection conn);

    // Guarda el adelanto al técnico con la fecha de ahora. Solo si aún no tenía adelanto:
    // devuelve false si ya se había enviado.
    boolean registrarAdelanto(int idPago, BigDecimal importeAdelanto, Connection conn);

    Optional<Pago> buscarPorPresupuesto(int idPresupuesto);

    Optional<Pago> buscarPorPresupuesto(int idPresupuesto, Connection conn);

    List<Pago> listarPorEstado(EstadoPago estado);
}
