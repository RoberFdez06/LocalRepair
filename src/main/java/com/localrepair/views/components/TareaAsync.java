package com.localrepair.views.components;

import com.localrepair.controllers.Resultado;
import java.awt.Component;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.SwingWorker;
import javax.swing.Timer;

/**
 * Ejecuta una llamada a un controlador fuera del hilo de eventos con SwingWorker.
 * Si tarda mas de 300 ms muestra un dialogo de carga; el resultado vuelve en el hilo de eventos.
 */
public final class TareaAsync {
    private static final int RETARDO_MS = 300;
    private static final String ERROR_GENERICO = "Ha ocurrido un error inesperado. Inténtalo de nuevo.";

    private TareaAsync() {
    }

    /** Con dialogo de carga si la operacion supera los 300 ms. */
    public static <T> void ejecutar(Component padre, String mensaje, Supplier<Resultado<T>> tarea,
                                    Consumer<Resultado<T>> alTerminar) {
        DialogoCarga dialogo = new DialogoCarga(padre, mensaje);
        Timer temporizador = new Timer(RETARDO_MS, e -> dialogo.setVisible(true));
        temporizador.setRepeats(false);
        lanzar(tarea, alTerminar, temporizador, dialogo);
    }

    /** Sin dialogo (refrescos en segundo plano, contadores). */
    public static <T> void ejecutarSilencioso(Supplier<Resultado<T>> tarea, Consumer<Resultado<T>> alTerminar) {
        lanzar(tarea, alTerminar, null, null);
    }

    private static <T> void lanzar(Supplier<Resultado<T>> tarea, Consumer<Resultado<T>> alTerminar,
                                   Timer temporizador, DialogoCarga dialogo) {
        SwingWorker<Resultado<T>, Void> worker = new SwingWorker<>() {
            @Override
            protected Resultado<T> doInBackground() {
                return tarea.get();
            }

            @Override
            protected void done() {
                if (temporizador != null) {
                    temporizador.stop();
                }
                if (dialogo != null) {
                    dialogo.dispose();
                }
                Resultado<T> resultado;
                try {
                    resultado = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    resultado = new Resultado<>(false, null, ERROR_GENERICO, List.of());
                } catch (ExecutionException e) {
                    resultado = new Resultado<>(false, null, ERROR_GENERICO, List.of());
                }
                if (alTerminar != null) {
                    alTerminar.accept(resultado);
                }
            }
        };
        if (temporizador != null) {
            temporizador.start();
        }
        worker.execute();
    }
}
