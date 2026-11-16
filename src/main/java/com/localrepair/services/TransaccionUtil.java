package com.localrepair.services;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.exceptions.LocalRepairException;

// Ayudas para las transacciones que abren los servicios. El commit lo hace siempre el servicio;
// aquí están el commit, el rollback y el cierre, que se repiten igual en todos.
// Patrón de uso:
//   Connection c = TransaccionUtil.abrir();
//   try { ...; TransaccionUtil.commit(c); }
//   catch (RuntimeException e) { TransaccionUtil.rollback(c); throw e; }
//   finally { TransaccionUtil.cerrar(c); }
final class TransaccionUtil {

    private static final Logger LOG = LoggerConfig.getLogger(TransaccionUtil.class);

    // Conexiones cuyo commit ya se hizo. Si al cerrar una conexión no está aquí, se deshace lo pendiente.
    private static final Set<Connection> CONFIRMADAS = ConcurrentHashMap.newKeySet();

    // De dónde salen las conexiones. Las pruebas unitarias lo cambian por una conexión falsa (sin MySQL).
    static Supplier<Connection> proveedorConexion = Database::getConnection;

    private TransaccionUtil() {
    }

    // Abre una conexión con autoCommit desactivado.
    static Connection abrir() {
        Connection c = proveedorConexion.get();
        try {
            c.setAutoCommit(false);
            return c;
        } catch (SQLException e) {
            cerrarConexion(c);
            throw new LocalRepairException("No se pudo iniciar la operación en la base de datos.", e);
        }
    }

    static void commit(Connection c) {
        try {
            c.commit();
            CONFIRMADAS.add(c);
        } catch (SQLException e) {
            throw new LocalRepairException("No se pudo confirmar la operación en la base de datos.", e);
        }
    }

    static void rollback(Connection c) {
        try {
            c.rollback();
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "Fallo al deshacer la transacción (SQLState " + e.getSQLState() + ")");
        }
    }

    // Si no hubo commit (por ejemplo, un return antes de tiempo), se hace rollback antes de cerrar.
    // No se vuelve a poner autoCommit a true: con la transacción abierta eso haría un commit implícito.
    static void cerrar(Connection c) {
        try {
            if (!CONFIRMADAS.remove(c)) {
                rollback(c);
            }
        } finally {
            cerrarConexion(c);
        }
    }

    private static void cerrarConexion(Connection c) {
        try {
            c.close();
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Fallo al cerrar la conexión (SQLState " + e.getSQLState() + ")");
        }
    }
}
