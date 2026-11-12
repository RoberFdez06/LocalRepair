package com.localrepair.views.admin;

import com.localrepair.views.components.Estrellas;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Pastilla;
import com.localrepair.views.components.Tema;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

/** Piezas pequenas que comparten los paneles de administracion: cabecera, celdas de tabla y fechas. */
final class CeldasAdmin {
    static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    static final DateTimeFormatter FECHA_CORTA = DateTimeFormatter.ofPattern("dd/MM");

    private CeldasAdmin() {
    }

    /** Pastilla con un texto y color cualquiera (el color nunca va solo: lleva texto). */
    static final class PastillaTexto extends Pastilla {
        PastillaTexto(String texto, Supplier<Color> color) {
            configurar(texto, color, false);
        }
    }

    /** Celda de estado con texto y color. */
    record EstadoCelda(String texto, Supplier<Color> color) {
        @Override
        public String toString() {
            return texto;
        }
    }

    /** Celda con nombre y una linea pequena debajo (rol, NIF...). */
    record DosLineas(String principal, String secundaria) {
        @Override
        public String toString() {
            return principal + " " + secundaria;
        }
    }

    /** Celda con una puntuacion media en estrellas (null = sin valorar). */
    record Valoracion(BigDecimal media) {
        @Override
        public String toString() {
            return media == null ? "-" : media.toPlainString();
        }
    }

    /** Cabecera de pagina: codigo V-xx, titulo y subtitulo (que el panel puede cambiar). */
    static JComponent cabecera(String codigo, String titulo, Etiqueta subtitulo) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        Etiqueta lblCodigo = Etiqueta.codigo(codigo);
        Etiqueta lblTitulo = Etiqueta.titulo(titulo);
        lblCodigo.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblTitulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(lblCodigo);
        p.add(lblTitulo);
        p.add(subtitulo);
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 14, 0));
        return p;
    }

    static TableCellRenderer rendererEstado() {
        return (tabla, valor, sel, foco, fila, col) -> envolver(tabla, sel,
            valor instanceof EstadoCelda e ? new PastillaTexto(e.texto(), e.color()) : null);
    }

    static TableCellRenderer rendererDosLineas() {
        return (tabla, valor, sel, foco, fila, col) -> {
            JPanel p = new JPanel();
            p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
            p.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
            p.setBackground(fondoFila(tabla, sel));
            if (valor instanceof DosLineas d) {
                p.add(new Etiqueta(d.principal(), Etiqueta.Estilo.NEGRITA));
                p.add(Etiqueta.codigo(d.secundaria()));
            }
            return p;
        };
    }

    static TableCellRenderer rendererValoracion() {
        return (tabla, valor, sel, foco, fila, col) -> {
            JPanel p = new JPanel();
            p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
            p.setBorder(BorderFactory.createEmptyBorder(11, 6, 0, 6));
            p.setBackground(fondoFila(tabla, sel));
            if (valor instanceof Valoracion v && v.media() != null && v.media().signum() > 0) {
                Estrellas e = new Estrellas(v.media().doubleValue());
                p.add(e);
                p.add(javax.swing.Box.createHorizontalStrut(6));
                p.add(new Etiqueta(v.media().setScale(1, java.math.RoundingMode.HALF_UP).toPlainString(),
                    Etiqueta.Estilo.NEGRITA));
            } else {
                p.add(new Etiqueta("Sin valorar", Etiqueta.Estilo.TENUE));
            }
            return p;
        };
    }

    private static Component envolver(JTable tabla, boolean sel, Pastilla pastilla) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 9));
        p.setBackground(fondoFila(tabla, sel));
        if (pastilla != null) {
            p.add(pastilla);
        }
        return p;
    }

    private static Color fondoFila(JTable tabla, boolean sel) {
        return sel ? tabla.getSelectionBackground() : tabla.getBackground();
    }

    /** Texto relativo: "hace 2 h", "ayer", "hace 3 dias". */
    static String haceCuanto(LocalDateTime fecha) {
        if (fecha == null) {
            return "-";
        }
        Duration d = Duration.between(fecha, LocalDateTime.now());
        long min = Math.max(0, d.toMinutes());
        if (min < 60) {
            return "hace " + Math.max(1, min) + " min";
        }
        long horas = d.toHours();
        if (horas < 24) {
            return "hace " + horas + " h";
        }
        long dias = d.toDays();
        return dias == 1 ? "ayer" : "hace " + dias + " días";
    }

    static String fecha(LocalDateTime f) {
        return f == null ? "-" : f.format(FECHA_HORA);
    }

    /** Caja de color suave con texto (aviso de RN-04, vacio, etc.). */
    static JComponent caja(Supplier<Color> color, JComponent contenido) {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                g.setColor(Tema.conAlfa(color.get(), 30));
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g.setColor(Tema.conAlfa(color.get(), 120));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            }
        };
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        p.add(contenido, BorderLayout.CENTER);
        return p;
    }
}
