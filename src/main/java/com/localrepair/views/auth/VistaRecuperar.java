package com.localrepair.views.auth;

import com.localrepair.views.ContextoApp;
import com.localrepair.views.PanelNavegable;
import com.localrepair.views.components.CampoValidado;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.PanelTema;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tarjeta;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.util.function.Consumer;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/** Recuperar contrasena en dos pasos: 1) pedir el correo, 2) codigo recibido y nueva contrasena. */
public class VistaRecuperar extends PanelNavegable {
    private static final String PASO_CORREO = "correo";
    private static final String PASO_CODIGO = "codigo";

    private final ContextoApp contexto;
    private final Consumer<String> alTerminar;

    private final CardLayout pasos = new CardLayout();
    private final JPanel contenedorPasos = new JPanel(pasos);
    private final CampoValidado correo = new CampoValidado("Correo electrónico", "nombre@correo.es", false)
        .conIcono(Iconos.sobre());
    private final CampoValidado codigo = new CampoValidado("Código recibido", "Código de 8 caracteres", false);
    private final CampoValidado nueva = new CampoValidado("Nueva contraseña", "Mínimo 8 caracteres", true)
        .conIcono(Iconos.candado());
    private final Etiqueta mensajeNeutro = Etiqueta.tenue(" ");
    private final JButton btnEnviar = new JButton("Enviar instrucciones");
    private final JButton btnRestablecer = new JButton("Restablecer contraseña");

    /**
     * @param volver     vuelve al login sin cambios (Esc y boton Volver)
     * @param alTerminar vuelve al login con el correo rellenado cuando la contrasena se ha restablecido
     */
    public VistaRecuperar(ContextoApp contexto, Runnable volver, Consumer<String> alTerminar) {
        this.contexto = contexto;
        this.alTerminar = alTerminar;
        setLayout(new BorderLayout());
        PanelTema fondo = new PanelTema(PanelTema.Tipo.FONDO, new BorderLayout());
        add(fondo, BorderLayout.CENTER);

        JPanel barra = new JPanel(new BorderLayout());
        barra.setOpaque(false);
        barra.setBorder(BorderFactory.createEmptyBorder(16, 20, 0, 20));
        barra.add(Etiqueta.codigo("Recuperar contraseña"), BorderLayout.WEST);
        barra.add(new BotonModo(), BorderLayout.EAST);
        fondo.add(barra, BorderLayout.NORTH);

        Tarjeta tarjeta = new Tarjeta(new BorderLayout(0, 12));
        tarjeta.setPreferredSize(new Dimension(440, 430));
        JPanel cabecera = new JPanel();
        cabecera.setOpaque(false);
        cabecera.setLayout(new BoxLayout(cabecera, BoxLayout.Y_AXIS));
        cabecera.add(alineado(new Etiqueta("Recuperar contraseña", Etiqueta.Estilo.TITULO)));
        cabecera.add(Box.createVerticalStrut(4));
        cabecera.add(alineado(Etiqueta.tenue("Te ayudamos a volver a entrar en tu cuenta.")));
        tarjeta.add(cabecera, BorderLayout.NORTH);

        contenedorPasos.setOpaque(false);
        contenedorPasos.add(crearPasoCorreo(volver), PASO_CORREO);
        contenedorPasos.add(crearPasoCodigo(volver), PASO_CODIGO);
        tarjeta.add(contenedorPasos, BorderLayout.CENTER);

        JPanel centro = new JPanel(new GridBagLayout());
        centro.setOpaque(false);
        centro.add(tarjeta, new GridBagConstraints());
        fondo.add(centro, BorderLayout.CENTER);

        correo.alEnter(this::pedirCodigo);
        nueva.alEnter(this::restablecer);
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "volver");
        getActionMap().put("volver", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                volver.run();
            }
        });
    }

    @Override
    public void alMostrarse(Object parametro) {
        pasos.show(contenedorPasos, PASO_CORREO);
        codigo.setTexto("");
        nueva.setTexto("");
        mensajeNeutro.setText(" ");
        if (parametro instanceof String c && !c.isBlank()) {
            correo.setTexto(c);
        }
        var raiz = SwingUtilities.getRootPane(this);
        if (raiz != null) {
            raiz.setDefaultButton(btnEnviar);
        }
        correo.getCampo().requestFocusInWindow();
    }

    private JComponent crearPasoCorreo(Runnable volver) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.add(alineado(Etiqueta.tenue("Paso 1 de 2: indica el correo con el que te registraste.")));
        p.add(Box.createVerticalStrut(12));
        p.add(alineado(correo));
        p.add(Box.createVerticalStrut(16));
        btnEnviar.putClientProperty("JButton.buttonType", "default");
        btnEnviar.addActionListener(e -> pedirCodigo());
        p.add(alineado(botones(volver, btnEnviar)));
        return p;
    }

    private JComponent crearPasoCodigo(Runnable volver) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.add(alineado(mensajeNeutro));
        p.add(Box.createVerticalStrut(4));
        p.add(alineado(Etiqueta.tenue("<html><div style='width:360px'>Versión de demostración: el código no llega "
            + "por correo. Se guarda en el archivo de prueba logs/correo_simulado.txt.</div></html>")));
        p.add(Box.createVerticalStrut(10));
        p.add(alineado(codigo));
        p.add(Box.createVerticalStrut(8));
        p.add(alineado(nueva));
        p.add(Box.createVerticalStrut(16));
        btnRestablecer.putClientProperty("JButton.buttonType", "default");
        btnRestablecer.addActionListener(e -> restablecer());
        p.add(alineado(botones(volver, btnRestablecer)));
        return p;
    }

    private static JPanel botones(Runnable volver, JButton principal) {
        JPanel b = new JPanel(new BorderLayout(10, 0));
        b.setOpaque(false);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        JButton btnVolver = new JButton("Volver");
        btnVolver.addActionListener(e -> volver.run());
        b.add(btnVolver, BorderLayout.WEST);
        b.add(principal, BorderLayout.CENTER);
        return b;
    }

    private static JComponent alineado(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return c;
    }

    // ---- Acciones ----

    private void pedirCodigo() {
        correo.limpiar();
        String c = correo.getTexto().trim();
        if (c.isEmpty() || !c.contains("@")) {
            correo.marcarError("Introduce un correo electrónico válido.");
            return;
        }
        btnEnviar.setEnabled(false);
        TareaAsync.ejecutar(this, "Enviando instrucciones...", () -> contexto.auth().solicitarRecuperacion(c), r -> {
            btnEnviar.setEnabled(true);
            if (!r.ok()) {
                correo.marcarError(r.mensaje());
                return;
            }
            // Mensaje neutro del controlador: no dice si el correo existe.
            mensajeNeutro.setText("<html><div style='width:360px'>" + r.valor() + "</div></html>");
            alineado(mensajeNeutro); // recalcula el alto para que no se corte el texto
            pasos.show(contenedorPasos, PASO_CODIGO);
            var raiz = SwingUtilities.getRootPane(this);
            if (raiz != null) {
                raiz.setDefaultButton(btnRestablecer);
            }
            codigo.getCampo().requestFocusInWindow();
        });
    }

    private void restablecer() {
        codigo.limpiar();
        nueva.limpiar();
        boolean fallo = false;
        if (codigo.getTexto().isBlank()) {
            codigo.marcarError("Introduce el código recibido.");
            fallo = true;
        }
        if (nueva.getTexto().length() < 8) {
            nueva.marcarError("La contraseña debe tener al menos 8 caracteres.");
            fallo = true;
        }
        if (fallo) {
            return;
        }
        String c = correo.getTexto().trim();
        String tokenIntroducido = codigo.getTexto().trim();
        String clave = nueva.getTexto();
        btnRestablecer.setEnabled(false);
        TareaAsync.ejecutar(this, "Restableciendo contraseña...",
            () -> contexto.auth().restablecer(c, tokenIntroducido, clave), r -> {
                btnRestablecer.setEnabled(true);
                if (r.ok()) {
                    nueva.setTexto("");
                    codigo.setTexto("");
                    Dialogos.exito(this, "Contraseña restablecida. Ya puedes iniciar sesión.");
                    alTerminar.accept(c);
                } else {
                    codigo.marcarError(r.mensaje());
                }
            });
    }

}
