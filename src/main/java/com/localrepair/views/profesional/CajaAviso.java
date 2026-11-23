package com.localrepair.views.profesional;

import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Tema;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Caja de color con icono, titulo y texto (verde = correcto, rojo = error, naranja = aviso). El texto acompana siempre al color. */
class CajaAviso extends JPanel {
    private final Supplier<Color> color;
    private final Etiqueta lblTitulo = new Etiqueta("", Etiqueta.Estilo.NEGRITA);
    private final Etiqueta lblTexto = new Etiqueta("", Etiqueta.Estilo.PEQUENA);
    private final JLabel lblIcono = new JLabel();

    CajaAviso(Supplier<Color> color) {
        super(new BorderLayout(12, 0));
        this.color = color;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new javax.swing.BoxLayout(textos, javax.swing.BoxLayout.Y_AXIS));
        textos.add(lblTitulo);
        textos.add(lblTexto);
        add(lblIcono, BorderLayout.WEST);
        add(textos, BorderLayout.CENTER);
    }

    CajaAviso(Supplier<Color> color, Icon icono, String titulo, String texto) {
        this(color);
        poner(icono, titulo, texto);
    }

    void poner(Icon icono, String titulo, String texto) {
        lblIcono.setIcon(icono);
        lblTitulo.setText(titulo);
        lblTitulo.setForeground(color.get());
        lblTexto.setText(texto == null ? "" : texto);
        lblTexto.setVisible(texto != null && !texto.isBlank());
    }

    @Override
    public void updateUI() {
        super.updateUI();
        if (lblTitulo != null && color != null) {
            lblTitulo.setForeground(color.get());
        }
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color c = color.get();
        g.setColor(Tema.conAlfa(c, 26));
        g.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, Tema.RADIO, Tema.RADIO));
        g.setColor(Tema.conAlfa(c, 110));
        g.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 2, getHeight() - 2, Tema.RADIO, Tema.RADIO));
        g.dispose();
    }

    @Override
    public java.awt.Dimension getMaximumSize() {
        return new java.awt.Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }
}
