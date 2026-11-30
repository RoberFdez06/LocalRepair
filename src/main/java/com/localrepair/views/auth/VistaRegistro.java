package com.localrepair.views.auth;

import com.localrepair.views.components.Scroll;
import com.localrepair.controllers.Resultado;
import com.localrepair.dto.RegistroUsuarioDTO;
import com.localrepair.enums.RolUsuario;
import com.localrepair.models.Usuario;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.PanelNavegable;
import com.localrepair.views.components.CampoValidado;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.PanelTema;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tema;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** V-02 Crear cuenta (cliente o profesional). Solo habla con AuthController. */
public class VistaRegistro extends PanelNavegable {
    private static final int MIN_PASSWORD = 8;
    private static final Color AZUL_PANEL = new Color(0x2563EB);

    private final ContextoApp contexto;
    private final Consumer<String> alRegistrar;

    private final JToggleButton pestanaCliente = new JToggleButton("Cliente", true);
    private final JToggleButton pestanaProfesional = new JToggleButton("Profesional");
    private final CampoValidado nombre = new CampoValidado("Nombre", "Roberto", false);
    private final CampoValidado apellidos = new CampoValidado("Apellidos", "Fernández Ruiz", false);
    private final CampoValidado email = new CampoValidado("Email", "nombre@correo.es", false);
    private final CampoValidado nif = new CampoValidado("NIF", "12345678Z", false);
    private final CampoValidado telefono = new CampoValidado("Teléfono", "600 000 000", false);
    private final JPanel filaNif = fila(nif, telefono);
    private final CampoValidado password = new CampoValidado("Contraseña", "Mínimo 8 caracteres", true);
    private final CampoValidado tarifa = new CampoValidado("Tarifa/hora (€)", "35,00", false);
    private final CampoValidado radio = new CampoValidado("Radio de cobertura (km)", "15", false);
    private final CampoValidado codigoPostal = new CampoValidado("Código postal base", "41001", false);
    private final JPanel zonaProfesional = new JPanel();
    private final JButton btnCrear = new JButton("Crear cuenta");
    private final JButton btnVolver = new JButton("Volver");
    private final Etiqueta enlaceRecuperar = new Etiqueta("¿Has olvidado la contraseña?", Etiqueta.Estilo.ENLACE);
    private final Etiqueta enlaceRecuperarNif = new Etiqueta("¿Has olvidado la contraseña?", Etiqueta.Estilo.ENLACE);

    public VistaRegistro(ContextoApp contexto, Runnable volver, Consumer<String> alRegistrar,
                         Consumer<String> irRecuperar) {
        this.contexto = contexto;
        this.alRegistrar = alRegistrar;
        setLayout(new BorderLayout());
        // Cada enlace solo se ve cuando su dato ya tiene cuenta; al cambiar el dato se oculta.
        enlaceRecuperar.setVisible(false);
        VistaLogin.hacerEnlace(enlaceRecuperar, () -> irRecuperar.accept(email.getTexto().trim()));
        ocultarAlEscribir(email, enlaceRecuperar);
        // Con el NIF repetido no se sabe qué correo tiene la cuenta, así que no se rellena.
        enlaceRecuperarNif.setVisible(false);
        VistaLogin.hacerEnlace(enlaceRecuperarNif, () -> irRecuperar.accept(""));
        ocultarAlEscribir(nif, enlaceRecuperarNif);

        JPanel dividido = new JPanel(new GridLayout(1, 2));
        dividido.add(crearPanelIzquierdo());
        dividido.add(crearPanelDerecho(volver));
        add(dividido, BorderLayout.CENTER);
        mostrarRol(RolUsuario.CLIENTE);

        // Enter en el ultimo campo envia; Esc vuelve (RNF-13).
        password.alEnter(this::crearCuenta);
        codigoPostal.alEnter(this::crearCuenta);
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "volver");
        getActionMap().put("volver", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                volver.run();
            }
        });
    }

    private static void ocultarAlEscribir(CampoValidado campo, JComponent enlace) {
        campo.getCampo().getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                enlace.setVisible(false);
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                enlace.setVisible(false);
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                enlace.setVisible(false);
            }
        });
    }

    @Override
    public void alMostrarse(Object parametro) {
        var raiz = SwingUtilities.getRootPane(this);
        if (raiz != null) {
            raiz.setDefaultButton(btnCrear);
        }
        nombre.getCampo().requestFocusInWindow();
    }

    // ---- Panel azul de la izquierda ----

    private JComponent crearPanelIzquierdo() {
        JPanel azul = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setColor(AZUL_PANEL);
                g.fillRect(0, 0, getWidth(), getHeight());
                // Cuadricula tipo plano.
                g.setColor(new Color(255, 255, 255, 18));
                g.setStroke(new BasicStroke(1f));
                for (int x = 0; x < getWidth(); x += 32) {
                    g.drawLine(x, 0, x, getHeight());
                }
                for (int y = 0; y < getHeight(); y += 32) {
                    g.drawLine(0, y, getWidth(), y);
                }
                g.dispose();
            }
        };
        azul.setBorder(BorderFactory.createEmptyBorder(40, 40, 28, 40));
        azul.setPreferredSize(new Dimension(520, 600));

        azul.add(textoBlanco("LocalRepair", 11, false, 170), BorderLayout.NORTH);

        JPanel centro = new JPanel();
        centro.setOpaque(false);
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));
        centro.add(Box.createVerticalGlue());
        JComponent lema = new Etiqueta("<html><div style='width:360px'>De la avería al técnico acreditado, "
            + "sin intermediarios opacos.</div></html>", Etiqueta.Estilo.TITULO);
        lema.setForeground(Color.WHITE);
        lema.setFont(lema.getFont().deriveFont(java.awt.Font.BOLD, 30f));
        lema.setAlignmentX(LEFT_ALIGNMENT);
        centro.add(lema);
        centro.add(Box.createVerticalStrut(14));
        JComponent texto = textoBlanco("<html><div style='width:380px'>Triaje con IA, presupuestos comparables, "
            + "pago retenido en garantía y un libro técnico digital para cada vivienda.</div></html>", 13, false, 215);
        texto.setAlignmentX(LEFT_ALIGNMENT);
        centro.add(texto);
        centro.add(Box.createVerticalStrut(24));
        JPanel ventajas = new JPanel(new GridLayout(1, 3, 10, 0));
        ventajas.setOpaque(false);
        ventajas.setAlignmentX(LEFT_ALIGNMENT);
        ventajas.setMaximumSize(new Dimension(420, 80));
        ventajas.add(ventaja("Técnicos acreditados"));
        ventajas.add(ventaja("Agenda sin solapes"));
        ventajas.add(ventaja("Comisión transparente"));
        centro.add(ventajas);
        centro.add(Box.createVerticalGlue());
        azul.add(centro, BorderLayout.CENTER);

        azul.add(textoBlanco("© 2026 LocalRepair", 11, false, 170), BorderLayout.SOUTH);
        return azul;
    }

    private static JComponent ventaja(String titulo) {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(new Color(255, 255, 255, 28));
                g.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, Tema.RADIO, Tema.RADIO));
                g.setColor(new Color(255, 255, 255, 80));
                g.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 2, getHeight() - 2, Tema.RADIO, Tema.RADIO));
                g.dispose();
            }
        };
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        p.add(Box.createVerticalStrut(6));
        p.add(textoBlanco("<html>" + titulo + "</html>", 12, true, 255));
        return p;
    }

    private static JComponent textoBlanco(String texto, int tam, boolean negrita, int alfa) {
        javax.swing.JLabel l = new javax.swing.JLabel(texto);
        l.setFont(l.getFont().deriveFont(negrita ? java.awt.Font.BOLD : java.awt.Font.PLAIN, (float) tam));
        l.setForeground(new Color(255, 255, 255, alfa));
        return l;
    }

    // ---- Panel derecho: formulario ----

    private JComponent crearPanelDerecho(Runnable volver) {
        PanelTema derecho = new PanelTema(PanelTema.Tipo.FONDO, new BorderLayout());

        JPanel barra = new JPanel(new BorderLayout());
        barra.setOpaque(false);
        barra.setBorder(BorderFactory.createEmptyBorder(16, 24, 0, 24));
        barra.add(Etiqueta.codigo("Registro de usuario"), BorderLayout.WEST);
        barra.add(new BotonModo(), BorderLayout.EAST);
        derecho.add(barra, BorderLayout.NORTH);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createEmptyBorder(8, 48, 24, 48));
        form.add(Box.createVerticalGlue());

        JPanel cabecera = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        cabecera.setOpaque(false);
        cabecera.add(new javax.swing.JLabel(Iconos.logo(34)));
        JPanel t = new JPanel();
        t.setOpaque(false);
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));
        t.add(new Etiqueta("LocalRepair", Etiqueta.Estilo.NEGRITA));
        t.add(Etiqueta.tenue("Reparaciones del hogar de proximidad"));
        cabecera.add(t);
        form.add(alineado(cabecera));
        form.add(Box.createVerticalStrut(18));
        form.add(alineado(new Etiqueta("Crear cuenta", Etiqueta.Estilo.TITULO)));
        form.add(Box.createVerticalStrut(2));
        form.add(alineado(Etiqueta.tenue("Elige cómo vas a usar LocalRepair.")));
        form.add(Box.createVerticalStrut(12));

        JPanel pestanas = new JPanel(new GridLayout(1, 2, 0, 0));
        pestanas.setOpaque(false);
        pestanas.setMaximumSize(new Dimension(220, 34));
        ButtonGroup grupo = new ButtonGroup();
        for (JToggleButton b : new JToggleButton[] {pestanaCliente, pestanaProfesional}) {
            grupo.add(b);
            b.putClientProperty("JButton.buttonType", "roundRect");
            pestanas.add(b);
        }
        pestanaCliente.addActionListener(e -> mostrarRol(RolUsuario.CLIENTE));
        pestanaProfesional.addActionListener(e -> mostrarRol(RolUsuario.PROFESIONAL));
        form.add(alineado(pestanas));
        form.add(Box.createVerticalStrut(14));

        form.add(alineado(fila(nombre, apellidos)));
        form.add(Box.createVerticalStrut(8));
        form.add(alineado(email));
        form.add(alineado(enlaceRecuperar));
        form.add(Box.createVerticalStrut(8));
        form.add(alineado(filaNif));
        form.add(alineado(enlaceRecuperarNif));
        form.add(Box.createVerticalStrut(8));
        form.add(alineado(password));
        form.add(Box.createVerticalStrut(2));
        form.add(alineado(Etiqueta.tenue("Mínimo " + MIN_PASSWORD + " caracteres.")));

        zonaProfesional.setOpaque(false);
        zonaProfesional.setLayout(new BoxLayout(zonaProfesional, BoxLayout.Y_AXIS));
        zonaProfesional.add(Box.createVerticalStrut(8));
        zonaProfesional.add(alineado(fila(tarifa, radio)));
        zonaProfesional.add(Box.createVerticalStrut(8));
        zonaProfesional.add(alineado(codigoPostal));
        form.add(alineado(zonaProfesional));
        form.add(Box.createVerticalStrut(16));

        JPanel botones = new JPanel(new BorderLayout(10, 0));
        botones.setOpaque(false);
        botones.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btnVolver.addActionListener(e -> volver.run());
        btnCrear.putClientProperty("JButton.buttonType", "default");
        btnCrear.addActionListener(e -> crearCuenta());
        botones.add(btnVolver, BorderLayout.WEST);
        botones.add(btnCrear, BorderLayout.CENTER);
        form.add(alineado(botones));
        form.add(Box.createVerticalGlue());

        JScrollPane scroll = new JScrollPane(form);
        Scroll.configurar(scroll);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        derecho.add(scroll, BorderLayout.CENTER);
        return derecho;
    }

    private static JPanel fila(JComponent a, JComponent b) {
        // La altura máxima sigue a la preferida para que quepa el mensaje de error.
        JPanel p = new JPanel(new GridLayout(1, 2, 12, 0)) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        p.setOpaque(false);
        p.add(a);
        p.add(b);
        return p;
    }

    private static JComponent alineado(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return c;
    }

    private RolUsuario rolElegido() {
        return pestanaProfesional.isSelected() ? RolUsuario.PROFESIONAL : RolUsuario.CLIENTE;
    }

    /** El telefono solo se guarda para clientes y la tarifa, radio y codigo postal solo para profesionales. */
    private void mostrarRol(RolUsuario rol) {
        boolean pro = rol == RolUsuario.PROFESIONAL;
        // Se quita de la fila, no solo se oculta, para que el NIF ocupe todo el ancho.
        if (pro) {
            filaNif.remove(telefono);
        } else {
            filaNif.add(telefono);
        }
        zonaProfesional.setVisible(pro);
        limpiarAvisos();
        revalidate();
        repaint();
    }

    private void limpiarAvisos() {
        for (CampoValidado c : todos()) {
            c.limpiar();
        }
        enlaceRecuperar.setVisible(false);
        enlaceRecuperarNif.setVisible(false);
    }

    private List<CampoValidado> todos() {
        return List.of(nombre, apellidos, email, nif, telefono, password, tarifa, radio, codigoPostal);
    }

    // ---- Envio ----

    private void crearCuenta() {
        limpiarAvisos();
        RolUsuario rol = rolElegido();
        List<String> faltan = new ArrayList<>();
        exigir(nombre, "Introduce tu nombre.", faltan);
        exigir(apellidos, "Introduce tus apellidos.", faltan);
        exigir(email, "Introduce tu correo electrónico.", faltan);
        if (!email.getTexto().isBlank() && !email.getTexto().contains("@")) {
            email.marcarError("El correo debe tener un formato válido.");
            faltan.add("email");
        }
        exigir(nif, "Introduce tu NIF.", faltan);
        if (password.getTexto().length() < MIN_PASSWORD) {
            password.marcarError("La contraseña debe tener al menos " + MIN_PASSWORD + " caracteres.");
            faltan.add("password");
        }
        BigDecimal tarifaNum = null;
        Integer radioNum = null;
        if (rol == RolUsuario.CLIENTE) {
            exigir(telefono, "Introduce tu teléfono.", faltan);
        } else {
            tarifaNum = leerDecimal(tarifa, faltan);
            radioNum = leerEntero(radio, faltan);
            exigir(codigoPostal, "Introduce el código postal.", faltan);
        }
        if (!faltan.isEmpty()) {
            return;
        }
        RegistroUsuarioDTO dto = new RegistroUsuarioDTO(nombre.getTexto().trim(), apellidos.getTexto().trim(),
            email.getTexto().trim(), nif.getTexto(), password.getTexto(), rol,
            rol == RolUsuario.CLIENTE ? telefono.getTexto().trim() : null, null,
            tarifaNum, radioNum, rol == RolUsuario.PROFESIONAL ? codigoPostal.getTexto().trim() : null);
        btnCrear.setEnabled(false);
        TareaAsync.ejecutar(this, "Creando tu cuenta...", () -> contexto.auth().registrar(dto), r -> {
            btnCrear.setEnabled(true);
            if (r.ok()) {
                password.setTexto("");
                String mensaje = "Cuenta creada. Ya puedes iniciar sesión.";
                if (dto.rol() == RolUsuario.PROFESIONAL) {
                    mensaje += "\nAntes de poder ofertar, pide una acreditación en \"Mi perfil\"."
                        + "\nUn administrador tiene que validarla.";
                }
                Dialogos.exito(this, mensaje);
                alRegistrar.accept(dto.email());
            } else {
                resaltarFallo(r);
            }
        });
    }

    private static void exigir(CampoValidado campo, String mensaje, List<String> faltan) {
        if (campo.getTexto().isBlank()) {
            campo.marcarError(mensaje);
            faltan.add(mensaje);
        }
    }

    private static BigDecimal leerDecimal(CampoValidado campo, List<String> faltan) {
        try {
            return new BigDecimal(campo.getTexto().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            campo.marcarError("Introduce un importe válido, por ejemplo 35,00.");
            faltan.add("tarifa");
            return null;
        }
    }

    private static Integer leerEntero(CampoValidado campo, List<String> faltan) {
        try {
            return Integer.valueOf(campo.getTexto().trim());
        } catch (NumberFormatException e) {
            campo.marcarError("Introduce un número entero de kilómetros.");
            faltan.add("radio");
            return null;
        }
    }

    /** Marca los campos que el controlador devuelve como invalidos; si no hay ninguno, muestra un dialogo. */
    private void resaltarFallo(Resultado<Usuario> r) {
        boolean marcado = false;
        String mensaje = r.mensaje() == null ? "" : r.mensaje();
        // El NIF repetido va primero: su mensaje también empieza por "Ya existe una cuenta".
        if (mensaje.toLowerCase(Locale.ROOT).contains("ya existe una cuenta con ese nif")) {
            // Texto corto porque el campo ocupa media fila; el enlace de debajo propone recuperar la contraseña.
            nif.marcarError("Ya existe una cuenta con ese NIF.");
            enlaceRecuperarNif.setVisible(true);
            return;
        }
        if (mensaje.toLowerCase(Locale.ROOT).contains("ya existe una cuenta")) {
            email.marcarError(mensaje);
            enlaceRecuperar.setVisible(true);
            return;
        }
        List<String> pistas = new ArrayList<>();
        r.camposInvalidos().forEach(c -> pistas.add(c.toLowerCase(Locale.ROOT)));
        pistas.add(mensaje.toLowerCase(Locale.ROOT));
        marcado |= marcarSi(nombre, pistas, "nombre", mensaje, "apellidos");
        marcado |= marcarSi(apellidos, pistas, "apellidos", mensaje, null);
        marcado |= marcarSi(email, pistas, "correo", mensaje, null);
        marcado |= marcarSi(nif, pistas, "nif", mensaje, null);
        marcado |= marcarSi(telefono, pistas, "teléfono", mensaje, null);
        marcado |= marcarSi(password, pistas, "contraseña", mensaje, null);
        marcado |= marcarSi(tarifa, pistas, "tarifa", mensaje, null);
        marcado |= marcarSi(radio, pistas, "radio", mensaje, null);
        marcado |= marcarSi(codigoPostal, pistas, "código postal", mensaje, null);
        if (!marcado) {
            Dialogos.error(this, mensaje);
        }
    }

    private boolean marcarSi(CampoValidado campo, List<String> pistas, String clave, String mensaje, String excluir) {
        if (!campo.isShowing()) {
            return false;
        }
        for (String p : pistas) {
            if (p.contains(clave) && (excluir == null || !p.contains(excluir))) {
                campo.marcarError(mensaje);
                return true;
            }
        }
        return false;
    }
}
