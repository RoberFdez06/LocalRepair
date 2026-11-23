package com.localrepair.views.components;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JViewport;

/**
 * Scroll con esquinas redondeadas de radio {@link Tema#RADIO}. Se usa para tablas, listas y áreas de texto.
 *
 * <p>Un borde redondeado no basta: la tabla o el área de texto pintan su fondo cuadrado encima. Por eso este
 * scroll recorta a sus hijos con la misma forma redondeada. Como Swing repinta a veces un hijo sin pasar por
 * el padre, {@link #isPaintingOrigin()} devuelve true para que todo repintado de un hijo empiece aquí y pase
 * por el recorte. Los colores se piden al pintar, así sigue el cambio de modo claro u oscuro.
 */
public class ScrollRedondo extends JScrollPane {

    public ScrollRedondo(Component vista) {
        this(vista, VERTICAL_SCROLLBAR_AS_NEEDED, HORIZONTAL_SCROLLBAR_AS_NEEDED);
    }

    public ScrollRedondo(Component vista, int barraVertical, int barraHorizontal) {
        super(vista, barraVertical, barraHorizontal);
        setBorder(new BordeTema());
        setOpaque(false);
        // El modo por defecto copia píxeles al desplazar y arrastraría las esquinas recortadas.
        getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        Scroll.configurar(this);
        // El borde cambia de color con el foco y con el aviso de error de la vista.
        if (vista instanceof javax.swing.JTextArea area) {
            // Margen interior para que el texto no toque la curva de las esquinas.
            area.setMargin(new java.awt.Insets(6, 8, 6, 8));
        }
        if (vista != null) {
            vista.addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusGained(java.awt.event.FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(java.awt.event.FocusEvent e) {
                    repaint();
                }
            });
            vista.addPropertyChangeListener(FlatClientProperties.OUTLINE, e -> repaint());
        }
    }

    /** Color del borde: rojo si la vista marca error, azul si tiene el foco y gris en otro caso. */
    private Color colorBorde() {
        Component vista = getViewport() == null ? null : getViewport().getView();
        if (vista instanceof JComponent jc
                && FlatClientProperties.OUTLINE_ERROR.equals(jc.getClientProperty(FlatClientProperties.OUTLINE))) {
            return Tema.rojoUrgencia();
        }
        if (vista != null && vista.isFocusOwner() && vista instanceof javax.swing.text.JTextComponent) {
            return Tema.AZUL;
        }
        return null;
    }

    @Override
    protected boolean isPaintingOrigin() {
        return true;
    }

    private Shape forma(float margen) {
        return new RoundRectangle2D.Float(margen, margen, getWidth() - 2 * margen, getHeight() - 2 * margen,
            Tema.RADIO, Tema.RADIO);
    }

    /** Fondo del contenido: el de la vista si es opaca. Si no lo es, se deja ver lo que hay detrás. */
    private Color colorFondo() {
        JViewport vp = getViewport();
        Component vista = vp == null ? null : vp.getView();
        if (vista != null && vista.isOpaque()) {
            return vista.getBackground();
        }
        return vp != null && vp.isOpaque() ? vp.getBackground() : null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Color fondo = colorFondo();
        if (fondo == null) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(fondo);
        g2.fill(forma(0));
        g2.dispose();
    }

    @Override
    protected void paintChildren(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.clip(forma(1));
        super.paintChildren(g2);
        g2.dispose();
        // El recorte no tiene suavizado: se vuelve a pintar el borde encima para que la curva quede limpia.
        if (getBorder() != null) {
            getBorder().paintBorder(this, g, 0, 0, getWidth(), getHeight());
        }
        Color resaltado = colorBorde();
        if (resaltado != null) {
            Graphics2D g3 = (Graphics2D) g.create();
            g3.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g3.setColor(resaltado);
            g3.setStroke(new java.awt.BasicStroke(1.5f));
            g3.draw(forma(0.75f));
            g3.dispose();
        }
    }
}
