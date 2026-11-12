package com.localrepair.controllers;

import com.localrepair.config.LoggerConfig;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.exceptions.ValidationException;
import java.util.List;
import java.util.function.Supplier;
import java.util.logging.Logger;

// Resultado de una llamada del controlador a un servicio. La vista solo mira ok, valor y mensaje.
// camposInvalidos trae los campos a resaltar en rojo cuando falla una validación.
public record Resultado<T>(boolean ok, T valor, String mensaje, List<String> camposInvalidos) {
    private static final Logger LOG = LoggerConfig.getLogger(Resultado.class);
    private static final String ERROR_INESPERADO = "Ha ocurrido un error inesperado. Inténtalo de nuevo.";

    public static <T> Resultado<T> ok(T valor) {
        return new Resultado<>(true, valor, null, List.of());
    }

    public static <T> Resultado<T> ok(T valor, String mensaje) {
        return new Resultado<>(true, valor, mensaje, List.of());
    }

    public static <T> Resultado<T> error(String mensaje) {
        return new Resultado<>(false, null, mensaje, List.of());
    }

    public static <T> Resultado<T> error(String mensaje, List<String> campos) {
        return new Resultado<>(false, null, mensaje, List.copyOf(campos));
    }

    public boolean esFallo() {
        return !ok;
    }

    public static <T> Resultado<T> ejecutar(Supplier<T> accion) {
        try {
            return ok(accion.get());
        } catch (ValidationException e) {
            return error(e.getMessage(), e.getCampos());
        } catch (LocalRepairException e) {
            return error(e.getMessage());
        } catch (RuntimeException e) {
            LOG.severe("Error inesperado: " + e.getClass().getName());
            return error(ERROR_INESPERADO);
        }
    }

    public static Resultado<Void> ejecutarVoid(Runnable accion) {
        return ejecutar(() -> {
            accion.run();
            return null;
        });
    }
}
