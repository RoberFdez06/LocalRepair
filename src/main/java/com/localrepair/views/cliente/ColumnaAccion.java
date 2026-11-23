package com.localrepair.views.cliente;

import com.localrepair.views.components.Botones;
import com.localrepair.views.components.TablaFiltrable;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

/** Columna de tabla con un boton por fila. El valor de la celda es el objeto de la fila. */
final class ColumnaAccion {
    private ColumnaAccion() {
    }

    /**
     * @param textoBoton texto del boton para cada fila (null = sin boton)
     * @param destacado  true si el boton de esa fila va en azul
     * @param accion     se ejecuta al pulsar el boton de la fila
     */
    static void instalar(TablaFiltrable tabla, int columna, Function<Object, String> textoBoton,
                         Function<Object, Boolean> destacado, Consumer<Object> accion) {
        JTable t = tabla.getTabla();
        JButton boton = new JButton();
        boton.setFocusable(false);
        boton.setMargin(new Insets(3, 12, 3, 12));
        // El renderer es un componente para que JTable.updateUI lo actualice al cambiar de tema.
        class Celda extends JPanel implements TableCellRenderer {
            Celda() {
                // GridBagLayout sin relleno: el boton conserva su tamaño natural y queda centrado en vertical.
                super(new GridBagLayout());
                GridBagConstraints pos = new GridBagConstraints();
                pos.anchor = GridBagConstraints.WEST;
                pos.weightx = 1;
                pos.insets = new Insets(0, 12, 0, 12);
                add(boton, pos);
            }

            @Override
            public java.awt.Component getTableCellRendererComponent(JTable tb, Object valor, boolean sel,
                                                                    boolean foco, int fila, int col) {
                setBackground(sel ? tb.getSelectionBackground() : tb.getBackground());
                String texto = textoBoton.apply(valor);
                boton.setVisible(texto != null);
                if (texto != null) {
                    boton.setText(texto);
                    if (destacado.apply(valor)) {
                        Botones.primario(boton);
                    } else {
                        Botones.secundario(boton);
                    }
                }
                return this;
            }
        }
        tabla.setRenderer(columna, new Celda());
        t.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int fila = t.rowAtPoint(e.getPoint());
                int col = t.columnAtPoint(e.getPoint());
                if (fila < 0 || col < 0 || t.convertColumnIndexToModel(col) != columna) {
                    return;
                }
                Object valor = t.getModel().getValueAt(t.convertRowIndexToModel(fila), columna);
                if (textoBoton.apply(valor) != null) {
                    accion.accept(valor);
                }
            }
        });
    }
}
