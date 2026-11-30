package com.localrepair.repository;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

import com.localrepair.enums.RolUsuario;
import com.localrepair.models.Usuario;

public interface UsuarioDAO {

    // Devuelve el id generado y lo deja también en el objeto.
    int insertar(Usuario usuario);

    int insertar(Usuario usuario, Connection conn);

    Optional<Usuario> buscarPorEmail(String email);

    Optional<Usuario> buscarPorId(int idUsuario);

    boolean existeEmail(String email);

    // Recibe el NIF ya normalizado.
    boolean existeNif(String nif);

    List<Usuario> listar();

    List<Usuario> listarPorRol(RolUsuario rol);

    boolean actualizarActivo(int idUsuario, boolean activo);

    boolean actualizarActivo(int idUsuario, boolean activo, Connection conn);

    boolean actualizarPassword(int idUsuario, String passwordHash);

    // Cambia nombre, apellidos y email.
    boolean actualizarDatos(Usuario usuario);
}
