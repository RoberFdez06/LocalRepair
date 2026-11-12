package com.localrepair.views.components;

import com.formdev.flatlaf.FlatClientProperties;
import java.awt.Dimension;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;

/** Campo de texto o contrasena con etiqueta encima y, si falla, borde rojo y mensaje debajo (RNF-13). */
public class CampoValidado extends JPanel {
    private final Etiqueta etiqueta;
    private final JTextField campo;
    private final Etiqueta error = new Etiqueta("", Etiqueta.Estilo.PEQUENA);

    public CampoValidado(String titulo, String placeholder, boolean contrasena) {
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        etiqueta = new Etiqueta(titulo, Etiqueta.Estilo.NEGRITA);
        etiqueta.setFont(etiqueta.getFont().deriveFont(java.awt.Font.PLAIN));
        campo = contrasena ? new JPasswordField() : new JTextField();
        campo.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder == null ? "" : placeholder);
        if (contrasena) {
            campo.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true");
        }
        campo.getAccessibleContext().setAccessibleName(titulo);
        etiqueta.setLabelFor(campo);
        error.setForeground(Tema.rojoUrgencia());
        error.setVisible(false);
        for (JComponent c : new JComponent[] {etiqueta, campo, error}) {
            c.setAlignmentX(LEFT_ALIGNMENT);
        }
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, campo.getPreferredSize().height + 10));
        campo.setPreferredSize(new Dimension(campo.getPreferredSize().width, campo.getPreferredSize().height + 10));
        add(etiqueta);
        add(javax.swing.Box.createVerticalStrut(4));
        add(campo);
        add(error);
        campo.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                limpiar();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                limpiar();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                limpiar();
            }
        });
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    /** Sin etiqueta encima (el titulo se usa solo como nombre accesible). */
    public CampoValidado ocultarEtiqueta() {
        etiqueta.setVisible(false);
        return this;
    }

    public CampoValidado conIcono(Icon icono) {
        campo.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, icono);
        return this;
    }

    public String getTexto() {
        return campo instanceof JPasswordField pw ? new String(pw.getPassword()) : campo.getText();
    }

    public void setTexto(String texto) {
        campo.setText(texto == null ? "" : texto);
    }

    public JTextComponent getCampo() {
        return campo;
    }

    /** Resalta el campo en rojo y muestra el mensaje debajo. */
    public void marcarError(String mensaje) {
        campo.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
        error.setText(mensaje == null ? "" : mensaje);
        error.setForeground(Tema.rojoUrgencia());
        error.setVisible(mensaje != null && !mensaje.isBlank());
        revalidate();
        repaint();
    }

    public void limpiar() {
        if (campo.getClientProperty(FlatClientProperties.OUTLINE) != null || error.isVisible()) {
            campo.putClientProperty(FlatClientProperties.OUTLINE, null);
            error.setVisible(false);
            revalidate();
            repaint();
        }
    }

    /** Enter dentro del campo ejecuta la accion (RNF-13). */
    public void alEnter(Runnable accion) {
        campo.addActionListener(e -> accion.run());
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        campo.setEnabled(enabled);
    }
}
