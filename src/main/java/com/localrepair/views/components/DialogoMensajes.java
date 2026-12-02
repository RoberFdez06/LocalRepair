package com.localrepair.views.components;

import com.localrepair.controllers.Resultado;
import com.localrepair.models.Mensaje;
import com.localrepair.util.TextosEnum;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;

/**
 * Conversacion de una solicitud entre el cliente y un profesional (RF-31). Solo pinta los mensajes y manda lo
 * escrito al controlador. Quien lo abre pasa las dos llamadas; las reglas las aplica el servicio.
 */
public class DialogoMensajes extends JDialog {
    private static final Logger LOG = Logger.getLogger(DialogoMensajes.class.getName());
    private static final int ANCHO_BURBUJA = 380;
    // Cada cuánto se miran mensajes nuevos con la ventana abierta.
    private static final int REFRESCO_MS = 10_000;

    private final int idOtroUsuario;
    private final String nombreOtro;
    private final Supplier<Resultado<List<Mensaje>>> cargador;
    private final Function<String, Resultado<Mensaje>> enviador;
    private final Supplier<Resultado<Integer>> marcador;

    private final JPanel lista = new JPanel();
    private final Etiqueta lblVacio = Etiqueta.tenue("Todavía no hay mensajes. Escribe el primero.");
    private final JTextField campo = new JTextField();
    private final JButton btnEnviar = new JButton("Enviar");
    private final JButton btnActualizar = new JButton("Actualizar");
    private final JButton btnCerrar = new JButton("Cerrar");
    private JScrollPane scroll;
    private boolean enviando;
    private boolean recargando;
    private boolean recargaPendiente;
    private int mostrados = -1;
    private final javax.swing.Timer refresco = new javax.swing.Timer(REFRESCO_MS, e -> refrescarSilencioso());

    private DialogoMensajes(Window padre, String titulo, int idOtroUsuario, String nombreOtro,
                            Supplier<Resultado<List<Mensaje>>> cargador,
                            Function<String, Resultado<Mensaje>> enviador,
                            Supplier<Resultado<Integer>> marcador) {
        super(padre, titulo, ModalityType.APPLICATION_MODAL);
        this.marcador = marcador;
        this.idOtroUsuario = idOtroUsuario;
        this.nombreOtro = nombreOtro;
        this.cargador = cargador;
        this.enviador = enviador;
        construir(titulo);
        pack();
        setLocationRelativeTo(padre);
        refresco.setRepeats(true);
        // La primera carga espera a que la ventana esté en pantalla para centrar bien el indicador.
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                recargar();
                refresco.start();
            }

            @Override
            public void windowClosed(WindowEvent e) {
                refresco.stop();
            }
        });
    }

    // Trae los mensajes nuevos sin indicador de carga. Solo repinta si hay alguno nuevo, para no mover el scroll.
    private void refrescarSilencioso() {
        if (recargando || enviando || !isVisible()) {
            return;
        }
        recargando = true;
        TareaAsync.ejecutarSilencioso(cargador, r -> {
            recargando = false;
            if (!isVisible() || r.esFallo()) {
                return;
            }
            if (r.valor().size() != mostrados) {
                pintar(r.valor());
                marcarLeidos();
            }
        });
    }

    /**
     * Abre el dialogo. cargador trae la conversacion y enviador manda un texto al otro usuario.
     * nombreOtro es como se muestra a la otra persona en la conversacion.
     */
    public static void abrir(Component padre, String titulo, int idOtroUsuario, String nombreOtro,
                             Supplier<Resultado<List<Mensaje>>> cargador,
                             Function<String, Resultado<Mensaje>> enviador,
                             Supplier<Resultado<Integer>> marcador) {
        new DialogoMensajes(SwingUtilities.getWindowAncestor(padre), titulo, idOtroUsuario, nombreOtro, cargador,
            enviador, marcador).setVisible(true);
    }

    private void construir(String titulo) {
        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));

        JPanel cabecera = new JPanel(new BorderLayout(0, 4));
        cabecera.setOpaque(false);
        Etiqueta lblTitulo = new Etiqueta(titulo, Etiqueta.Estilo.NEGRITA);
        // El título lleva el nombre de otro usuario: no se interpreta como HTML.
        lblTitulo.putClientProperty("html.disable", Boolean.TRUE);
        cabecera.add(lblTitulo, BorderLayout.NORTH);
        cabecera.add(Etiqueta.tenue("Enter envía el mensaje. Esc cierra la ventana. Los mensajes nuevos llegan "
            + "solos cada 10 segundos."), BorderLayout.SOUTH);
        raiz.add(cabecera, BorderLayout.NORTH);

        lista.setOpaque(false);
        lista.setLayout(new BoxLayout(lista, BoxLayout.Y_AXIS));
        JPanel envoltorio = new PanelAnchoFijo(new BorderLayout());
        envoltorio.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        envoltorio.add(lista, BorderLayout.NORTH);
        scroll = Scroll.redondoVertical(envoltorio);
        scroll.getViewport().setOpaque(false);
        scroll.setPreferredSize(new Dimension(520, 320));
        scroll.getAccessibleContext().setAccessibleName("Mensajes de la conversación");
        raiz.add(scroll, BorderLayout.CENTER);

        campo.putClientProperty("JTextField.placeholderText", "Escribe tu mensaje...");
        campo.getAccessibleContext().setAccessibleName("Mensaje");
        Botones.primario(btnEnviar);
        Botones.secundario(btnActualizar);
        Botones.secundario(btnCerrar);
        btnEnviar.addActionListener(e -> enviar());
        btnActualizar.addActionListener(e -> recargar());
        btnCerrar.addActionListener(e -> dispose());
        JPanel entrada = new JPanel(new BorderLayout(8, 0));
        entrada.setOpaque(false);
        entrada.add(campo, BorderLayout.CENTER);
        entrada.add(btnEnviar, BorderLayout.EAST);
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setOpaque(false);
        botones.add(btnActualizar);
        botones.add(btnCerrar);
        JPanel pie = new JPanel(new BorderLayout(0, 10));
        pie.setOpaque(false);
        pie.add(entrada, BorderLayout.NORTH);
        pie.add(botones, BorderLayout.SOUTH);
        raiz.add(pie, BorderLayout.SOUTH);

        setContentPane(raiz);
        getRootPane().setDefaultButton(btnEnviar);
        raiz.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "cerrar");
        raiz.getActionMap().put("cerrar", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                dispose();
            }
        });
        setMinimumSize(new Dimension(520, 0));
    }

    private void recargar() {
        if (recargando) {
            // Se repite al terminar la carga en curso, para no pintar datos viejos.
            recargaPendiente = true;
            return;
        }
        recargando = true;
        btnActualizar.setEnabled(false);
        TareaAsync.ejecutar(this, "Cargando mensajes...", cargador, r -> {
            recargando = false;
            btnActualizar.setEnabled(true);
            if (!isVisible()) {
                return;
            }
            if (recargaPendiente) {
                recargaPendiente = false;
                recargar();
                return;
            }
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            pintar(r.valor());
            marcarLeidos();
        });
    }

    // Si falla no se avisa al usuario: solo se anota en el log.
    private void marcarLeidos() {
        TareaAsync.ejecutarSilencioso(marcador, r -> {
            if (r.esFallo()) {
                LOG.log(Level.WARNING, "No se pudieron marcar los mensajes como leídos: {0}", r.mensaje());
            }
        });
    }

    private void pintar(List<Mensaje> mensajes) {
        mostrados = mensajes.size();
        lista.removeAll();
        if (mensajes.isEmpty()) {
            lblVacio.setAlignmentX(Component.LEFT_ALIGNMENT);
            lista.add(lblVacio);
        }
        for (Mensaje m : mensajes) {
            boolean mio = m.getIdEmisor() != idOtroUsuario;
            String autor = mio ? "Tú" : nombreOtro;
            JPanel fila = new JPanel(new BorderLayout());
            fila.setOpaque(false);
            fila.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
            fila.add(new Burbuja(autor + " · " + TextosEnum.fechaHora(m.getFechaEnvio()), m.getContenido(), mio),
                mio ? BorderLayout.EAST : BorderLayout.WEST);
            fila.setAlignmentX(Component.LEFT_ALIGNMENT);
            lista.add(fila);
        }
        lista.revalidate();
        lista.repaint();
        // Se baja hasta el ultimo mensaje cuando el scroll ya tiene su tamano nuevo.
        SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar()
            .setValue(scroll.getVerticalScrollBar().getMaximum()));
    }

    private void enviar() {
        String texto = campo.getText().trim();
        if (enviando || texto.isEmpty()) {
            return;
        }
        enviando = true;
        btnEnviar.setEnabled(false);
        campo.setEnabled(false);
        TareaAsync.ejecutar(this, "Enviando el mensaje...", () -> enviador.apply(texto), r -> {
            enviando = false;
            btnEnviar.setEnabled(true);
            campo.setEnabled(true);
            if (!isVisible()) {
                return;
            }
            if (r.esFallo()) {
                // El texto se conserva para que se pueda corregir o reintentar.
                Dialogos.error(this, r.mensaje());
                campo.requestFocusInWindow();
                return;
            }
            campo.setText("");
            campo.requestFocusInWindow();
            recargar();
        });
    }

    /** Panel que siempre ocupa el ancho visible del scroll, para que los mensajes no creen barra horizontal. */
    private static final class PanelAnchoFijo extends JPanel implements Scrollable {
        PanelAnchoFijo(java.awt.LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int orientacion, int direccion) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int orientacion, int direccion) {
            return 96;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /** Globo de un mensaje: el propio en azul y el del otro con borde. Cabecera con autor y fecha. */
    private static final class Burbuja extends JPanel {
        private final boolean mio;
        private final JTextArea texto = new JTextArea();
        private final Etiqueta cabecera;

        Burbuja(String encabezado, String contenido, boolean mio) {
            super(new BorderLayout(0, 4));
            this.mio = mio;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            cabecera = new Etiqueta(encabezado, Etiqueta.Estilo.PEQUENA);
            // Empieza por el nombre del otro usuario: no se interpreta como HTML.
            cabecera.putClientProperty("html.disable", Boolean.TRUE);
            texto.setText(contenido);
            texto.setLineWrap(true);
            texto.setWrapStyleWord(true);
            texto.setEditable(false);
            texto.setOpaque(false);
            texto.setBorder(null);
            texto.getAccessibleContext().setAccessibleName("Mensaje de " + encabezado);
            add(cabecera, BorderLayout.NORTH);
            add(texto, BorderLayout.CENTER);
            colorear();
        }

        private void colorear() {
            if (texto != null) {
                java.awt.Color c = mio ? Tema.BLANCO : Tema.texto();
                texto.setForeground(c);
                cabecera.setForeground(mio ? Tema.BLANCO : Tema.textoTenue());
            }
        }

        @Override
        public void updateUI() {
            super.updateUI();
            colorear();
        }

        // Ancho maximo fijo: el texto largo salta de linea y la altura sale de ese ancho.
        @Override
        public Dimension getPreferredSize() {
            int hueco = getInsets().left + getInsets().right;
            texto.setSize(new Dimension(ANCHO_BURBUJA - hueco, Short.MAX_VALUE));
            Dimension t = texto.getPreferredSize();
            int ancho = Math.max(Math.min(t.width, ANCHO_BURBUJA - hueco), cabecera.getPreferredSize().width);
            int alto = t.height + cabecera.getPreferredSize().height + 4 + getInsets().top + getInsets().bottom;
            return new Dimension(ancho + hueco, alto);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(mio ? Tema.AZUL : Tema.fondo());
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, Tema.RADIO, Tema.RADIO));
            if (!mio) {
                g.setColor(Tema.borde());
                g.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 2, getHeight() - 2, Tema.RADIO,
                    Tema.RADIO));
            }
            g.dispose();
        }
    }
}
