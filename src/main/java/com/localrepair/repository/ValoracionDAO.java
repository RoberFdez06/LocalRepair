package com.localrepair.repository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;

import com.localrepair.models.Valoracion;

public interface ValoracionDAO {

    int insertar(Valoracion valoracion);

    int insertar(Valoracion valoracion, Connection conn);

    // Las n más recientes primero.
    List<Valoracion> ultimasDelProfesional(int idProfesional, int n);

    List<Valoracion> listarPorProfesional(int idProfesional);

    // Valoraciones escritas por un cliente, más recientes primero.
    List<Valoracion> listarPorCliente(int idCliente);

    boolean existePorSolicitud(int idSolicitud);

    // Media de puntuaciones del profesional; 0 si no tiene ninguna.
    BigDecimal promedioDelProfesional(int idProfesional);

    BigDecimal promedioDelProfesional(int idProfesional, Connection conn);
}
