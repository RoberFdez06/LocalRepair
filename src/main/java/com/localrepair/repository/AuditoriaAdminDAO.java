package com.localrepair.repository;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.localrepair.models.AuditoriaAdmin;

public interface AuditoriaAdminDAO {

    int insertar(AuditoriaAdmin auditoria);

    int insertar(AuditoriaAdmin auditoria, Connection conn);

    // Los más recientes primero.
    List<AuditoriaAdmin> listar(int limite);

    // Fecha del último registro con esa acción sobre ese usuario (por ejemplo, su última reactivación).
    Optional<LocalDateTime> ultimaFechaAccion(int idUsuarioAfectado, String accion);
}
