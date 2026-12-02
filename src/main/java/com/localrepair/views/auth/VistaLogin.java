package com.localrepair.views.auth;

import com.localrepair.models.Usuario;
import com.localrepair.util.CatalogoDemo;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.PanelNavegable;
import com.localrepair.views.components.CampoValidado;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.PanelTema;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tema;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.function.Consumer;
import java.util.prefs.Preferences;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/** V-01 Iniciar sesion. Solo habla con AuthController. */
public class VistaLogin extends PanelNavegable {
    private static final String PREF_CORREO = "correoRecordado";
    private static final String PREF_RECORDAR = "recordarCorreo";

    private final ContextoApp contexto;
    private final Consumer<Usuario> alEntrar;
    private final Preferences preferencias = Preferences.userNodeForPackage(VistaLogin.class);

    private final CampoValidado campoCorreo = new CampoValidado("Correo electrónico", "nombre@correo.es", false)
        .conIcono(Iconos.sobre());
    private final CampoValidado campoPassword = new CampoValidado("Contraseña", "Tu contraseña", true)
        .conIcono(Iconos.candado());
    private final JCheckBox recordarme = new JCheckBox("Recordarme");
    private final JButton btnEntrar = new JButton("Iniciar Sesión", Iconos.flecha());
    private final ButtonGroup grupoDemo = new ButtonGroup();

    public VistaLogin(ContextoApp contexto, Consumer<Usuario> alEntrar, Runnable irRegistro, Runnable irRecuperar) {
        this.contexto = contexto;
        this.alEntrar = alEntrar;
        setLayout(new BorderLayout());
        PanelTema fondo = new PanelTema(PanelTema.Tipo.FONDO, new BorderLayout());
        add(fondo, BorderLayout.CENTER);

        // Barra superior: codigo de pantalla y modo oscuro.
        JPanel barra = new JPanel(new BorderLayout());
        barra.setOpaque(false);
        barra.setBorder(BorderFactory.createEmptyBorder(16, 20, 0, 20));
        barra.add(Etiqueta.codigo("Iniciar sesión"), BorderLayout.WEST);
        barra.add(new BotonModo(), BorderLayout.EAST);
        fondo.add(barra, BorderLayout.NORTH);

        JPanel columna = new JPanel();
        columna.setOpaque(false);
        columna.setLayout(new BoxLayout(columna, BoxLayout.Y_AXIS));
        columna.setPreferredSize(new Dimension(360, 560));

        columna.add(alineado(cabeceraLogo()));
        columna.add(Box.createVerticalStrut(26));
        columna.add(alineado(new Etiqueta("Iniciar sesión", Etiqueta.Estilo.TITULO)));
        columna.add(Box.createVerticalStrut(4));
        columna.add(alineado(Etiqueta.tenue("Accede con tu cuenta para continuar.")));
        columna.add(Box.createVerticalStrut(18));
        columna.add(alineado(campoCorreo));
        columna.add(Box.createVerticalStrut(10));
        columna.add(alineado(campoPassword));
        columna.add(Box.createVerticalStrut(8));

        JPanel filaOpciones = new JPanel(new BorderLayout());
        filaOpciones.setOpaque(false);
        recordarme.setOpaque(false);
        filaOpciones.add(recordarme, BorderLayout.WEST);
        Etiqueta recuperar = new Etiqueta("Recuperar contraseña", Etiqueta.Estilo.ENLACE);
        hacerEnlace(recuperar, irRecuperar);
        filaOpciones.add(recuperar, BorderLayout.EAST);
        columna.add(alineado(filaOpciones));
        columna.add(Box.createVerticalStrut(14));

        com.localrepair.views.components.Botones.primario(btnEntrar);
        btnEntrar.setHorizontalTextPosition(JButton.LEADING);
        btnEntrar.setIconTextGap(8);
        btnEntrar.setPreferredSize(new Dimension(360, 42));
        btnEntrar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btnEntrar.addActionListener(e -> iniciarSesion());
        columna.add(alineado(btnEntrar));
        columna.add(Box.createVerticalStrut(24));

        columna.add(alineado(new Etiqueta("CUENTAS DE DEMOSTRACIÓN", Etiqueta.Estilo.SECCION)));
        columna.add(Box.createVerticalStrut(8));
        JPanel demo = new JPanel(new GridLayout(1, 3, 8, 0));
        demo.setOpaque(false);
        demo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        demo.add(botonDemoLista("CLIENTE", CatalogoDemo.clientes(), Iconos.usuario()));
        demo.add(botonDemoLista("PROFESIONAL", CatalogoDemo.profesionales(), Iconos.casco()));
        demo.add(botonDemo("ADMINISTRADOR", CuentasDemo.NOMBRE_ADMIN, Iconos.escudo(), CuentasDemo.EMAIL_ADMIN));
        columna.add(alineado(demo));
        columna.add(Box.createVerticalStrut(24));

        JPanel filaRegistro = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        filaRegistro.setOpaque(false);
        filaRegistro.add(Etiqueta.tenue("¿No tienes cuenta? "));
        Etiqueta registro = new Etiqueta("Regístrate", Etiqueta.Estilo.ENLACE);
        hacerEnlace(registro, irRegistro);
        filaRegistro.add(registro);
        columna.add(alineado(filaRegistro));

        JPanel centro = new JPanel(new GridBagLayout());
        centro.setOpaque(false);
        centro.add(columna, new GridBagConstraints());
        fondo.add(centro, BorderLayout.CENTER);

        campoCorreo.alEnter(() -> campoPassword.getCampo().requestFocusInWindow());
        campoPassword.alEnter(this::iniciarSesion);
        // Esc borra la contrasena escrita.
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "limpiarPassword");
        getActionMap().put("limpiarPassword", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                campoPassword.setTexto("");
            }
        });

        // Recordarme guarda solo el correo, nunca la contrasena.
        boolean recordado = preferencias.getBoolean(PREF_RECORDAR, false);
        recordarme.setSelected(recordado);
        if (recordado) {
            campoCorreo.setTexto(preferencias.get(PREF_CORREO, ""));
        }
    }

    @Override
    public void alMostrarse(Object parametro) {
        if (parametro instanceof String correo && !correo.isBlank()) {
            campoCorreo.setTexto(correo);
            campoPassword.setTexto("");
        }
        campoPassword.setTexto("");
        var raiz = SwingUtilities.getRootPane(this);
        if (raiz != null) {
            raiz.setDefaultButton(btnEntrar);
        }
        (campoCorreo.getTexto().isBlank() ? campoCorreo : campoPassword).getCampo().requestFocusInWindow();
    }

    private void iniciarSesion() {
        campoCorreo.limpiar();
        campoPassword.limpiar();
        String correo = campoCorreo.getTexto().trim();
        String clave = campoPassword.getTexto();
        boolean fallo = false;
        if (correo.isEmpty()) {
            campoCorreo.marcarError("Introduce tu correo electrónico.");
            fallo = true;
        } else if (!correo.contains("@")) {
            campoCorreo.marcarError("El correo debe tener un formato válido.");
            fallo = true;
        }
        if (clave.isEmpty()) {
            campoPassword.marcarError("Introduce tu contraseña.");
            fallo = true;
        }
        if (fallo) {
            return;
        }
        btnEntrar.setEnabled(false);
        TareaAsync.ejecutar(this, "Iniciando sesión...", () -> contexto.auth().login(correo, clave), r -> {
            btnEntrar.setEnabled(true);
            if (!r.ok()) {
                campoPassword.setTexto("");
                Dialogos.error(this, r.mensaje());
                campoPassword.getCampo().requestFocusInWindow();
                return;
            }
            guardarCorreo(correo);
            campoPassword.setTexto("");
            alEntrar.accept(r.valor());
        });
    }

    private void guardarCorreo(String correo) {
        try {
            if (recordarme.isSelected()) {
                preferencias.put(PREF_CORREO, correo);
                preferencias.putBoolean(PREF_RECORDAR, true);
            } else {
                preferencias.remove(PREF_CORREO);
                preferencias.putBoolean(PREF_RECORDAR, false);
            }
        } catch (RuntimeException e) {
            // Si el sistema no deja guardar preferencias, el login sigue funcionando.
        }
    }

    private JComponent cabeceraLogo() {
        JPanel p = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        p.setOpaque(false);
        p.add(new javax.swing.JLabel(Iconos.logo(44)));
        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        textos.add(new Etiqueta("LocalRepair", Etiqueta.Estilo.NEGRITA));
        textos.add(Etiqueta.tenue("Reparaciones del hogar de proximidad"));
        p.add(textos);
        return p;
    }

    private JToggleButton botonDemo(String titulo, String nombre, Icon icono, String correo) {
        JToggleButton b = new TarjetaDemo(titulo, nombre, icono);
        grupoDemo.add(b);
        b.addActionListener(e -> {
            campoCorreo.setTexto(correo);
            campoPassword.setTexto(CuentasDemo.CLAVE);
            btnEntrar.requestFocusInWindow();
        });
        return b;
    }

    // Tarjeta con desplegable: al pulsarla sale la lista de cuentas de ese rol. Al elegir una se rellena el
    // formulario y se inicia sesión con ella. Pasa por el mismo login que cualquier usuario.
    private JToggleButton botonDemoLista(String titulo, List<CatalogoDemo.Cuenta> cuentas, Icon icono) {
        JToggleButton b = new TarjetaDemo(titulo, "Elegir de " + cuentas.size() + " ▾", icono);
        b.getAccessibleContext().setAccessibleName("Elegir una cuenta de demostración de " + titulo.toLowerCase());
        grupoDemo.add(b);
        b.addActionListener(e -> {
            JPopupMenu menu = new JPopupMenu();
            for (CatalogoDemo.Cuenta c : cuentas) {
                JMenuItem item = new JMenuItem("<html><b>" + c.nombre() + "</b><br><font size=-2>" + c.detalle()
                    + "</font></html>");
                item.getAccessibleContext().setAccessibleName(c.nombre() + ", " + c.detalle());
                item.addActionListener(ev -> {
                    campoCorreo.setTexto(c.email());
                    campoPassword.setTexto(CuentasDemo.CLAVE);
                    iniciarSesion();
                });
                menu.add(item);
            }
            menu.show(b, 0, b.getHeight());
        });
        return b;
    }

    static void hacerEnlace(Etiqueta etiqueta, Runnable accion) {
        etiqueta.setFocusable(true);
        etiqueta.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                accion.run();
            }
        });
        // Teclado: Enter o espacio sobre el enlace.
        etiqueta.getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke("ENTER"), "abrir");
        etiqueta.getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke("SPACE"), "abrir");
        etiqueta.getActionMap().put("abrir", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                accion.run();
            }
        });
    }

    private static JComponent alineado(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return c;
    }

    /** Tarjeta pequena de cuenta de demostracion: icono, rol y nombre. */
    private static final class TarjetaDemo extends JToggleButton {
        private final String titulo;
        private final String nombre;
        private final Icon icono;

        TarjetaDemo(String titulo, String nombre, Icon icono) {
            this.titulo = titulo;
            this.nombre = nombre;
            this.icono = icono;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setPreferredSize(new Dimension(110, 64));
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            getAccessibleContext().setAccessibleName("Rellenar cuenta de demostración " + titulo);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            RoundRectangle2D forma = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, Tema.RADIO, Tema.RADIO);
            g.setColor(isSelected() ? Tema.azulSuave() : Tema.superficie());
            g.fill(forma);
            g.setColor(isSelected() || isFocusOwner() ? Tema.AZUL : Tema.borde());
            g.draw(forma);
            icono.paintIcon(this, g, 10, 8);
            Font base = getFont();
            g.setFont(base.deriveFont(Font.BOLD, 10.5f));
            FontMetrics fm = g.getFontMetrics();
            g.setColor(Tema.texto());
            g.drawString(titulo, 10, 38);
            g.setFont(base.deriveFont(10f));
            g.setColor(Tema.textoTenue());
            String texto = nombre;
            fm = g.getFontMetrics();
            while (fm.stringWidth(texto) > getWidth() - 14 && texto.length() > 3) {
                texto = texto.substring(0, texto.length() - 2);
            }
            g.drawString(texto, 10, 52);
            g.dispose();
        }
    }
}
