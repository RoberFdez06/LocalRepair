package com.localrepair.views.profesional;

import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Tema;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.LocalDateTime;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Pequenas utilidades de presentacion comunes a las vistas del profesional. Sin logica de negocio. */
final class AyudaVista {
    private static final Locale ES = new Locale("es", "ES");

    private AyudaVista() {
    }

    static JButton boton(String texto, boolean principal) {
        JButton b = new JButton(texto);
        if (principal) {
            destacar(b);
        } else {
            com.localrepair.views.components.Botones.secundario(b);
        }
        return b;
    }

    /** Boton de accion principal: colores de boton por defecto del tema (azul con texto blanco). */
    static void destacar(JButton b) {
        b.putClientProperty(com.formdev.flatlaf.FlatClientProperties.STYLE,
            "background: $Button.default.background; foreground: $Button.default.foreground;"
                + " borderColor: $Button.default.borderColor; hoverBackground: lighten($Button.default.background, 6%);"
                + " pressedBackground: darken($Button.default.background, 6%)");
    }

    /**
     * Texto HTML que se ajusta a un ancho fisico en pixeles. FlatLaf escala los pixeles del HTML con la
     * pantalla, asi que se divide entre el factor de escala para que el texto no se salga de su caja.
     */
    static String html(String texto, int anchoFisico) {
        String cuerpo = escapar(texto);
        // Se mide con una etiqueta: el ancho real que sale por cada pixel CSS indicado.
        JLabel medida = new JLabel("<html><body style='width:" + anchoFisico + "px'>" + cuerpo + "</body></html>");
        float factor = Math.max(1f, medida.getPreferredSize().width / (float) anchoFisico);
        int css = Math.round(anchoFisico / factor);
        return "<html><body style='width:" + css + "px'>" + cuerpo + "</body></html>";
    }

    /** Panel para meter en un JScrollPane que siempre ocupa el ancho visible (sin barra horizontal). */
    static class PanelDesplazable extends JPanel implements javax.swing.Scrollable {
        PanelDesplazable(java.awt.LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle r, int orientacion, int direccion) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle r, int orientacion, int direccion) {
            return 96;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /** Importe con coma decimal y simbolo de euro (solo formato de pantalla). */
    static String euros(BigDecimal valor) {
        NumberFormat f = NumberFormat.getNumberInstance(ES);
        f.setMinimumFractionDigits(2);
        f.setMaximumFractionDigits(2);
        return f.format(valor == null ? BigDecimal.ZERO : valor) + " €";
    }

    static String hace(LocalDateTime fecha) {
        if (fecha == null) {
            return "";
        }
        Duration d = Duration.between(fecha.atZone(ZoneId.systemDefault()), ZonedDateTime.now());
        long min = Math.max(0, d.toMinutes());
        if (min < 60) {
            return "hace " + min + " min";
        }
        if (min < 60 * 24) {
            return "hace " + (min / 60) + " h";
        }
        return "hace " + (min / (60 * 24)) + " d";
    }

    static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }

    /** Cabecera de pantalla: titulo y subtitulo, con un componente opcional a la derecha. */
    static JPanel cabecera(Etiqueta titulo, Etiqueta subtitulo, Component derecha) {
        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new javax.swing.BoxLayout(textos, javax.swing.BoxLayout.Y_AXIS));
        for (JComponent c : new JComponent[] {titulo, subtitulo}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            textos.add(c);
        }
        titulo.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(textos, BorderLayout.CENTER);
        if (derecha != null) {
            JPanel d = new JPanel(new BorderLayout());
            d.setOpaque(false);
            d.add(derecha, BorderLayout.NORTH);
            p.add(d, BorderLayout.EAST);
        }
        p.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
        return p;
    }

    static Component espacio(int alto) {
        return Box.createVerticalStrut(alto);
    }

    static Etiqueta seccion(String texto) {
        Etiqueta e = Etiqueta.seccion(texto.toUpperCase(ES));
        e.setAlignmentX(Component.LEFT_ALIGNMENT);
        return e;
    }

    static BigDecimal aDecimal(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(texto.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static String decimalATexto(BigDecimal v) {
        return v == null ? "" : v.stripTrailingZeros().toPlainString();
    }

    /** Papelera dibujada con vectores (no hay una en Iconos). */
    static javax.swing.Icon papelera(int tam) {
        return new javax.swing.Icon() {
            @Override
            public void paintIcon(Component c, java.awt.Graphics g0, int x, int y) {
                java.awt.Graphics2D g = (java.awt.Graphics2D) g0.create();
                g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                g.translate(x, y);
                g.scale(tam / 24.0, tam / 24.0);
                g.setColor(Tema.textoTenue());
                g.setStroke(new java.awt.BasicStroke(1.8f, java.awt.BasicStroke.CAP_ROUND,
                    java.awt.BasicStroke.JOIN_ROUND));
                g.draw(new java.awt.geom.Line2D.Double(4, 7, 20, 7));
                g.draw(new java.awt.geom.Line2D.Double(9, 7, 9, 4));
                g.draw(new java.awt.geom.Line2D.Double(9, 4, 15, 4));
                g.draw(new java.awt.geom.Line2D.Double(15, 4, 15, 7));
                g.draw(new java.awt.geom.RoundRectangle2D.Double(6, 7, 12, 14, 3, 3));
                g.draw(new java.awt.geom.Line2D.Double(10, 11, 10, 17));
                g.draw(new java.awt.geom.Line2D.Double(14, 11, 14, 17));
                g.dispose();
            }

            @Override
            public int getIconWidth() {
                return tam;
            }

            @Override
            public int getIconHeight() {
                return tam;
            }
        };
    }
}
