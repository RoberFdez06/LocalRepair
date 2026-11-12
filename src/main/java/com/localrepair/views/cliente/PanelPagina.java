package com.localrepair.views.cliente;

import com.localrepair.views.PanelNavegable;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.TablaFiltrable;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Rectangle;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;

/** Base de las pantallas: cabecera (codigo V-xx, titulo, subtitulo, acciones) y contenido con scroll vertical. */
abstract class PanelPagina extends PanelNavegable {
    protected final JPanel contenido = new Contenido();
    private final Etiqueta lblTitulo;
    private final Etiqueta lblSubtitulo;
    private final JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

    protected PanelPagina(String codigoV, String titulo, String subtitulo) {
        setLayout(new BorderLayout());
        lblTitulo = Etiqueta.titulo(titulo);
        lblSubtitulo = Etiqueta.tenue(subtitulo);
        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        Etiqueta codigo = Etiqueta.codigo(codigoV + " · " + titulo);
        for (JComponent c : new JComponent[] {codigo, lblTitulo, lblSubtitulo}) {
            c.setAlignmentX(LEFT_ALIGNMENT);
            textos.add(c);
        }
        acciones.setOpaque(false);
        JPanel cabecera = new JPanel(new BorderLayout(12, 0));
        cabecera.setOpaque(false);
        cabecera.setBorder(BorderFactory.createEmptyBorder(22, 28, 12, 28));
        cabecera.add(textos, BorderLayout.CENTER);
        cabecera.add(acciones, BorderLayout.EAST);
        add(cabecera, BorderLayout.NORTH);

        contenido.setOpaque(false);
        contenido.setLayout(new BoxLayout(contenido, BoxLayout.Y_AXIS));
        contenido.setBorder(BorderFactory.createEmptyBorder(4, 28, 24, 28));
        JScrollPane scroll = new JScrollPane(contenido);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);
    }

    protected void setTitulo(String texto) {
        lblTitulo.setText(texto);
    }

    protected void setSubtitulo(String texto) {
        lblSubtitulo.setText(texto);
    }

    protected void setAcciones(JComponent... componentes) {
        acciones.removeAll();
        for (JComponent c : componentes) {
            acciones.add(c);
        }
        acciones.revalidate();
        acciones.repaint();
    }

    /** Añade un componente alineado a la izquierda y con ancho completo. */
    protected void agregar(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        contenido.add(c);
    }

    protected void espacio(int alto) {
        contenido.add(Box.createVerticalStrut(alto));
    }

    /** Da a una tabla la altura justa para sus filas (la tabla vive dentro del scroll de la pagina). */
    protected static void ajustarAltura(TablaFiltrable tabla, int filas, boolean conFiltro) {
        int alto = 34 + tabla.getTabla().getRowHeight() * Math.max(filas, 2) + 6 + (conFiltro ? 40 : 0);
        tabla.setPreferredSize(new Dimension(10, alto));
        tabla.setMaximumSize(new Dimension(Integer.MAX_VALUE, alto));
    }

    /** Panel que sigue el ancho de la ventana y deja crecer el alto. */
    private static final class Contenido extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int orientacion, int direccion) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int orientacion, int direccion) {
            return 120;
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
}
