package com.localrepair.views.components;

import java.awt.BorderLayout;
import java.awt.Color;
import java.util.function.Supplier;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** Tarjeta de indicador: titulo pequeno con icono, valor grande y subtitulo. */
public class TarjetaKpi extends Tarjeta {
    // Color del subtítulo. Se pide al tema cada vez para que siga al modo claro u oscuro.
    private Supplier<Color> colorSubtitulo = Tema::textoTenue;
    private final Etiqueta valor = new Etiqueta("-", Etiqueta.Estilo.TITULO_GRANDE);
    private final Etiqueta subtitulo = new Etiqueta("", Etiqueta.Estilo.PEQUENA) {
        @Override
        public void updateUI() {
            super.updateUI();
            if (colorSubtitulo != null) {
                setForeground(colorSubtitulo.get());
            }
        }
    };

    public TarjetaKpi(String titulo, String valorInicial, String subtituloInicial, Icon icono) {
        setLayout(new BorderLayout(0, 6));
        Etiqueta lblTitulo = new Etiqueta(titulo, Etiqueta.Estilo.TENUE);
        JLabel lblIcono = new JLabel(icono);
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);
        cabecera.add(lblTitulo, BorderLayout.WEST);
        cabecera.add(lblIcono, BorderLayout.EAST);
        add(cabecera, BorderLayout.NORTH);

        JPanel centro = new JPanel(new BorderLayout());
        centro.setOpaque(false);
        centro.setBorder(new EmptyBorder(4, 0, 0, 0));
        centro.add(valor, BorderLayout.CENTER);
        centro.add(subtitulo, BorderLayout.SOUTH);
        add(centro, BorderLayout.CENTER);
        setValor(valorInicial);
        setSubtitulo(subtituloInicial);
    }

    public void setValor(String texto) {
        valor.setText(texto);
    }

    public void setSubtitulo(String texto) {
        setSubtitulo(texto, Tema::textoTenue);
    }

    /** Subtítulo con color propio, por ejemplo verde si el dato mejora. El texto debe entenderse sin el color. */
    public void setSubtitulo(String texto, Supplier<Color> color) {
        subtitulo.setText(texto == null ? " " : texto);
        // Si la tarjeta es estrecha y el texto se corta, el tooltip lo enseña entero.
        subtitulo.setToolTipText(texto == null || texto.isBlank() ? null : texto);
        colorSubtitulo = color == null ? Tema::textoTenue : color;
        subtitulo.setForeground(colorSubtitulo.get());
    }
}
