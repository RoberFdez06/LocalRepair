package com.localrepair.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public final class LoggerConfig {
    private static final String ARCHIVO = "logs/localrepair.log";
    private static Handler handler;

    private LoggerConfig() {
    }

    public static synchronized Logger getLogger(Class<?> clase) {
        Logger logger = Logger.getLogger(clase.getName());
        if (handler == null) {
            iniciar();
        }
        if (handler != null && logger.getHandlers().length == 0) {
            logger.addHandler(handler);
            logger.setUseParentHandlers(false);
        }
        return logger;
    }

    private static void iniciar() {
        try {
            Files.createDirectories(Path.of("logs"));
            handler = new FileHandler(ARCHIVO, true);
            handler.setEncoding("UTF-8");
            handler.setFormatter(new Formatter() {
                @Override
                public String format(LogRecord r) {
                    String nombre = r.getLoggerName();
                    return String.format("%1$tF %1$tT %2$-7s %3$s - %4$s%n", r.getMillis(), r.getLevel(),
                        nombre.substring(nombre.lastIndexOf('.') + 1), formatMessage(r));
                }
            });
            handler.setLevel(Level.ALL);
        } catch (IOException e) {
            // Sin archivo de log se usa la consola por defecto de java.util.logging.
            handler = null;
        }
    }
}
