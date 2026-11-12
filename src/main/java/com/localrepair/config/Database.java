package com.localrepair.config;

import com.localrepair.exceptions.LocalRepairException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class Database {
    private static final Logger LOG = LoggerConfig.getLogger(Database.class);

    private Database() {
    }

    // Cada llamada abre una conexión nueva; quien la pide la cierra (try-with-resources).
    public static Connection getConnection() {
        try {
            return DriverManager.getConnection(AppConfig.getDbUrl(), AppConfig.getDbUser(), AppConfig.getDbPassword());
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Fallo al conectar con la base de datos (SQLState " + e.getSQLState() + ", codigo " + e.getErrorCode() + ")");
            throw new LocalRepairException(
                "No se pudo conectar con la base de datos. Comprueba que MySQL está en marcha.", e);
        }
    }

    public static boolean probarConexion() {
        try (Connection c = getConnection()) {
            return c.isValid(2);
        } catch (SQLException | LocalRepairException e) {
            return false;
        }
    }
}
