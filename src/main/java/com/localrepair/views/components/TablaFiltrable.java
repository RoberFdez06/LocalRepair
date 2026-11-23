package com.localrepair.views.components;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.swing.BorderFactory;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;
import javax.swing.JPanel;

/** Tabla de solo lectura con filtro de texto, ordenacion por columnas y cabecera estilizada. */
public class TablaFiltrable extends JPanel {
    private final DefaultTableModel modelo;
    private final JTable tabla;
    private final TableRowSorter<DefaultTableModel> ordenador;
    private final JTextField filtroTexto = new JTextField();
    private Predicate<Object[]> filtroExtra;
    private Consumer<Object[]> alSeleccionar;
    private Consumer<Object[]> alDobleClic;

    public TablaFiltrable(String... columnas) {
        super(new BorderLayout(0, 8));
        setOpaque(false);
        modelo = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
        tabla = new JTable(modelo);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);
        tabla.setShowVerticalLines(false);
        tabla.setRowHeight(44);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.getTableHeader().setPreferredSize(new java.awt.Dimension(10, 34));
        tabla.putClientProperty(FlatClientProperties.STYLE, "showHorizontalLines: true; showVerticalLines: false; intercellSpacing: 0,1");
        tabla.setGridColor(Tema.borde());
        Tema.alCambiar(() -> tabla.setGridColor(Tema.borde()));
        ordenador = new TableRowSorter<>(modelo);
        tabla.setRowSorter(ordenador);
        // Celdas y cabecera alineadas a la izquierda con un margen interior.
        // El renderer por defecto pone un borde de foco claro en la celda: se sustituye por un margen vacío.
        DefaultTableCellRenderer celdas = new DefaultTableCellRenderer() {
            @Override
            public java.awt.Component getTableCellRendererComponent(JTable t, Object valor, boolean sel,
                boolean foco, int fila, int col) {
                super.getTableCellRendererComponent(t, valor, sel, false, fila, col);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                return this;
            }
        };
        tabla.setDefaultRenderer(Object.class, celdas);
        DefaultTableCellRenderer cabecera = (DefaultTableCellRenderer) tabla.getTableHeader().getDefaultRenderer();
        cabecera.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        cabecera.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));

        filtroTexto.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Filtrar...");
        filtroTexto.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, Iconos.buscar(16, Tema::textoTenue));
        filtroTexto.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        filtroTexto.getAccessibleContext().setAccessibleName("Filtrar tabla");
        filtroTexto.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                aplicarFiltro();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                aplicarFiltro();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                aplicarFiltro();
            }
        });

        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && alSeleccionar != null) {
                alSeleccionar.accept(filaSeleccionada());
            }
        });
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && alDobleClic != null && filaSeleccionada() != null) {
                    alDobleClic.accept(filaSeleccionada());
                }
            }
        });
        // Enter sobre una fila equivale al doble clic (navegacion por teclado, RNF-13).
        tabla.getInputMap(WHEN_FOCUSED).put(javax.swing.KeyStroke.getKeyStroke("ENTER"), "abrirFila");
        tabla.getActionMap().put("abrirFila", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (alDobleClic != null && filaSeleccionada() != null) {
                    alDobleClic.accept(filaSeleccionada());
                }
            }
        });

        JScrollPane scroll = new JScrollPane(tabla);
        Scroll.configurar(scroll);
        scroll.setBorder(new BordeTema());
        add(filtroTexto, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
    }

    public JTable getTabla() {
        return tabla;
    }

    public void setPlaceholderFiltro(String texto) {
        filtroTexto.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, texto);
    }

    public void ocultarFiltro() {
        filtroTexto.setVisible(false);
    }

    /** Sustituye el contenido. Las celdas pueden ser enums (para los renderers de insignias). */
    public void setFilas(List<Object[]> filas) {
        modelo.setRowCount(0);
        for (Object[] f : filas) {
            modelo.addRow(f);
        }
    }

    public void limpiar() {
        modelo.setRowCount(0);
    }

    public int getNumeroFilas() {
        return tabla.getRowCount();
    }

    /** Fila seleccionada (valores del modelo) o null si no hay ninguna. */
    public Object[] filaSeleccionada() {
        int vista = tabla.getSelectedRow();
        if (vista < 0) {
            return null;
        }
        int m = tabla.convertRowIndexToModel(vista);
        Object[] fila = new Object[modelo.getColumnCount()];
        for (int c = 0; c < fila.length; c++) {
            fila[c] = modelo.getValueAt(m, c);
        }
        return fila;
    }

    public void setRenderer(int columna, TableCellRenderer renderer) {
        tabla.getColumnModel().getColumn(columna).setCellRenderer(renderer);
    }

    public void setAnchoColumna(int columna, int ancho) {
        tabla.getColumnModel().getColumn(columna).setPreferredWidth(ancho);
    }

    public void setAlSeleccionar(Consumer<Object[]> accion) {
        this.alSeleccionar = accion;
    }

    public void setAlDobleClic(Consumer<Object[]> accion) {
        this.alDobleClic = accion;
    }

    /** Filtro adicional (por ejemplo por urgencia) que se combina con el de texto. */
    public void setFiltroExtra(Predicate<Object[]> filtro) {
        this.filtroExtra = filtro;
        aplicarFiltro();
    }

    private void aplicarFiltro() {
        String texto = filtroTexto.getText().trim().toLowerCase();
        ordenador.setRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entrada) {
                Object[] fila = new Object[entrada.getValueCount()];
                StringBuilder todo = new StringBuilder();
                for (int i = 0; i < fila.length; i++) {
                    fila[i] = entrada.getValue(i);
                    todo.append(fila[i]).append(' ');
                }
                boolean coincideTexto = texto.isEmpty() || todo.toString().toLowerCase().contains(texto);
                return coincideTexto && (filtroExtra == null || filtroExtra.test(fila));
            }
        });
    }
}
