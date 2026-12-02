package com.localrepair.views;

import com.localrepair.controllers.AuthController;
import com.localrepair.views.components.Botones;
import com.localrepair.views.components.CampoValidado;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.TareaAsync;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

/** Cambiar la contraseña propia (CU-02, RNF-01). Sirve para los tres roles. La vista no guarda ni muestra contraseñas. */
public class DialogoCambiarPassword extends JDialog {
    private final AuthController auth;
    private final CampoValidado campoActual = new CampoValidado("Contraseña actual", "Tu contraseña de ahora", true);
    private final CampoValidado campoNueva = new CampoValidado("Contraseña nueva", "Mínimo 8 caracteres", true);
    private final CampoValidado campoRepetir = new CampoValidado("Repite la contraseña nueva", "Escríbela otra vez", true);
    private final JButton btnGuardar = new JButton("Cambiar contraseña");
    private final JButton btnCancelar = new JButton("Cancelar");

    public DialogoCambiarPassword(Window padre, AuthController auth) {
        super(padre, "Cambiar contraseña", ModalityType.APPLICATION_MODAL);
        this.auth = auth;
        construir();
        pack();
        setMinimumSize(new Dimension(400, getHeight()));
        setLocationRelativeTo(padre);
    }

    private void construir() {
        JPanel cuerpo = new JPanel();
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
        cuerpo.setBorder(BorderFactory.createEmptyBorder(18, 22, 8, 22));
        Etiqueta titulo = Etiqueta.titulo("Cambiar contraseña");
        Etiqueta ayuda = Etiqueta.tenue("Escribe la actual y elige una nueva.");
        for (JComponent c : new JComponent[] {titulo, ayuda, campoActual, campoNueva, campoRepetir}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            cuerpo.add(c);
            cuerpo.add(Box.createVerticalStrut(c == titulo || c == ayuda ? 4 : 10));
        }
        add(cuerpo, BorderLayout.CENTER);

        Botones.primario(btnGuardar);
        Botones.secundario(btnCancelar);
        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pie.setBorder(BorderFactory.createEmptyBorder(4, 22, 16, 22));
        pie.add(btnCancelar);
        pie.add(btnGuardar);
        add(pie, BorderLayout.SOUTH);

        btnCancelar.addActionListener(e -> cerrar());
        btnGuardar.addActionListener(e -> guardar());
        campoActual.alEnter(campoNueva.getCampo()::requestFocusInWindow);
        campoNueva.alEnter(campoRepetir.getCampo()::requestFocusInWindow);
        campoRepetir.alEnter(this::guardar);
        getRootPane().setDefaultButton(btnGuardar);
        getRootPane().registerKeyboardAction(e -> cerrar(), KeyStroke.getKeyStroke("ESCAPE"),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    // Mientras se guarda no se puede cerrar.
    private void cerrar() {
        if (btnCancelar.isEnabled()) {
            dispose();
        }
    }

    private void vaciarCampos() {
        campoActual.setTexto("");
        campoNueva.setTexto("");
        campoRepetir.setTexto("");
    }

    private void guardar() {
        if (!btnGuardar.isEnabled()) {
            return;
        }
        for (CampoValidado c : new CampoValidado[] {campoActual, campoNueva, campoRepetir}) {
            c.limpiar();
        }
        // Solo formato: la regla de longitud y la comprobación de la actual las hace el servicio.
        String actual = campoActual.getTexto();
        String nueva = campoNueva.getTexto();
        String repetida = campoRepetir.getTexto();
        boolean fallo = false;
        if (actual.isEmpty()) {
            campoActual.marcarError("Escribe tu contraseña actual");
            fallo = true;
        }
        if (nueva.isEmpty()) {
            campoNueva.marcarError("Escribe la contraseña nueva");
            fallo = true;
        }
        if (repetida.isEmpty()) {
            campoRepetir.marcarError("Repite la contraseña nueva");
            fallo = true;
        } else if (!repetida.equals(nueva)) {
            campoRepetir.marcarError("Las dos contraseñas nuevas no coinciden");
            fallo = true;
        }
        if (fallo) {
            return;
        }
        btnGuardar.setEnabled(false);
        btnCancelar.setEnabled(false);
        TareaAsync.ejecutar(this, "Guardando contraseña...", () -> auth.cambiarPassword(actual, nueva), r -> {
            btnGuardar.setEnabled(true);
            btnCancelar.setEnabled(true);
            vaciarCampos();
            if (r.ok()) {
                Dialogos.exito(this, "Contraseña cambiada. Úsala la próxima vez que inicies sesión.");
                dispose();
                return;
            }
            String msg = r.mensaje() == null ? "No se pudo cambiar la contraseña." : r.mensaje();
            if (r.camposInvalidos().contains("actual")) {
                campoActual.marcarError(msg);
                campoActual.getCampo().requestFocusInWindow();
            } else if (r.camposInvalidos().contains("nueva")) {
                campoNueva.marcarError(msg);
                campoNueva.getCampo().requestFocusInWindow();
            } else {
                Dialogos.error(this, msg);
            }
        });
    }
}
