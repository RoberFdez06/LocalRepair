package com.localrepair.repository;

import com.localrepair.models.Reprogramacion;
import java.sql.Connection;
import java.util.List;

public interface ReprogramacionDAO {

    int insertar(Reprogramacion reprogramacion, Connection conn);

    // Cuántas veces se ha movido ya esa cita. Dentro de la transacción que la tiene bloqueada.
    int contarPorCita(int idCita, Connection conn);

    // Las que el técnico movió con causa justificada, de la más nueva a la más antigua.
    List<Reprogramacion> listarJustificadasDeProfesional(int idProfesional, int limite);
}
