package com.localrepair.views.components;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.LayoutManager;
import javax.swing.JPanel;

/** Panel opaco cuyo fondo y bordes se leen del tema en cada pintado, asi que cambia solo con el modo. */
public class PanelTema extends JPanel {
    public enum Tipo { FONDO, SUPERFICIE }

    private final Tipo tipo;
    private boolean bordeArriba;
    private boolean bordeAbajo;
    private boolean bordeIzquierda;
    private boolean bordeDerecha;

    public PanelTema(Tipo tipo) {
        this.tipo = tipo;
        setOpaque(true);
    }

    public PanelTema(Tipo tipo, LayoutManager layout) {
        super(layout);
        this.tipo = tipo;
        setOpaque(true);
    }

    /** Dibuja una linea fina en los lados indicados. */
    public PanelTema conBordes(boolean arriba, boolean abajo, boolean izquierda, boolean derecha) {
        this.bordeArriba = arriba;
        this.bordeAbajo = abajo;
        this.bordeIzquierda = izquierda;
        this.bordeDerecha = derecha;
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        g.setColor(tipo == Tipo.FONDO ? Tema.fondo() : Tema.superficie());
        g.fillRect(0, 0, getWidth(), getHeight());
    }

    @Override
    protected void paintBorder(Graphics g) {
        super.paintBorder(g);
        Color b = Tema.borde();
        g.setColor(b);
        if (bordeArriba) {
            g.drawLine(0, 0, getWidth(), 0);
        }
        if (bordeAbajo) {
            g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
        }
        if (bordeIzquierda) {
            g.drawLine(0, 0, 0, getHeight());
        }
        if (bordeDerecha) {
            g.drawLine(getWidth() - 1, 0, getWidth() - 1, getHeight());
        }
    }
}
