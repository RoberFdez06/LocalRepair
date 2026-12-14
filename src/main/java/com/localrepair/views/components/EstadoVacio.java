package com.localrepair.views.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Pantalla vacía: icono vectorial, título, frase corta y un botón de acción. Usa los colores del tema. */
public class EstadoVacio extends JPanel {
    private static final int TAM_ICONO = 72;

    public EstadoVacio(Icon icono, String titulo, String frase, String textoBoton, Runnable accion) {
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(36, 16, 36, 16));

        JLabel lblIcono = new JLabel(icono);
        centrar(lblIcono);
        add(lblIcono);
        add(Box.createVerticalStrut(14));

        Etiqueta lblTitulo = Etiqueta.titulo(titulo);
        lblTitulo.setHorizontalAlignment(JLabel.CENTER);
        centrar(lblTitulo);
        add(lblTitulo);
        add(Box.createVerticalStrut(6));

        Etiqueta lblFrase = Etiqueta.tenue("<html><div style='text-align:center;width:300px'>" + frase + "</div></html>");
        lblFrase.setHorizontalAlignment(JLabel.CENTER);
        centrar(lblFrase);
        add(lblFrase);
        add(Box.createVerticalStrut(18));

        JButton boton = new JButton(textoBoton);
        Botones.primario(boton);
        boton.addActionListener(e -> accion.run());
        centrar(boton);
        add(boton);
    }

    private static void centrar(JComponent c) {
        c.setAlignmentX(Component.CENTER_ALIGNMENT);
    }

    /** Casa con puerta: aún no hay viviendas. */
    public static Icon iconoCasa() {
        return new IconoGrande() {
            @Override
            void pintar(Graphics2D g, Color suave, Color fuerte) {
                g.setColor(suave);
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D tejado = new Path2D.Double();
                tejado.moveTo(6, 33);
                tejado.lineTo(36, 8);
                tejado.lineTo(66, 33);
                g.draw(tejado);
                Path2D paredes = new Path2D.Double();
                paredes.moveTo(14, 28);
                paredes.lineTo(14, 62);
                paredes.lineTo(58, 62);
                paredes.lineTo(58, 28);
                g.draw(paredes);
                g.setColor(fuerte);
                g.draw(new RoundRectangle2D.Double(30, 42, 12, 20, 4, 4));
                g.fill(new Ellipse2D.Double(38, 51, 2.6, 2.6));
            }
        };
    }

    /** Libro abierto con una hoja en blanco: la vivienda aún no tiene intervenciones. */
    public static Icon iconoLibro() {
        return new IconoGrande() {
            @Override
            void pintar(Graphics2D g, Color suave, Color fuerte) {
                g.setColor(suave);
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D izq = new Path2D.Double();
                izq.moveTo(36, 16);
                izq.curveTo(28, 10, 16, 10, 8, 13);
                izq.lineTo(8, 56);
                izq.curveTo(16, 53, 28, 53, 36, 59);
                izq.closePath();
                g.draw(izq);
                Path2D der = new Path2D.Double();
                der.moveTo(36, 16);
                der.curveTo(44, 10, 56, 10, 64, 13);
                der.lineTo(64, 56);
                der.curveTo(56, 53, 44, 53, 36, 59);
                g.draw(der);
                g.setColor(fuerte);
                g.draw(new Line2D.Double(16, 24, 29, 26));
                g.draw(new Line2D.Double(16, 33, 29, 35));
                g.draw(new Line2D.Double(43, 26, 56, 24));
                g.draw(new Line2D.Double(43, 35, 56, 33));
            }
        };
    }

    /** Etiqueta de precio con agujero: aún no hay categorías. */
    public static Icon iconoEtiqueta() {
        return new IconoGrande() {
            @Override
            void pintar(Graphics2D g, Color suave, Color fuerte) {
                g.setColor(suave);
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D forma = new Path2D.Double();
                forma.moveTo(10, 10);
                forma.lineTo(38, 10);
                forma.lineTo(64, 36);
                forma.lineTo(38, 62);
                forma.lineTo(10, 34);
                forma.closePath();
                g.draw(forma);
                g.setColor(fuerte);
                g.draw(new Ellipse2D.Double(20, 20, 8, 8));
                g.draw(new Line2D.Double(30, 44, 44, 30));
            }
        };
    }

    /** Icono de 72x72 sobre una rejilla de 72 unidades; el color sigue al tema. */
    private abstract static class IconoGrande implements Icon {
        abstract void pintar(Graphics2D g, Color suave, Color fuerte);

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.translate(x, y);
            pintar(g, Tema.textoTenue(), Tema.acento());
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return TAM_ICONO;
        }

        @Override
        public int getIconHeight() {
            return TAM_ICONO;
        }
    }
}
