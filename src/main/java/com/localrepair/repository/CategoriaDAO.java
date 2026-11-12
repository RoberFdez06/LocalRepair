package com.localrepair.repository;

import java.util.List;
import java.util.Optional;

import com.localrepair.models.CategoriaServicio;

public interface CategoriaDAO {

    int insertar(CategoriaServicio categoria);

    boolean actualizar(CategoriaServicio categoria);

    boolean eliminar(int idCategoria);

    Optional<CategoriaServicio> buscarPorId(int idCategoria);

    Optional<CategoriaServicio> buscarPorNombre(String nombre);

    List<CategoriaServicio> listar();
}
