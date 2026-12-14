package com.localrepair.views.components;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.WindowConstants;

/**
 * Ventana que imita un correo y un SMS con el código. Es solo una simulación: la app no envía nada.
 * Se usa al crear la cuenta y al recuperar la contraseña. Solo hay una abierta a la vez.
 */
public final class VentanaMensajesSimulados extends JDialog {
    private static VentanaMensajesSimulados actual;

    // Tarjetas de los mensajes, una debajo de otra.
    private final JPanel lista = new JPanel();

    private VentanaMensajesSimulados(Window padre) {
        super(padre, "Mensajes simulados", ModalityType.MODELESS);
        setDefaultCloseOperation(WindowConstants.HIDE_ON_CLOSE);
        lista.setOpaque(false);
        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
    }

    /** Correo y SMS del registro. */
    public static void mostrarRegistro(Component origen, String email, String codigoCorreo, String telefono,
                                       String codigoSms, int minutos) {
        VentanaMensajesSimulados v = nueva(origen);
        v.lista.add(tarjetaCorreo(email, "Verifica tu correo",
            "Escribe este código en LocalRepair para confirmar tu correo.", codigoCorreo, minutos));
        v.lista.add(Box.createVerticalStrut(10));
        v.lista.add(tarjetaSms(telefono, codigoSms, minutos));
        v.terminar(origen);
    }

    /** Correo de recuperar la contraseña. */
    public static void mostrarRecuperacion(Component origen, String email, String codigo, int minutos) {
        VentanaMensajesSimulados v = nueva(origen);
        v.lista.add(tarjetaCorreo(email, "Restablece tu contraseña",
            "Escribe este código en LocalRepair junto con tu nueva contraseña.", codigo, minutos));
        v.terminar(origen);
    }

    /** Vuelve a enseñar la última ventana si se había cerrado con el botón. */
    public static void volverAMostrar() {
        if (actual != null) {
            actual.setVisible(true);
            actual.toFront();
        }
    }

    /** Cierra y olvida la ventana, por ejemplo al salir de la pantalla o al terminar. */
    public static void cerrar() {
        if (actual != null) {
            actual.dispose();
            actual = null;
        }
    }

    // ---- Construcción ----

    private static VentanaMensajesSimulados nueva(Component origen) {
        cerrar();
        Window padre = origen == null ? null : SwingUtilities.getWindowAncestor(origen);
        actual = new VentanaMensajesSimulados(padre);
        return actual;
    }

    private void terminar(Component origen) {
        PanelTema fondo = new PanelTema(PanelTema.Tipo.FONDO, new BorderLayout(0, 10));
        fondo.setBorder(BorderFactory.createEmptyBorder(14, 14, 10, 14));
        fondo.add(avisoSimulacion(), BorderLayout.NORTH);
        fondo.add(lista, BorderLayout.CENTER);

        JButton btnCerrar = new JButton("Cerrar");
        Botones.secundario(btnCerrar);
        btnCerrar.addActionListener(e -> setVisible(false));
        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pie.setOpaque(false);
        pie.add(btnCerrar);
        fondo.add(pie, BorderLayout.SOUTH);

        setContentPane(fondo);
        // Enter y Esc cierran. Tab recorre los códigos, que se pueden copiar, y el botón.
        getRootPane().setDefaultButton(btnCerrar);
        getRootPane().registerKeyboardAction(e -> setVisible(false), KeyStroke.getKeyStroke("ESCAPE"),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setMinimumSize(new Dimension(380, getHeight()));
        setResizable(false);
        colocar(origen);
        setVisible(true);
    }

    // Arriba a la izquierda de la ventana principal, para no tapar los campos donde se escriben los códigos.
    private void colocar(Component origen) {
        Window padre = getOwner();
        if (padre == null || !padre.isShowing()) {
            setLocationRelativeTo(origen);
            return;
        }
        setLocation(padre.getX() + 24, padre.getY() + 56);
    }

    private static JComponent avisoSimulacion() {
        Recuadro r = new Recuadro(() -> Tema.conAlfa(Tema.naranja(), 30), Tema::naranja);
        r.setLayout(new BorderLayout(10, 0));
        r.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        r.add(new Etiqueta("", Iconos.aviso(20, Tema::naranja), Etiqueta.Estilo.NORMAL), BorderLayout.WEST);
        r.add(new Etiqueta("<html><div style='width:280px'><b>Simulación.</b> No se ha enviado ningún correo "
            + "ni SMS de verdad. Los códigos solo se ven en esta ventana.</div></html>", Etiqueta.Estilo.NORMAL),
            BorderLayout.CENTER);
        return r;
    }

    private static JComponent tarjetaCorreo(String email, String asunto, String texto, String codigo, int minutos) {
        Tarjeta t = new Tarjeta();
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.add(cabecera(Iconos.sobre(20, Tema::acento), "Correo simulado"));
        t.add(Box.createVerticalStrut(8));
        t.add(alineado(Etiqueta.tenue("De: LocalRepair, mensaje de prueba")));
        t.add(alineado(Etiqueta.tenue("Para: " + email)));
        t.add(alineado(Etiqueta.tenue("Asunto: " + asunto)));
        t.add(Box.createVerticalStrut(10));
        t.add(alineado(new Etiqueta("<html><div style='width:300px'>" + texto + "</div></html>",
            Etiqueta.Estilo.NORMAL)));
        t.add(Box.createVerticalStrut(8));
        t.add(alineado(cajaCodigo(codigo, "Código del correo")));
        t.add(Box.createVerticalStrut(6));
        t.add(alineado(Etiqueta.tenue("Caduca en " + minutos + " minutos.")));
        return alineado(t);
    }

    private static JComponent tarjetaSms(String telefono, String codigo, int minutos) {
        Tarjeta t = new Tarjeta();
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.add(cabecera(Iconos.telefono(20, Tema::acento), "SMS simulado"));
        t.add(Box.createVerticalStrut(8));
        t.add(alineado(Etiqueta.tenue("Para: " + telefono)));
        t.add(Box.createVerticalStrut(8));
        // Burbuja de mensaje como en un móvil.
        Recuadro burbuja = new Recuadro(Tema::azulSuave, Tema::azulSuave);
        burbuja.setLayout(new BoxLayout(burbuja, BoxLayout.Y_AXIS));
        burbuja.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        burbuja.add(alineado(new Etiqueta("LocalRepair: tu código de verificación es", Etiqueta.Estilo.NORMAL)));
        burbuja.add(alineado(campoCodigo(codigo, "Código del SMS")));
        burbuja.add(alineado(new Etiqueta("Caduca en " + minutos + " minutos.", Etiqueta.Estilo.NORMAL)));
        t.add(alineado(burbuja));
        return alineado(t);
    }

    private static JComponent cabecera(Icon icono, String titulo) {
        return alineado(new Etiqueta(titulo, icono, Etiqueta.Estilo.NEGRITA));
    }

    private static JComponent cajaCodigo(String codigo, String nombreAccesible) {
        Recuadro caja = new Recuadro(Tema::fondo, Tema::borde);
        caja.setLayout(new FlowLayout(FlowLayout.CENTER, 0, 4));
        caja.add(campoCodigo(codigo, nombreAccesible));
        return caja;
    }

    // Campo de solo lectura: se puede enfocar con Tab y copiar con Ctrl+C.
    private static JTextField campoCodigo(String codigo, String nombreAccesible) {
        JTextField campo = new JTextField(codigo);
        campo.setEditable(false);
        campo.setOpaque(false);
        campo.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        Font base = UIManager.getFont("Label.font");
        campo.setFont((base != null ? base : campo.getFont()).deriveFont(Font.BOLD, 24f));
        campo.setColumns(codigo.length());
        campo.getAccessibleContext().setAccessibleName(nombreAccesible);
        return campo;
    }

    private static <T extends JComponent> T alineado(T c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        return c;
    }

    /** Recuadro redondeado con relleno y borde del tema. Se repinta solo al cambiar de modo. */
    private static final class Recuadro extends JPanel {
        private final Supplier<Color> relleno;
        private final Supplier<Color> borde;

        private Recuadro(Supplier<Color> relleno, Supplier<Color> borde) {
            this.relleno = relleno;
            this.borde = borde;
            setOpaque(false);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(relleno.get());
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, Tema.RADIO, Tema.RADIO));
            g.setColor(borde.get());
            g.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 2, getHeight() - 2, Tema.RADIO, Tema.RADIO));
            g.dispose();
        }
    }
}
