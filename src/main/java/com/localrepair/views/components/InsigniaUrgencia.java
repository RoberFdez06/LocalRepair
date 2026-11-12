package com.localrepair.views.components;

import com.localrepair.enums.NivelUrgencia;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.function.Supplier;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

/** Etiqueta de urgencia: punto de color y texto (EMERGENCIA rojo, URGENTE_24H naranja, NORMAL verde). */
public class InsigniaUrgencia extends Pastilla {

    public InsigniaUrgencia(NivelUrgencia nivel) {
        actualizar(nivel);
    }

    public void actualizar(NivelUrgencia nivel) {
        configurar(texto(nivel), color(nivel), true);
    }

    public static String texto(NivelUrgencia nivel) {
        return nivel == null ? "-" : nivel.name();
    }

    public static Supplier<Color> color(NivelUrgencia nivel) {
        if (nivel == null) {
            return Tema::gris;
        }
        return switch (nivel) {
            case EMERGENCIA -> Tema::rojoUrgencia;
            case URGENTE_24H -> Tema::naranja;
            case NORMAL -> Tema::verde;
        };
    }

    /** Color de la urgencia para barras laterales u otros adornos. */
    public static Color colorActual(NivelUrgencia nivel) {
        return color(nivel).get();
    }

    /** Renderer para celdas de tabla que contienen un NivelUrgencia. */
    public static TableCellRenderer renderer() {
        return new RendererPastilla() {
            @Override
            protected Pastilla crear(Object valor) {
                return valor instanceof NivelUrgencia n ? new InsigniaUrgencia(n) : null;
            }
        };
    }

    /** Base comun de los renderers de pastillas. */
    abstract static class RendererPastilla extends JPanel implements TableCellRenderer {
        RendererPastilla() {
            super(new FlowLayout(FlowLayout.LEFT, 12, 0));
        }

        protected abstract Pastilla crear(Object valor);

        @Override
        public Component getTableCellRendererComponent(JTable tabla, Object valor, boolean seleccionada,
                                                       boolean foco, int fila, int columna) {
            removeAll();
            setOpaque(true);
            setBackground(seleccionada ? tabla.getSelectionBackground() : tabla.getBackground());
            Pastilla p = crear(valor);
            if (p != null) {
                // Centrado vertical: el FlowLayout no centra, asi que se rellena con borde superior.
                int libre = Math.max(0, tabla.getRowHeight(fila) - p.getPreferredSize().height);
                setBorder(javax.swing.BorderFactory.createEmptyBorder(libre / 2, 0, 0, 0));
                add(p);
            }
            return this;
        }
    }
}
