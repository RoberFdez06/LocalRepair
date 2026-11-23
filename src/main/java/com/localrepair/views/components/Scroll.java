package com.localrepair.views.components;

import java.awt.Component;
import java.awt.event.MouseWheelEvent;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

/**
 * Ayuda única para los JScrollPane de la app. La rueda mueve el panel que está bajo el cursor.
 * Si ese panel ya no puede moverse más en esa dirección, el evento pasa al scroll exterior.
 */
public final class Scroll {

    private static final int UNIDAD = 16;
    private static final int LINEAS_POR_PASO = 3;

    private Scroll() {
    }

    /** Crea un scroll ya configurado alrededor de la vista. */
    public static JScrollPane crear(Component vista) {
        return configurar(new JScrollPane(vista));
    }

    /** Scroll con borde y esquinas redondeadas para tablas, listas y áreas de texto. */
    public static JScrollPane redondo(Component vista) {
        return new ScrollRedondo(vista);
    }

    /** Igual que {@link #redondo(Component)} sin barra horizontal. */
    public static JScrollPane redondoVertical(Component vista) {
        return new ScrollRedondo(vista, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
            JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
    }

    /** Aplica velocidad normal y el reenvío de la rueda al scroll exterior. */
    public static JScrollPane configurar(JScrollPane scroll) {
        JScrollBar vertical = scroll.getVerticalScrollBar();
        vertical.setUnitIncrement(UNIDAD);
        vertical.setBlockIncrement(UNIDAD * 8);
        scroll.getHorizontalScrollBar().setUnitIncrement(UNIDAD);
        scroll.setWheelScrollingEnabled(false);
        scroll.addMouseWheelListener(e -> alRueda(scroll, e));
        return scroll;
    }

    private static void alRueda(JScrollPane scroll, MouseWheelEvent e) {
        if (e.isConsumed()) {
            return;
        }
        JScrollBar barra = e.isShiftDown() ? scroll.getHorizontalScrollBar() : scroll.getVerticalScrollBar();
        double giro = e.getPreciseWheelRotation();
        if (giro != 0 && barra.isVisible() && puedeMover(barra, giro)) {
            int direccion = giro > 0 ? 1 : -1;
            double paso = e.getScrollType() == MouseWheelEvent.WHEEL_BLOCK_SCROLL
                    ? direccion * barra.getBlockIncrement(direccion)
                    : giro * LINEAS_POR_PASO * barra.getUnitIncrement(direccion);
            int destino = barra.getValue() + (int) Math.round(paso);
            int maximo = barra.getMaximum() - barra.getVisibleAmount();
            barra.setValue(Math.max(barra.getMinimum(), Math.min(maximo, destino)));
            e.consume();
            return;
        }
        JScrollPane exterior = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, scroll);
        if (exterior != null) {
            alRueda(exterior, (MouseWheelEvent) SwingUtilities.convertMouseEvent(scroll, e, exterior));
            e.consume();
        }
    }

    private static boolean puedeMover(JScrollBar barra, double giro) {
        int maximo = barra.getMaximum() - barra.getVisibleAmount();
        return giro > 0 ? barra.getValue() < maximo : barra.getValue() > barra.getMinimum();
    }
}
