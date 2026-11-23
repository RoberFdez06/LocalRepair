package com.localrepair.views.cliente;

import com.localrepair.views.components.Scroll;
import com.localrepair.controllers.ClienteController;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Estrellas;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.TareaAsync;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;

/** Valorar un servicio finalizado (RF-08): de 1 a 5 estrellas y un comentario opcional. */
class DialogoValorar extends JDialog {
    private final ClienteController ctrl;
    private final SolicitudAveria solicitud;
    private final Runnable alValorar;
    private final Estrellas estrellas = Estrellas.editable();
    private final JTextArea comentario = new JTextArea(5, 36);
    private final Etiqueta error = new Etiqueta(" ", Etiqueta.Estilo.PEQUENA);
    private final JButton btnEnviar = new JButton("Enviar valoración");

    DialogoValorar(Window padre, ClienteController ctrl, SolicitudAveria solicitud, Runnable alValorar) {
        super(padre, "Valorar servicio", ModalityType.APPLICATION_MODAL);
        this.ctrl = ctrl;
        this.solicitud = solicitud;
        this.alValorar = alValorar;
        construir();
        pack();
        setLocationRelativeTo(padre);
    }

    private void construir() {
        JPanel cuerpo = new JPanel();
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
        cuerpo.setBorder(BorderFactory.createEmptyBorder(18, 22, 8, 22));
        Etiqueta titulo = Etiqueta.titulo("¿Qué tal fue el servicio?");
        Etiqueta sub = Etiqueta.tenue("Solicitud #" + solicitud.getIdSolicitud() + ": " + solicitud.getTitulo());
        estrellas.setToolTipText("Elige de 1 a 5 estrellas (también con las flechas del teclado)");
        estrellas.setAlignmentX(LEFT_ALIGNMENT);
        comentario.setLineWrap(true);
        comentario.setWrapStyleWord(true);
        comentario.getAccessibleContext().setAccessibleName("Comentario");
        JScrollPane scroll = new JScrollPane(comentario);
        Scroll.configurar(scroll);
        Etiqueta lblComentario = new Etiqueta("Comentario (opcional)", Etiqueta.Estilo.NEGRITA);
        error.setForeground(com.localrepair.views.components.Tema.rojoUrgencia());
        for (JComponent c : new JComponent[] {titulo, sub, estrellas, lblComentario, scroll, error}) {
            c.setAlignmentX(LEFT_ALIGNMENT);
        }
        cuerpo.add(titulo);
        cuerpo.add(sub);
        cuerpo.add(javax.swing.Box.createVerticalStrut(12));
        cuerpo.add(estrellas);
        cuerpo.add(javax.swing.Box.createVerticalStrut(12));
        cuerpo.add(lblComentario);
        cuerpo.add(javax.swing.Box.createVerticalStrut(4));
        cuerpo.add(scroll);
        cuerpo.add(error);

        JButton btnCancelar = new JButton("Cancelar");
        btnCancelar.addActionListener(e -> dispose());
        Formato.primario(btnEnviar);
        btnEnviar.addActionListener(e -> enviar());
        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        pie.add(btnCancelar);
        pie.add(btnEnviar);

        setLayout(new BorderLayout());
        add(cuerpo, BorderLayout.CENTER);
        add(pie, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(btnEnviar);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
        setMinimumSize(new Dimension(420, 320));
    }

    private void enviar() {
        int puntos = (int) Math.round(estrellas.getValor());
        if (puntos < 1) {
            error.setText("Elige de 1 a 5 estrellas.");
            return;
        }
        error.setText(" ");
        btnEnviar.setEnabled(false);
        TareaAsync.ejecutar(this, "Enviando valoración...",
            () -> ctrl.valorar(solicitud.getIdSolicitud(), puntos, comentario.getText()), r -> {
                btnEnviar.setEnabled(true);
                if (r.ok()) {
                    dispose();
                    Dialogos.exito(getOwner(), "Gracias por tu valoración.");
                    alValorar.run();
                } else {
                    error.setText(r.mensaje());
                }
            });
    }
}
