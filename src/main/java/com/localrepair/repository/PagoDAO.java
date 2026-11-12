package com.localrepair.repository;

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

    Optional<Pago> buscarPorPresupuesto(int idPresupuesto);

    Optional<Pago> buscarPorPresupuesto(int idPresupuesto, Connection conn);

    List<Pago> listarPorEstado(EstadoPago estado);
}
