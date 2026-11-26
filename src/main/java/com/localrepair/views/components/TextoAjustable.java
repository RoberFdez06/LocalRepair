package com.localrepair.views.components;

import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JTextArea;
import javax.swing.UIManager;

/**
 * Texto de solo lectura que parte las líneas por palabras según el ancho disponible.
 * Sustituye a un JLabel con HTML cuando el texto puede ser largo: su altura crece con las líneas
 * y no se corta dentro de una tarjeta. Respeta los saltos de línea del texto.
 */
public class TextoAjustable extends JTextArea {
    private final Etiqueta.Estilo estilo;

    /** Admite los estilos NORMAL, NEGRITA, TENUE y PEQUENA de {@link Etiqueta}. */
    public TextoAjustable(String texto, Etiqueta.Estilo estilo) {
        super(texto == null ? "" : texto);
        this.estilo = estilo;
        setLineWrap(true);
        setWrapStyleWord(true);
        setEditable(false);
        setFocusable(false);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder());
        aplicar();
    }

    /** Si cambia el ancho cambia el número de líneas: se pide recalcular la altura. */
    @Override
    public void setBounds(int x, int y, int ancho, int alto) {
        boolean cambiaAncho = ancho != getWidth();
        super.setBounds(x, y, ancho, alto);
        if (cambiaAncho) {
            revalidate();
        }
    }

    /** Alto máximo igual al preferido: en un BoxLayout vertical no se estira ni deja huecos. */
    @Override
    public Dimension getMaximumSize() {
        return new Dimension(super.getMaximumSize().width, getPreferredSize().height);
    }

    @Override
    public void updateUI() {
        super.updateUI();
        if (estilo != null) {
            aplicar();
        }
    }

    private void aplicar() {
        Font base = UIManager.getFont("Label.font");
        if (base == null) {
            base = getFont();
        }
        switch (estilo) {
            case NEGRITA -> {
                setFont(base.deriveFont(Font.BOLD));
                setForeground(Tema.texto());
            }
            case TENUE -> {
                setFont(base);
                setForeground(Tema.textoTenue());
            }
            case PEQUENA -> {
                // Tamaño entero: con decimales el área de texto separa de más las letras.
                setFont(base.deriveFont((float) Math.round(base.getSize2D() - 1.5f)));
                setForeground(Tema.textoTenue());
            }
            default -> {
                setFont(base);
                setForeground(Tema.texto());
            }
        }
        setDisabledTextColor(getForeground());
    }
}
