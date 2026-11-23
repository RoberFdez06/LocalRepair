package com.localrepair.views.components;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.border.AbstractBorder;

/** Borde de una línea fina de esquinas redondeadas. Pide el color a Tema al pintar, así sigue al modo claro u oscuro. */
public class BordeTema extends AbstractBorder {
    private final int grosor;
    private final int radio;

    public BordeTema() {
        this(1, Tema.RADIO);
    }

    public BordeTema(int grosor, int radio) {
        this.grosor = grosor;
        this.radio = radio;
    }

    @Override
    public void paintBorder(Component c, Graphics g, int x, int y, int ancho, int alto) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Tema.borde());
        g2.setStroke(new java.awt.BasicStroke(grosor));
        float m = grosor / 2f;
        g2.draw(new java.awt.geom.RoundRectangle2D.Float(x + m, y + m, ancho - grosor, alto - grosor, radio, radio));
        g2.dispose();
    }

    @Override
    public Insets getBorderInsets(Component c) {
        return new Insets(grosor, grosor, grosor, grosor);
    }

    @Override
    public Insets getBorderInsets(Component c, Insets insets) {
        insets.set(grosor, grosor, grosor, grosor);
        return insets;
    }
}
