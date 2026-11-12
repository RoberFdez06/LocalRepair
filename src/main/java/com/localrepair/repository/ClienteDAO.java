package com.localrepair.repository;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

import com.localrepair.models.Cliente;

public interface ClienteDAO {

    // El usuario ya debe existir: usa su idUsuario como id_cliente.
    void insertar(Cliente cliente);

    void insertar(Cliente cliente, Connection conn);

    // Devuelve el cliente con los datos de usuario incluidos.
    Optional<Cliente> buscarPorId(int idCliente);

    // Actualiza teléfono y dirección principal.
    boolean actualizar(Cliente cliente);

    List<Cliente> listar();
}
