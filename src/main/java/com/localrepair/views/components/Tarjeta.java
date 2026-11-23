package com.localrepair.views.components;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/** Panel redondeado con sombra suave y borde fino. Base de todas las tarjetas. */
public class Tarjeta extends JPanel {
    private static final int ARCO = Tema.RADIO;
    private static final int SOMBRA = 4;

    private boolean resaltada;

    public Tarjeta() {
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(16 + SOMBRA, 16 + SOMBRA, 16 + SOMBRA + 1, 16 + SOMBRA));
    }

    public Tarjeta(java.awt.LayoutManager layout) {
        this();
        setLayout(layout);
    }

    /** Dibuja el borde en azul (por ejemplo la tarjeta de mejor precio). */
    public void setResaltada(boolean resaltada) {
        this.resaltada = resaltada;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth() - 2 * SOMBRA;
        int h = getHeight() - 2 * SOMBRA;
        // Sombra: capas translucidas cada vez mas grandes.
        for (int i = SOMBRA; i >= 1; i--) {
            int alfa = Tema.esOscuro() ? 18 : 10;
            g.setColor(new java.awt.Color(0, 0, 0, alfa));
            g.fill(new RoundRectangle2D.Double(SOMBRA - i, SOMBRA - i + 2, w + 2 * i, h + 2 * i, ARCO + i, ARCO + i));
        }
        g.setColor(Tema.superficie());
        g.fill(new RoundRectangle2D.Double(SOMBRA, SOMBRA, w, h, ARCO, ARCO));
        g.setColor(resaltada ? Tema.AZUL : Tema.borde());
        g.draw(new RoundRectangle2D.Double(SOMBRA + 0.5, SOMBRA + 0.5, w - 1, h - 1, ARCO, ARCO));
        g.dispose();
    }
}
