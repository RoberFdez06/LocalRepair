package com.localrepair.views.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Supplier;
import javax.swing.JComponent;

/** Pastilla de texto con color (y punto opcional). Base de las insignias de urgencia y estado. */
public class Pastilla extends JComponent {
    private String texto = "";
    private Supplier<Color> color = Tema::gris;
    private boolean punto;

    public Pastilla() {
        setOpaque(false);
        Font base = javax.swing.UIManager.getFont("Label.font");
        setFont((base != null ? base : new Font(Font.SANS_SERIF, Font.PLAIN, 12)).deriveFont(Font.BOLD, 11f));
    }

    @Override
    public void updateUI() {
        super.updateUI();
        Font base = javax.swing.UIManager.getFont("Label.font");
        if (base != null) {
            setFont(base.deriveFont(Font.BOLD, 11f));
        }
    }

    protected void configurar(String texto, Supplier<Color> color, boolean punto) {
        this.texto = texto;
        this.color = color;
        this.punto = punto;
        // El texto tambien es el nombre accesible: el color nunca es el unico canal.
        getAccessibleContext().setAccessibleName(texto);
        revalidate();
        repaint();
    }

    @Override
    public javax.accessibility.AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) {
            accessibleContext = new AccessibleJComponent() {
                @Override
                public javax.accessibility.AccessibleRole getAccessibleRole() {
                    return javax.accessibility.AccessibleRole.LABEL;
                }
            };
        }
        return accessibleContext;
    }

    public String getTexto() {
        return texto;
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        int ancho = fm.stringWidth(texto) + 18 + (punto ? 12 : 0);
        return new Dimension(ancho, fm.getHeight() + 8);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Color c = color.get();
        int w = getWidth() - 1;
        int h = getHeight() - 1;
        g.setColor(Tema.conAlfa(c, 28));
        g.fill(new RoundRectangle2D.Double(0, 0, w, h, Tema.RADIO, Tema.RADIO));
        g.setColor(Tema.conAlfa(c, 110));
        g.draw(new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, Tema.RADIO, Tema.RADIO));
        g.setColor(c);
        g.setFont(getFont());
        FontMetrics fm = g.getFontMetrics();
        int x = 9;
        if (punto) {
            g.fill(new Ellipse2D.Double(x, h / 2.0 - 3, 6, 6));
            x += 12;
        }
        g.drawString(texto, x, (h + fm.getAscent() - fm.getDescent()) / 2 + 1);
        g.dispose();
    }
}
