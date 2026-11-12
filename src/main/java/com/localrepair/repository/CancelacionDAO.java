package com.localrepair.repository;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;

import com.localrepair.models.Cancelacion;

public interface CancelacionDAO {

    int insertar(Cancelacion cancelacion, Connection conn);

    // Cancelaciones no justificadas hechas por ese profesional desde la fecha indicada (RN-04).
    int contarInjustificadasProfesionalDesde(int idProfesional, LocalDateTime desde);

    int contarInjustificadasProfesionalDesde(int idProfesional, LocalDateTime desde, Connection conn);

    List<Cancelacion> listarPorSolicitud(int idSolicitud);
}
