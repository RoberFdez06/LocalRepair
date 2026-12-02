package com.localrepair.repository;

import java.util.List;
import java.util.Optional;

import com.localrepair.models.CategoriaServicio;

public interface CategoriaDAO {

    int insertar(CategoriaServicio categoria);

    boolean actualizar(CategoriaServicio categoria);

    // Borrado atómico: no borra si hay acreditaciones (la FK las borraría en cascada). Devuelve false si no
    // borró ninguna fila (no existe o tiene acreditaciones). Lanza ReferencedEntityException si hay solicitudes.
    boolean eliminarSinAcreditaciones(int idCategoria);

    Optional<CategoriaServicio> buscarPorId(int idCategoria);

    Optional<CategoriaServicio> buscarPorNombre(String nombre);

    List<CategoriaServicio> listar();
}
