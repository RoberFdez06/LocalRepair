package com.localrepair.repository;

import java.util.List;

import com.localrepair.models.TokenRecuperacion;

public interface TokenRecuperacionDAO {

    int insertar(TokenRecuperacion token);

    // Tokens del usuario sin usar y no caducados (fecha_expiracion posterior a NOW()).
    List<TokenRecuperacion> buscarVigentesPorUsuario(int idUsuario);

    boolean marcarUsado(int idToken);
}
