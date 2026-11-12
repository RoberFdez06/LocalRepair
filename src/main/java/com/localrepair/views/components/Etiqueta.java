package com.localrepair.views.components;

import java.awt.Font;
import javax.swing.Icon;
import javax.swing.JLabel;

/** Etiqueta con estilos del diseno (titulo, texto tenue, etiqueta de seccion, codigo V-xx). Sigue al tema. */
public class Etiqueta extends JLabel {
    public enum Estilo { NORMAL, NEGRITA, TENUE, PEQUENA, SECCION, MONO, TITULO, TITULO_GRANDE, ENLACE }

    private Estilo estilo;

    public Etiqueta(String texto, Estilo estilo) {
        super(texto);
        this.estilo = estilo;
        aplicar();
    }

    public Etiqueta(String texto, Icon icono, Estilo estilo) {
        super(texto, icono, LEADING);
        this.estilo = estilo;
        aplicar();
    }

    public static Etiqueta tenue(String texto) {
        return new Etiqueta(texto, Estilo.TENUE);
    }

    public static Etiqueta titulo(String texto) {
        return new Etiqueta(texto, Estilo.TITULO);
    }

    public static Etiqueta seccion(String texto) {
        return new Etiqueta(texto, Estilo.SECCION);
    }

    public static Etiqueta codigo(String texto) {
        return new Etiqueta(texto, Estilo.MONO);
    }

    public void setEstilo(Estilo estilo) {
        this.estilo = estilo;
        aplicar();
    }

    @Override
    public void updateUI() {
        super.updateUI();
        if (estilo != null) {
            aplicar();
        }
    }

    private void aplicar() {
        Font base = javax.swing.UIManager.getFont("Label.font");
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
                setFont(base.deriveFont(base.getSize2D() - 1.5f));
                setForeground(Tema.textoTenue());
            }
            case SECCION -> {
                setFont(base.deriveFont(Font.BOLD, base.getSize2D() - 2f));
                setForeground(Tema.textoTenue());
            }
            case MONO -> {
                setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
                setForeground(Tema.textoTenue());
            }
            case TITULO -> {
                setFont(base.deriveFont(Font.BOLD, base.getSize2D() + 7f));
                setForeground(Tema.texto());
            }
            case TITULO_GRANDE -> {
                setFont(base.deriveFont(Font.BOLD, base.getSize2D() + 17f));
                setForeground(Tema.texto());
            }
            case ENLACE -> {
                setFont(base);
                setForeground(Tema.azul());
                setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            }
            default -> {
                setFont(base);
                setForeground(Tema.texto());
            }
        }
    }
}
