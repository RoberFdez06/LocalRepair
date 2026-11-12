package com.localrepair.views.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JToggleButton;

/** Interruptor tipo "switch" (por ejemplo para el modo oscuro). Se maneja con raton y con espacio. */
public class Interruptor extends JToggleButton {

    public Interruptor() {
        setPreferredSize(new Dimension(38, 22));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(true);
        setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth() - 2;
        int h = getHeight() - 4;
        Color fondo = isSelected() ? Tema.AZUL : (Tema.esOscuro() ? new Color(0x475569) : new Color(0xCBD5E1));
        g.setColor(fondo);
        g.fill(new RoundRectangle2D.Double(1, 2, w, h, h, h));
        g.setColor(Color.WHITE);
        double x = isSelected() ? 1 + w - h + 2 : 3;
        g.fill(new Ellipse2D.Double(x, 4, h - 4, h - 4));
        if (isFocusOwner()) {
            g.setColor(Tema.conAlfa(Tema.AZUL, 160));
            g.draw(new RoundRectangle2D.Double(0, 1, w + 1, h + 1, h + 2, h + 2));
        }
        g.dispose();
    }
}
