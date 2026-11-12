package com.localrepair.repository;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.localrepair.models.Cancelacion;

public interface CancelacionDAO {

    int insertar(Cancelacion cancelacion, Connection conn);

    // Cancelaciones no justificadas hechas por ese profesional desde la fecha indicada (RN-04).
    int contarInjustificadasProfesionalDesde(int idProfesional, LocalDateTime desde);

    int contarInjustificadasProfesionalDesde(int idProfesional, LocalDateTime desde, Connection conn);

    List<Cancelacion> listarPorSolicitud(int idSolicitud);

    Optional<Cancelacion> buscarPorId(int idCancelacion);

    // Cancelaciones hechas por ese profesional, más recientes primero.
    List<Cancelacion> listarPorProfesional(int idProfesional, int limite);

    // RF-18: el administrador corrige si la cancelación fue justificada.
    boolean actualizarJustificada(int idCancelacion, boolean justificada, Connection conn);
}
