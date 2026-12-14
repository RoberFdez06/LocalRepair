package com.localrepair.views.components;

import java.awt.Component;
import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;

/** Dialogos estandar en espanol: exito, error, aviso y confirmacion. */
public final class Dialogos {
    private static final String[] OPCIONES_ACEPTAR = {"Aceptar"};
    private static final String[] OPCIONES_CONFIRMAR = {"Aceptar", "Cancelar"};

    private Dialogos() {
    }

    public static void exito(Component padre, String mensaje) {
        mostrar(padre, "Operación completada", mensaje, Iconos.checkCirculo(32, Tema::verde));
    }

    public static void error(Component padre, String mensaje) {
        mostrar(padre, "Error", mensaje, Iconos.error(32, Tema::rojoUrgencia));
    }

    public static void aviso(Component padre, String mensaje) {
        mostrar(padre, "Aviso", mensaje, Iconos.aviso(32, Tema::naranja));
    }

    public static void info(Component padre, String titulo, String mensaje) {
        mostrar(padre, titulo, mensaje, Iconos.info(32, Tema::acento));
    }

    /** Devuelve true si el usuario pulsa "Aceptar" (Enter) y false con "Cancelar" o Esc. */
    public static boolean confirmar(Component padre, String titulo, String mensaje) {
        int r = JOptionPane.showOptionDialog(padre, mensaje, titulo, JOptionPane.DEFAULT_OPTION,
            JOptionPane.QUESTION_MESSAGE, Iconos.pregunta(32, Tema::acento), OPCIONES_CONFIRMAR, OPCIONES_CONFIRMAR[0]);
        return r == 0;
    }

    /** Pide un texto. Devuelve null si se cancela. */
    public static String pedirTexto(Component padre, String titulo, String mensaje) {
        Object r = JOptionPane.showInputDialog(padre, mensaje, titulo, JOptionPane.PLAIN_MESSAGE,
            Iconos.pregunta(32, Tema::acento), null, null);
        return r == null ? null : r.toString();
    }

    /** Pide elegir una opcion de una lista. Devuelve su posicion o -1 si se cancela. */
    public static int elegir(Component padre, String titulo, String mensaje, String[] opciones) {
        JComboBox<String> combo = new JComboBox<>(opciones);
        Object[] contenido = {mensaje, combo};
        int r = JOptionPane.showOptionDialog(padre, contenido, titulo, JOptionPane.DEFAULT_OPTION,
            JOptionPane.QUESTION_MESSAGE, Iconos.pregunta(32, Tema::acento), OPCIONES_CONFIRMAR, OPCIONES_CONFIRMAR[0]);
        return r == 0 ? combo.getSelectedIndex() : -1;
    }

    private static void mostrar(Component padre, String titulo, String mensaje, Icon icono) {
        JOptionPane.showOptionDialog(padre, mensaje, titulo, JOptionPane.DEFAULT_OPTION,
            JOptionPane.PLAIN_MESSAGE, icono, OPCIONES_ACEPTAR, OPCIONES_ACEPTAR[0]);
    }
}
