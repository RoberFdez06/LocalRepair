package com.localrepair.views.cliente;

import com.localrepair.controllers.ClienteController;
import com.localrepair.dto.FichaSolicitudDTO;
import com.localrepair.dto.PasoObraDTO;
import com.localrepair.dto.PasoObraDTO.Situacion;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.util.TextosEnum;
import com.localrepair.views.components.Botones;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.GaleriaFotos;
import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.InsigniaEstado;
import com.localrepair.views.components.InsigniaUrgencia;
import com.localrepair.views.components.PanelTema;
import com.localrepair.views.components.Scroll;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tarjeta;
import com.localrepair.views.components.Tema;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Ficha de solo lectura de una solicitud: estado, pasos de la obra, cita, profesional y fotos. Esc la cierra. */
class DialogoFichaSolicitud extends JDialog {
    private static final int ANCHO = 640;
    private static final int ALTO_MAXIMO = 680;

    // Solo se abre la ficha del último clic: si llega antes una respuesta antigua, se descarta.
    private static int ultimoPedido;

    private final ClienteController ctrl;
    private final FichaSolicitudDTO ficha;

    private DialogoFichaSolicitud(Window padre, ClienteController ctrl, FichaSolicitudDTO ficha) {
        super(padre, "Solicitud #" + ficha.idSolicitud(), ModalityType.APPLICATION_MODAL);
        this.ctrl = ctrl;
        this.ficha = ficha;
        construir();
        setSize(ANCHO, Math.min(ALTO_MAXIMO, getPreferredSize().height + 20));
        setLocationRelativeTo(padre);
    }

    /** Carga la ficha en segundo plano y la abre al terminar. */
    static void abrir(Component padre, ClienteController ctrl, int idSolicitud) {
        int mio = ++ultimoPedido;
        TareaAsync.ejecutar(padre, "Cargando la solicitud...", () -> ctrl.fichaSolicitud(idSolicitud), r -> {
            if (mio != ultimoPedido) {
                return;
            }
            if (r.esFallo()) {
                Dialogos.error(padre, r.mensaje());
                return;
            }
            new DialogoFichaSolicitud(SwingUtilities.getWindowAncestor(padre), ctrl, r.valor()).setVisible(true);
        });
    }

    private void construir() {
        Contenido contenido = new Contenido();
        contenido.setLayout(new BoxLayout(contenido, BoxLayout.Y_AXIS));
        contenido.setBorder(BorderFactory.createEmptyBorder(18, 18, 8, 18));

        agregar(contenido, Etiqueta.titulo(ficha.titulo()));
        agregar(contenido, Etiqueta.tenue("Solicitud #" + ficha.idSolicitud() + " · publicada el "
            + Formato.fecha(ficha.fechaCreacion())));
        contenido.add(Box.createVerticalStrut(8));
        JPanel insignias = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        insignias.setOpaque(false);
        insignias.add(new InsigniaUrgencia(ficha.urgencia()));
        insignias.add(Box.createHorizontalStrut(8));
        insignias.add(new InsigniaEstado(ficha.estado()));
        agregar(contenido, insignias);

        if (ficha.aviso() != null) {
            contenido.add(Box.createVerticalStrut(12));
            agregar(contenido, cajaAviso());
        }
        contenido.add(Box.createVerticalStrut(10));
        agregar(contenido, tarjetaCita());
        if (ficha.importe() != null) {
            agregar(contenido, tarjetaPago());
        }
        agregar(contenido, tarjetaPasos());
        agregar(contenido, tarjetaAveria());
        agregar(contenido, tarjetaFotos());

        JButton cerrar = new JButton("Cerrar");
        Botones.secundario(cerrar);
        cerrar.addActionListener(e -> dispose());
        PanelTema pie = new PanelTema(PanelTema.Tipo.FONDO, new FlowLayout(FlowLayout.RIGHT, 18, 12));
        pie.conBordes(true, false, false, false);
        pie.add(cerrar);

        JScrollPane scroll = Scroll.crear(contenido);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        setLayout(new BorderLayout());
        add(scroll, BorderLayout.CENTER);
        add(pie, BorderLayout.SOUTH);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().setDefaultButton(cerrar);
    }

    private JComponent cajaAviso() {
        Supplier<Color> color = ficha.estado() == EstadoSolicitud.PENDIENTE_REPUESTO ? Tema::naranja
            : Tema::rojoUrgencia;
        Caja caja = new Caja(new BorderLayout(10, 0), () -> Tema.conAlfa(color.get(), 28),
            () -> Tema.conAlfa(color.get(), 120));
        JLabel icono = new JLabel(Iconos.aviso(20, color));
        icono.setVerticalAlignment(JLabel.TOP);
        caja.add(icono, BorderLayout.WEST);
        caja.add(textoLargo(ficha.aviso()), BorderLayout.CENTER);
        return caja;
    }

    private JComponent tarjetaCita() {
        String dia;
        String franja = "-";
        if (!ficha.tieneCita()) {
            dia = "Todavía no hay cita";
        } else {
            dia = TextosEnum.fecha(ficha.fechaCita()) + (ficha.citaCancelada() ? " (cancelada)" : "");
            franja = TextosEnum.hora(ficha.horaInicio()) + " - " + TextosEnum.hora(ficha.horaFin());
        }
        JPanel rejilla = new JPanel(new GridLayout(2, 2, 16, 10));
        rejilla.setOpaque(false);
        rejilla.add(dato("Día de la cita", dia));
        rejilla.add(dato("Franja horaria", franja));
        rejilla.add(dato("Profesional", ficha.nombreProfesional() == null
            ? "Aún no has aceptado un presupuesto" : ficha.nombreProfesional()));
        rejilla.add(dato("Importe del presupuesto", ficha.importe() == null ? "-" : Formato.euros(ficha.importe())));
        return tarjeta("CITA Y PROFESIONAL", rejilla);
    }

    // Los importes llegan calculados desde el servicio. Aquí solo se eligen los textos.
    private JComponent tarjetaPago() {
        JPanel rejilla = new JPanel(new GridLayout(2, 2, 16, 10));
        rejilla.setOpaque(false);
        rejilla.add(dato("Has pagado", ficha.importePagado() == null ? "Aún no has pagado"
            : Formato.euros(ficha.importePagado())));
        rejilla.add(dato("Estado del pago", ficha.estadoPago() == null ? "-" : TextosEnum.pago(ficha.estadoPago())));
        // Pago liberado o reembolsado: ya no habrá adelanto.
        boolean pagoCerrado = ficha.estadoPago() == EstadoPago.LIBERADO
            || ficha.estadoPago() == EstadoPago.REEMBOLSADO;
        String adelanto = ficha.adelantoTecnico() != null ? Formato.euros(ficha.adelantoTecnico())
            : pagoCerrado ? "No hubo adelanto" : "Nada todavía";
        rejilla.add(dato("Adelantado al técnico", adelanto));
        rejilla.add(dato("Devuelto a ti", ficha.importeReembolsado() == null ? "-"
            : Formato.euros(ficha.importeReembolsado())));
        JPanel cuerpo = new JPanel(new BorderLayout(0, 10));
        cuerpo.setOpaque(false);
        cuerpo.add(rejilla, BorderLayout.CENTER);
        if (ficha.estadoPago() == EstadoPago.RETENIDO) {
            cuerpo.add(textoLargo("Cuando el técnico empieza la obra recibe la mitad de su parte para comprar "
                + "materiales. El resto sigue guardado hasta que confirmes el trabajo."), BorderLayout.SOUTH);
        }
        return tarjeta("PAGO", cuerpo);
    }

    private JComponent tarjetaPasos() {
        JPanel lista = new JPanel(new GridLayout(0, 1, 0, 6));
        lista.setOpaque(false);
        boolean enPausa = ficha.estado() == EstadoSolicitud.PENDIENTE_REPUESTO;
        for (PasoObraDTO paso : ficha.pasos()) {
            lista.add(filaPaso(paso, enPausa));
        }
        lista.getAccessibleContext().setAccessibleName("Pasos de la obra");
        return tarjeta("PASOS DE LA OBRA", lista);
    }

    private JComponent filaPaso(PasoObraDTO paso, boolean enPausa) {
        Situacion sit = paso.situacion();
        boolean pausaActual = enPausa && sit == Situacion.ACTUAL;
        Etiqueta nombre = new Etiqueta(paso.nombre(), new IconoPaso(sit, pausaActual),
            sit == Situacion.ACTUAL ? Etiqueta.Estilo.NEGRITA
                : sit == Situacion.HECHO ? Etiqueta.Estilo.NORMAL : Etiqueta.Estilo.TENUE);
        nombre.setIconTextGap(10);
        String texto = switch (sit) {
            case HECHO -> "Hecho";
            case ACTUAL -> pausaActual ? "En pausa" : "Ahora";
            case PENDIENTE -> "Pendiente";
            case DETENIDO -> "Detenido";
        };
        Etiqueta estado = new Etiqueta(texto, Etiqueta.Estilo.PEQUENA);
        if (sit == Situacion.HECHO) {
            estado.setForeground(Tema.verde());
        } else if (sit == Situacion.ACTUAL) {
            estado.setForeground(pausaActual ? Tema.naranja() : Tema.acento());
        }
        JPanel fila = new JPanel(new BorderLayout(8, 0));
        fila.setOpaque(false);
        fila.add(nombre, BorderLayout.CENTER);
        fila.add(estado, BorderLayout.EAST);
        fila.getAccessibleContext().setAccessibleName(paso.nombre() + ": " + texto);
        return fila;
    }

    private JComponent tarjetaAveria() {
        JPanel cuerpo = new JPanel();
        cuerpo.setOpaque(false);
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
        JPanel rejilla = new JPanel(new GridLayout(1, 2, 16, 0));
        rejilla.setOpaque(false);
        rejilla.add(dato("Vivienda", ficha.vivienda()));
        rejilla.add(dato("Categoría", ficha.categoria()));
        agregar(cuerpo, rejilla);
        cuerpo.add(Box.createVerticalStrut(10));
        agregar(cuerpo, new Etiqueta("Descripción", Etiqueta.Estilo.PEQUENA));
        cuerpo.add(Box.createVerticalStrut(2));
        agregar(cuerpo, textoLargo(ficha.descripcion()));
        return tarjeta("AVERÍA", cuerpo);
    }

    private JComponent tarjetaFotos() {
        GaleriaFotos galeria = new GaleriaFotos(ctrl::fotosDe);
        galeria.cargar(ficha.idSolicitud());
        JPanel cuerpo = new JPanel(new BorderLayout(0, 8));
        cuerpo.setOpaque(false);
        cuerpo.add(Etiqueta.tenue("Pulsa una foto para verla grande."), BorderLayout.NORTH);
        cuerpo.add(galeria, BorderLayout.CENTER);
        return tarjeta("FOTOS DE LA AVERÍA", cuerpo);
    }

    // ---- Ayudas ----

    private static Tarjeta tarjeta(String titulo, JComponent cuerpo) {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 10));
        t.add(Etiqueta.seccion(titulo), BorderLayout.NORTH);
        t.add(cuerpo, BorderLayout.CENTER);
        return t;
    }

    private static JComponent dato(String etiqueta, String valor) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setOpaque(false);
        p.add(new Etiqueta(etiqueta, Etiqueta.Estilo.PEQUENA), BorderLayout.NORTH);
        p.add(new Etiqueta(valor == null || valor.isBlank() ? "-" : valor, Etiqueta.Estilo.NEGRITA),
            BorderLayout.CENTER);
        return p;
    }

    /** Texto de varias líneas que se ajusta al ancho, con la misma letra que las etiquetas. */
    private static JTextArea textoLargo(String texto) {
        JTextArea area = new JTextArea(texto == null ? "" : texto) {
            @Override
            public void updateUI() {
                super.updateUI();
                setFont(UIManager.getFont("Label.font"));
                setForeground(Tema.texto());
            }
        };
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setBorder(BorderFactory.createEmptyBorder());
        return area;
    }

    private static void agregar(JPanel destino, JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        destino.add(c);
    }

    /** Fondo del tema y ancho fijo al de la ventana, para que los textos largos bajen de línea. */
    private static final class Contenido extends PanelTema implements Scrollable {
        Contenido() {
            super(PanelTema.Tipo.FONDO);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientacion, int direccion) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientacion, int direccion) {
            return visible.height;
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

    /** Círculo del paso: relleno con check si está hecho, anillo con punto si es el actual, anillo vacío si no. */
    private static final class IconoPaso implements Icon {
        private static final int LADO = 20;
        private final Situacion situacion;
        private final boolean enPausa;

        IconoPaso(Situacion situacion, boolean enPausa) {
            this.situacion = situacion;
            this.enPausa = enPausa;
        }

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.translate(x, y);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (situacion) {
                case HECHO -> {
                    g.setColor(Tema.acento());
                    g.fillOval(0, 0, LADO, LADO);
                    g.setColor(Tema.BLANCO);
                    g.drawLine(6, 10, 9, 13);
                    g.drawLine(9, 13, 14, 7);
                }
                case ACTUAL -> {
                    g.setColor(enPausa ? Tema.naranja() : Tema.acento());
                    g.drawOval(1, 1, LADO - 2, LADO - 2);
                    g.fillOval(6, 6, LADO - 12, LADO - 12);
                }
                case PENDIENTE -> {
                    g.setColor(Tema.borde());
                    g.drawOval(1, 1, LADO - 2, LADO - 2);
                }
                case DETENIDO -> {
                    g.setColor(Tema.textoTenue());
                    g.drawOval(1, 1, LADO - 2, LADO - 2);
                    g.drawLine(6, 10, 14, 10);
                }
            }
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return LADO;
        }

        @Override
        public int getIconHeight() {
            return LADO;
        }
    }
}
