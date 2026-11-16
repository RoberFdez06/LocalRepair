package com.localrepair.services;

import java.lang.reflect.Proxy;
import java.sql.Connection;

// Conexión de mentira para probar los servicios sin MySQL.
// Solo apunta si se llamó a commit, rollback y close; los DAOs falsos no la usan para nada más.
final class ConexionFalsa {

    int commits;
    int rollbacks;
    boolean cerrada;
    int abiertas;

    // Pone esta conexión como origen de TransaccionUtil. Hay que llamar a restaurar() al terminar.
    void instalar() {
        TransaccionUtil.proveedorConexion = () -> {
            abiertas++;
            return crear();
        };
    }

    static void restaurar() {
        TransaccionUtil.proveedorConexion = com.localrepair.config.Database::getConnection;
    }

    private Connection crear() {
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
            new Class<?>[] {Connection.class}, (proxy, metodo, args) -> {
                switch (metodo.getName()) {
                    case "commit" -> commits++;
                    case "rollback" -> rollbacks++;
                    case "close" -> cerrada = true;
                    case "hashCode" -> {
                        return System.identityHashCode(proxy);
                    }
                    case "equals" -> {
                        return proxy == args[0];
                    }
                    case "toString" -> {
                        return "ConexionFalsa";
                    }
                    default -> {
                        // setAutoCommit y similares: no hacen nada.
                    }
                }
                Class<?> tipo = metodo.getReturnType();
                if (tipo == boolean.class) {
                    return false;
                }
                if (tipo == int.class) {
                    return 0;
                }
                return null;
            });
    }
}
