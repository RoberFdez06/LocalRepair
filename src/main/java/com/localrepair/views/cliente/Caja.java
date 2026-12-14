package com.localrepair.views.cliente;

import com.localrepair.views.components.Tema;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/** Panel redondeado con relleno y borde que se leen del tema al pintar (banner, caja de escrow...). */
class Caja extends JPanel {
    private Supplier<Color> relleno;
    private Supplier<Color> borde;
    private boolean grueso;

    Caja(LayoutManager layout, Supplier<Color> relleno, Supplier<Color> borde) {
        super(layout);
        this.relleno = relleno;
        this.borde = borde;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
    }

    void setColores(Supplier<Color> relleno, Supplier<Color> borde, boolean grueso) {
        this.relleno = relleno;
        this.borde = borde;
        this.grueso = grueso;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth() - 1;
        int h = getHeight() - 1;
        g.setColor(relleno.get());
        g.fill(new RoundRectangle2D.Double(0, 0, w, h, Tema.RADIO, Tema.RADIO));
        g.setColor(borde.get());
        g.setStroke(new BasicStroke(grueso ? 2f : 1f));
        g.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, Tema.RADIO, Tema.RADIO));
        g.dispose();
    }

    /** Verde suave con borde verde (escrow, confirmaciones). */
    static Caja verde(LayoutManager layout) {
        return new Caja(layout, () -> Tema.conAlfa(Tema.verde(), 28), () -> Tema.conAlfa(Tema.verde(), 120));
    }

    /** Azul suave (banner del dashboard). */
    static Caja azul(LayoutManager layout) {
        return new Caja(layout, Tema::azulSuave, () -> Tema.conAlfa(Tema.acento(), 110));
    }
}
