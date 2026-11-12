package com.localrepair.repository;

import java.util.List;
import java.util.Optional;

import com.localrepair.models.Vivienda;

public interface ViviendaDAO {

    int insertar(Vivienda vivienda);

    boolean actualizar(Vivienda vivienda);

    boolean eliminar(int idVivienda);

    Optional<Vivienda> buscarPorId(int idVivienda);

    List<Vivienda> listarPorCliente(int idCliente);
}
