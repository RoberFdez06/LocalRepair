package com.localrepair.views.components;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

/** Dialogo modal ligero con barra de progreso indeterminada (RNF-09 y RNF-12). */
public class DialogoCarga extends JDialog {

    public DialogoCarga(Component padre, String mensaje) {
        super(padre == null ? null : SwingUtilities.getWindowAncestor(padre), "Cargando",
            ModalityType.APPLICATION_MODAL);
        setUndecorated(true);
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        JPanel contenido = new JPanel(new BorderLayout(0, 10));
        contenido.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Tema.borde()), BorderFactory.createEmptyBorder(18, 24, 18, 24)));
        JLabel etiqueta = new JLabel(mensaje);
        etiqueta.getAccessibleContext().setAccessibleName(mensaje);
        JProgressBar barra = new JProgressBar();
        barra.setIndeterminate(true);
        contenido.add(etiqueta, BorderLayout.NORTH);
        contenido.add(barra, BorderLayout.CENTER);
        contenido.setPreferredSize(new Dimension(300, 80));
        setContentPane(contenido);
        pack();
        setLocationRelativeTo(padre);
    }
}
