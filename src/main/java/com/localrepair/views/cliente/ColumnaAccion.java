package com.localrepair.views.cliente;

import com.localrepair.views.components.TablaFiltrable;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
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
        JLabel vacio = new JLabel();
        vacio.setBorder(new EmptyBorder(0, 0, 0, 0));
        TableCellRenderer renderer = (tb, valor, sel, foco, fila, col) -> {
            String texto = textoBoton.apply(valor);
            if (texto == null) {
                return vacio;
            }
            boton.setText(texto);
            if (destacado.apply(valor)) {
                Formato.primario(boton);
            } else {
                boton.putClientProperty(com.formdev.flatlaf.FlatClientProperties.STYLE, null);
            }
            return boton;
        };
        tabla.setRenderer(columna, renderer);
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
