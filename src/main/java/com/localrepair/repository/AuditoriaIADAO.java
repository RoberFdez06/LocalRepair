package com.localrepair.repository;

import java.util.List;

import com.localrepair.enums.TipoOperacionIA;
import com.localrepair.models.AuditoriaIA;

public interface AuditoriaIADAO {

    int insertar(AuditoriaIA auditoria);

    // Los más recientes primero.
    List<AuditoriaIA> listar(int limite);

    // Porcentaje (0 a 100) de interacciones aceptadas por el usuario; 0 si no hay registros.
    double tasaAceptacion();

    // El usuario acepta o rechaza la sugerencia después de guardar el registro.
    boolean actualizarAceptado(int idAuditoria, boolean aceptado);

    // Marca la última interacción de ese usuario y tipo. Devuelve false si el usuario aún no tiene ninguna.
    boolean marcarUltima(int idUsuario, TipoOperacionIA tipo, boolean aceptado);
}
