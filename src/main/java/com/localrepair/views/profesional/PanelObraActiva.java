package com.localrepair.views.profesional;

import com.localrepair.dto.ContactoObraDTO;
import com.localrepair.views.components.GaleriaFotos;
import com.localrepair.views.components.Scroll;
import com.localrepair.views.components.TextosEnum;
import com.localrepair.controllers.GeneralController;
import com.localrepair.controllers.ProfesionalController;
import com.localrepair.controllers.Resultado;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Cita;
import com.localrepair.models.Pago;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.Navegador;
import com.localrepair.views.PanelNavegable;
import com.localrepair.views.components.DialogoCambiarFecha;
import com.localrepair.views.components.DialogoMensajes;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.InsigniaEstado;
import com.localrepair.views.components.InsigniaUrgencia;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tarjeta;
import com.localrepair.views.components.Tema;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

/** V-11. Seguimiento de obra: lista de obras, pasos del estado, ficha de la averia y chat de ServiBot. */
public class PanelObraActiva extends PanelNavegable {
    private static final List<EstadoSolicitud> ORDEN_PASOS = List.of(EstadoSolicitud.CITA_CONFIRMADA,
        EstadoSolicitud.EN_CAMINO, EstadoSolicitud.EN_PROCESO, EstadoSolicitud.FINALIZADO, EstadoSolicitud.PAGADO);
    private static final List<EstadoSolicitud> AVANCE = List.of(EstadoSolicitud.EN_CAMINO,
        EstadoSolicitud.EN_PROCESO, EstadoSolicitud.FINALIZADO);
    private static final List<EstadoSolicitud> CANCELABLES = List.of(EstadoSolicitud.CITA_CONFIRMADA,
        EstadoSolicitud.EN_CAMINO, EstadoSolicitud.EN_PROCESO, EstadoSolicitud.PENDIENTE_REPUESTO);
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private record Carga(List<SolicitudAveria> obras, Map<Integer, String> categorias,
                         Map<Integer, Presupuesto> presupuestos, Map<Integer, Cita> citas) {
    }

    private final ProfesionalController controlador;
    private final GeneralController general;
    private final Navegador navegador;

    private final DefaultListModel<SolicitudAveria> modeloObras = new DefaultListModel<>();
    private final JList<SolicitudAveria> listaObras = new JList<>(modeloObras);
    private final Etiqueta lblVacio = Etiqueta.tenue("No tienes obras en curso.");

    private final JPanel detalle = new JPanel(new BorderLayout(0, 14));
    private final Etiqueta lblTitulo = Etiqueta.titulo("Seguimiento de obra");
    private final JPanel filaMeta = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final PasosObra pasos = new PasosObra();
    private final Etiqueta lblActual = new Etiqueta("", Etiqueta.Estilo.NORMAL);
    private final JButton btnPausar = AyudaVista.boton("Pausar por repuesto", false);
    private final JButton btnAvanzar = AyudaVista.boton("Avanzar", true);
    private final JButton btnCancelar = AyudaVista.boton("Cancelar obra", false);
    private final JButton btnCambiarFecha = AyudaVista.boton("Cambiar fecha", false);
    private final JButton btnMensajes = AyudaVista.boton("Mensajes", false);
    private final JButton btnAgenda = AyudaVista.boton("Agenda", false);
    private final Etiqueta lblSinAccion = Etiqueta.tenue("");
    private final Etiqueta valCategoria = new Etiqueta("-", Etiqueta.Estilo.NEGRITA);
    private final Etiqueta lblMeta = Etiqueta.tenue("");
    private final Etiqueta valCliente = new Etiqueta("-", Etiqueta.Estilo.NEGRITA);
    private final javax.swing.JTextField valTelefono = new javax.swing.JTextField("-");
    private final Etiqueta valDireccion = new Etiqueta("-", Etiqueta.Estilo.NEGRITA);
    private final Etiqueta valNotas = new Etiqueta("-", Etiqueta.Estilo.NEGRITA);
    private final JButton btnLlamar = AyudaVista.boton("Llamar cliente", false);
    private final GaleriaFotos fotos;
    private final Etiqueta valVivienda = new Etiqueta("-", Etiqueta.Estilo.NEGRITA);
    private final Etiqueta valFranja = new Etiqueta("-", Etiqueta.Estilo.NEGRITA);
    private final Etiqueta valPresupuesto = new Etiqueta("-", Etiqueta.Estilo.NEGRITA);
    private final Etiqueta valNeto = new Etiqueta("-", Etiqueta.Estilo.NEGRITA);
    private final Etiqueta valCobro = new Etiqueta("-", Etiqueta.Estilo.NEGRITA);
    private final JTextArea lblDescripcion = new JTextArea();
    private final ChatServiBot chat = new ChatServiBot();

    private Map<Integer, String> categorias = new HashMap<>();
    private Map<Integer, Presupuesto> presupuestos = new HashMap<>();
    private Map<Integer, Cita> citas = new HashMap<>();
    private SolicitudAveria actual;
    private EstadoSolicitud destinoAvance;
    private EstadoSolicitud destinoPausa;
    private int idPendiente = -1;

    public PanelObraActiva(ContextoApp contexto, Navegador navegador) {
        this.controlador = contexto.profesional();
        this.general = contexto.general();
        this.navegador = navegador;
        this.fotos = new GaleriaFotos(controlador::fotosDe);
        setLayout(new BorderLayout(16, 0));
        setBorder(BorderFactory.createEmptyBorder(24, 28, 20, 28));
        add(crearLista(), BorderLayout.WEST);
        add(crearDetalle(), BorderLayout.CENTER);
        add(chat, BorderLayout.EAST);
        mostrarObra(null);
    }

    // ---- Construccion ----

    private Tarjeta crearLista() {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 10));
        t.setPreferredSize(new Dimension(200, 10));
        t.add(AyudaVista.seccion("Mis obras"), BorderLayout.NORTH);
        listaObras.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaObras.setFixedCellHeight(52);
        listaObras.getAccessibleContext().setAccessibleName("Mis obras");
        listaObras.setCellRenderer((lista, obra, i, sel, foco) -> {
            JPanel fila = new JPanel(new BorderLayout());
            fila.setPreferredSize(new Dimension(10, 52));
            fila.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
            fila.setBackground(sel ? lista.getSelectionBackground() : lista.getBackground());
            Etiqueta tit = new Etiqueta("#" + obra.getIdSolicitud() + " " + obra.getTitulo(), Etiqueta.Estilo.NEGRITA);
            Etiqueta est = new Etiqueta(InsigniaEstado.texto(obra.getEstado()), Etiqueta.Estilo.PEQUENA);
            fila.add(tit, BorderLayout.CENTER);
            fila.add(est, BorderLayout.SOUTH);
            return fila;
        });
        listaObras.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarObra(listaObras.getSelectedValue());
            }
        });
        JScrollPane sp = Scroll.redondoVertical(listaObras);
        JPanel centro = new JPanel(new BorderLayout());
        centro.setOpaque(false);
        centro.add(sp, BorderLayout.CENTER);
        centro.add(lblVacio, BorderLayout.NORTH);
        t.add(centro, BorderLayout.CENTER);
        return t;
    }

    private JPanel crearDetalle() {
        detalle.setOpaque(false);
        JButton agenda = btnAgenda;
        agenda.setIcon(Iconos.calendario(16, Tema::texto));
        agenda.addActionListener(e -> navegador.irA("agenda"));
        filaMeta.setOpaque(false);
        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        Etiqueta codigo = Etiqueta.codigo("Seguimiento y avance de obra");
        for (JComponent c : new JComponent[] {codigo, lblTitulo, filaMeta}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            textos.add(c);
        }
        JPanel cab = new JPanel(new BorderLayout());
        cab.setOpaque(false);
        cab.add(textos, BorderLayout.CENTER);

        JPanel cuerpo = new JPanel();
        cuerpo.setOpaque(false);
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
        for (JComponent c : new JComponent[] {crearEstado(), crearFicha()}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            cuerpo.add(c);
            cuerpo.add(AyudaVista.espacio(14));
        }
        JPanel envoltorio = new AyudaVista.PanelDesplazable(new BorderLayout());
        envoltorio.add(cuerpo, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(envoltorio, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
            JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        Scroll.configurar(sp);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        detalle.add(cab, BorderLayout.NORTH);
        detalle.add(sp, BorderLayout.CENTER);

        JPanel contenedor = new JPanel(new BorderLayout());
        contenedor.setOpaque(false);
        contenedor.add(detalle, BorderLayout.CENTER);
        return contenedor;
    }

    private Tarjeta crearEstado() {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 12));
        t.add(AyudaVista.seccion("Estado de la obra"), BorderLayout.NORTH);
        t.add(pasos, BorderLayout.CENTER);
        JPanel pie = new JPanel(new BorderLayout(0, 10));
        pie.setOpaque(false);
        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.add(lblActual);
        textos.add(lblSinAccion);
        pie.add(textos, BorderLayout.CENTER);
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setOpaque(false);
        botones.add(btnMensajes);
        botones.add(btnCambiarFecha);
        botones.add(btnCancelar);
        botones.add(btnPausar);
        botones.add(btnAvanzar);
        pie.add(botones, BorderLayout.SOUTH);
        t.add(pie, BorderLayout.SOUTH);
        btnPausar.addActionListener(e -> cambiarEstado(destinoPausa));
        btnAvanzar.addActionListener(e -> cambiarEstado(destinoAvance));
        btnCancelar.addActionListener(e -> cancelarObra());
        btnCambiarFecha.addActionListener(e -> cambiarFecha());
        btnMensajes.addActionListener(e -> abrirMensajes());
        btnMensajes.setToolTipText("Escribe al cliente de esta obra");
        return t;
    }

    private Tarjeta crearFicha() {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 12));
        t.add(AyudaVista.seccion("Ficha de la avería"), BorderLayout.NORTH);
        lblDescripcion.setRows(3);
        lblDescripcion.setLineWrap(true);
        lblDescripcion.setWrapStyleWord(true);
        lblDescripcion.setEditable(false);
        lblDescripcion.setOpaque(false);
        lblDescripcion.setBorder(null);
        lblDescripcion.setFont(lblDescripcion.getFont().deriveFont(java.awt.Font.ITALIC));
        lblDescripcion.getAccessibleContext().setAccessibleName("Descripción de la avería");
        JPanel rejilla = new JPanel(new GridLayout(2, 3, 16, 12));
        rejilla.setOpaque(false);
        rejilla.add(campoFicha("Categoría", valCategoria));
        rejilla.add(campoFicha("Vivienda", valVivienda));
        rejilla.add(campoFicha("Franja", valFranja));
        rejilla.add(campoFicha("Presupuesto", valPresupuesto));
        rejilla.add(campoFicha("Neto técnico", valNeto));
        rejilla.add(campoFicha("Cobro", valCobro));
        JPanel centro = new JPanel(new BorderLayout(0, 12));
        centro.setOpaque(false);
        centro.add(rejilla, BorderLayout.NORTH);
        JPanel medio = new JPanel();
        medio.setOpaque(false);
        medio.setLayout(new BoxLayout(medio, BoxLayout.Y_AXIS));
        lblDescripcion.setAlignmentX(Component.LEFT_ALIGNMENT);
        medio.add(lblDescripcion);
        medio.add(AyudaVista.espacio(10));
        Etiqueta tFotos = Etiqueta.tenue("Fotos de la avería");
        tFotos.setAlignmentX(Component.LEFT_ALIGNMENT);
        medio.add(tFotos);
        medio.add(AyudaVista.espacio(6));
        fotos.setAlignmentX(Component.LEFT_ALIGNMENT);
        medio.add(fotos);
        medio.add(AyudaVista.espacio(12));
        medio.add(crearContacto());
        centro.add(medio, BorderLayout.CENTER);
        t.add(centro, BorderLayout.CENTER);
        return t;
    }

    private JPanel crearContacto() {
        JPanel caja = new JPanel(new BorderLayout(0, 10));
        caja.setOpaque(false);
        caja.setAlignmentX(Component.LEFT_ALIGNMENT);
        caja.add(AyudaVista.seccion("Datos del cliente"), BorderLayout.NORTH);
        valTelefono.setEditable(false);
        valTelefono.setBorder(null);
        valTelefono.setOpaque(false);
        valTelefono.setFont(valCliente.getFont());
        valTelefono.getAccessibleContext().setAccessibleName("Teléfono del cliente, se puede copiar");
        JPanel rejilla = new JPanel(new GridLayout(2, 2, 16, 12));
        rejilla.setOpaque(false);
        rejilla.add(campoFicha("Cliente", valCliente));
        JPanel tel = new JPanel();
        tel.setOpaque(false);
        tel.setLayout(new BoxLayout(tel, BoxLayout.Y_AXIS));
        Etiqueta tTel = Etiqueta.tenue("Teléfono");
        tTel.setAlignmentX(Component.LEFT_ALIGNMENT);
        valTelefono.setAlignmentX(Component.LEFT_ALIGNMENT);
        tel.add(tTel);
        tel.add(valTelefono);
        rejilla.add(tel);
        rejilla.add(campoFicha("Dirección", valDireccion));
        rejilla.add(campoFicha("Notas de acceso", valNotas));
        caja.add(rejilla, BorderLayout.CENTER);
        btnLlamar.setVisible(false);
        btnLlamar.addActionListener(e -> copiarTelefono());
        JPanel pie = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pie.setOpaque(false);
        pie.add(btnLlamar);
        caja.add(pie, BorderLayout.SOUTH);
        return caja;
    }

    /** No se lanza ninguna llamada: se copia el número al portapapeles para marcarlo. */
    private void copiarTelefono() {
        String telefono = valTelefono.getText();
        if (telefono == null || telefono.isBlank() || telefono.equals("-")) {
            return;
        }
        try {
            java.awt.Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new java.awt.datatransfer.StringSelection(telefono), null);
            Dialogos.info(this, "Llamar al cliente", "Teléfono " + telefono + " copiado. Márcalo desde tu móvil.");
        } catch (IllegalStateException e) {
            Dialogos.info(this, "Llamar al cliente", "Teléfono del cliente: " + telefono);
        }
    }

    private void cargarContacto(int idSolicitud) {
        valCliente.setText("-");
        valTelefono.setText("-");
        valDireccion.setText("-");
        valNotas.setText("-");
        btnLlamar.setVisible(false);
        TareaAsync.ejecutarSilencioso(() -> controlador.contactoDeSolicitud(idSolicitud), r -> {
            if (actual == null || actual.getIdSolicitud() != idSolicitud) {
                return;
            }
            if (r.esFallo()) {
                lblMeta.setText("Datos del cliente no disponibles");
                return;
            }
            ContactoObraDTO c = r.valor();
            valCliente.setText(c.nombreCompleto());
            valVivienda.setText(c.aliasVivienda() == null || c.aliasVivienda().isBlank() ? "-" : c.aliasVivienda());
            lblMeta.setText(valVivienda.getText() + " · " + c.nombreCompleto());
            boolean hayTelefono = c.telefono() != null && !c.telefono().isBlank();
            valTelefono.setText(hayTelefono ? c.telefono() : "-");
            valTelefono.setCaretPosition(0);
            valDireccion.setText(AyudaVista.html(c.direccionCompleta(), 200));
            valNotas.setText(c.notasAcceso() == null || c.notasAcceso().isBlank() ? "-"
                : AyudaVista.html(c.notasAcceso(), 200));
            btnLlamar.setVisible(hayTelefono);
        });
    }

    // Si ya cobró el adelanto y cuánto queda, o que falta el pago del cliente. Los importes salen del modelo Pago.
    private void cargarCobro(int idSolicitud, EstadoSolicitud estado) {
        // El adelanto solo llega al empezar la obra. Si ya empezó sin él, se cobra todo al final.
        boolean sinEmpezar = estado == EstadoSolicitud.CITA_CONFIRMADA || estado == EstadoSolicitud.EN_CAMINO;
        valCobro.setText("Cargando...");
        TareaAsync.ejecutarSilencioso(() -> controlador.pagoDeObra(idSolicitud), r -> {
            if (actual == null || actual.getIdSolicitud() != idSolicitud) {
                return;
            }
            if (r.esFallo()) {
                valCobro.setText("-");
                return;
            }
            String texto;
            if (r.valor().isEmpty()) {
                texto = sinEmpezar ? "Falta el pago del cliente. Sin él no puedes empezar la obra."
                    : "Falta el pago del cliente.";
            } else {
                Pago pago = r.valor().get();
                texto = switch (pago.getEstado()) {
                    case LIBERADO -> "Cobrado todo: " + AyudaVista.euros(pago.getImporteNetoProfesional());
                    case REEMBOLSADO -> pago.tieneAdelanto()
                        ? "Reembolsado al cliente. Devuelve el adelanto de "
                            + AyudaVista.euros(pago.getImporteAdelanto())
                        : "Reembolsado al cliente";
                    case EN_DISPUTA -> pago.tieneAdelanto()
                        ? "Adelanto cobrado: " + AyudaVista.euros(pago.getImporteAdelanto())
                            + ". El resto depende de lo que decida el administrador"
                        : "El cobro depende de lo que decida el administrador";
                    default -> pago.tieneAdelanto()
                        ? "Adelanto cobrado: " + AyudaVista.euros(pago.getImporteAdelanto()) + ". Quedan "
                            + AyudaVista.euros(pago.getSegundaParte())
                        : sinEmpezar
                            ? "Pagado por el cliente. Al empezar cobras " + AyudaVista.euros(pago.calcularAdelanto())
                            : "Pagado por el cliente. Cobras " + AyudaVista.euros(pago.getSegundaParte())
                                + " cuando dé su conformidad";
                };
            }
            valCobro.setText(AyudaVista.html(texto, 200));
        });
    }

    private static JPanel campoFicha(String titulo, Etiqueta valor) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        Etiqueta t = Etiqueta.tenue(titulo);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        valor.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(t);
        p.add(valor);
        return p;
    }

    // ---- Datos ----

    @Override
    public void alMostrarse(Object parametro) {
        idPendiente = parametro instanceof Integer id ? id : (actual == null ? -1 : actual.getIdSolicitud());
        recargar();
    }

    private void recargar() {
        TareaAsync.ejecutar(this, "Cargando obras...", () -> {
            Resultado<List<SolicitudAveria>> obras = controlador.misObrasActivas();
            if (obras.esFallo()) {
                return Resultado.<Carga>error(obras.mensaje());
            }
            Map<Integer, String> cats = new HashMap<>();
            Resultado<List<CategoriaServicio>> rc = controlador.listarCategorias();
            if (rc.ok()) {
                rc.valor().forEach(c -> cats.put(c.getIdCategoria(), c.getNombreCategoria()));
            }
            Map<Integer, Presupuesto> pres = new HashMap<>();
            Map<Integer, Cita> cit = new HashMap<>();
            Resultado<List<Presupuesto>> rp = controlador.misPresupuestos();
            if (rp.ok()) {
                for (Presupuesto p : rp.valor()) {
                    if (p.getEstado() == EstadoPresupuesto.ACEPTADO) {
                        pres.put(p.getIdSolicitud(), p);
                    }
                }
            }
            // Cita de cada obra, para saber su franja.
            Resultado<Map<Integer, Cita>> rCitas = controlador.citasDeMisObras();
            if (rCitas.ok()) {
                cit.putAll(rCitas.valor());
            }
            return Resultado.ok(new Carga(obras.valor(), cats, pres, cit));
        }, r -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            categorias = r.valor().categorias();
            presupuestos = r.valor().presupuestos();
            citas = r.valor().citas();
            int seleccionar = 0;
            modeloObras.clear();
            for (int i = 0; i < r.valor().obras().size(); i++) {
                SolicitudAveria o = r.valor().obras().get(i);
                modeloObras.addElement(o);
                if (o.getIdSolicitud() == idPendiente) {
                    seleccionar = i;
                }
            }
            lblVacio.setVisible(modeloObras.isEmpty());
            if (modeloObras.isEmpty()) {
                mostrarObra(null);
            } else {
                listaObras.setSelectedIndex(seleccionar);
                mostrarObra(listaObras.getSelectedValue());
            }
        });
    }

    private void mostrarObra(SolicitudAveria obra) {
        boolean cambia = actual == null || obra == null || actual.getIdSolicitud() != obra.getIdSolicitud();
        actual = obra;
        detalle.setVisible(obra != null);
        chat.setVisible(true);
        if (obra == null) {
            chat.reiniciar(null);
            return;
        }
        lblTitulo.setText(AyudaVista.html("Intervención #" + obra.getIdSolicitud() + " — " + obra.getTitulo(), 460));
        filaMeta.removeAll();
        filaMeta.add(new InsigniaUrgencia(obra.getUrgencia()));
        lblMeta.setText("Cargando datos del cliente...");
        filaMeta.add(lblMeta);
        filaMeta.add(btnAgenda);
        filaMeta.revalidate();
        filaMeta.repaint();
        pasos.setEstado(obra.getEstado());
        lblActual.setText("<html>Actual: <b>" + InsigniaEstado.texto(obra.getEstado())
            + "</b> · Los pasos van en orden.</html>");

        valCategoria.setText(categorias.getOrDefault(obra.getIdCategoria(), "-"));
        valVivienda.setText("-");
        Cita cita = citas.get(obra.getIdSolicitud());
        valFranja.setText(cita == null ? "-" : cita.getFechaIntervencion().format(FORMATO_FECHA) + ", "
            + cita.getHoraInicio().format(FORMATO_HORA) + " - " + cita.getHoraFin().format(FORMATO_HORA));
        Presupuesto p = presupuestos.get(obra.getIdSolicitud());
        valPresupuesto.setText(p == null ? "-" : AyudaVista.euros(p.getImporteTotal()));
        BigDecimal neto = p == null ? null : p.getImporteTotal().subtract(p.getComisionPlataforma());
        valNeto.setText(neto == null ? "-" : AyudaVista.euros(neto));
        lblDescripcion.setText("«" + obra.getDescripcion() + "»");
        lblDescripcion.setCaretPosition(0);

        configurarAcciones(obra.getEstado());
        cargarCobro(obra.getIdSolicitud(), obra.getEstado());
        contarMensajes(obra.getIdSolicitud());
        if (cambia) {
            fotos.cargar(obra.getIdSolicitud());
            cargarContacto(obra.getIdSolicitud());
            chat.reiniciar(obra);
        }
    }

    private void configurarAcciones(EstadoSolicitud estado) {
        destinoAvance = null;
        destinoPausa = null;
        btnAvanzar.setVisible(false);
        btnPausar.setVisible(false);
        btnCancelar.setVisible(CANCELABLES.contains(estado));
        // Toda obra de esta lista tiene un presupuesto aceptado del técnico, que es lo que pide el servicio.
        btnMensajes.setVisible(actual != null);
        btnCambiarFecha.setVisible(estado == EstadoSolicitud.CITA_CONFIRMADA && actual != null
            && citas.containsKey(actual.getIdSolicitud()));
        btnCambiarFecha.setToolTipText("Propón otro día u hora. Con menos de 24 horas solo con causa justificada");
        lblSinAccion.setText(" ");
        TareaAsync.ejecutarSilencioso(() -> controlador.siguientesEstadosValidos(estado), r -> {
            if (actual == null || actual.getEstado() != estado) {
                return;
            }
            List<EstadoSolicitud> validos = r.ok() ? r.valor() : List.of();
            for (EstadoSolicitud e : AVANCE) {
                if (validos.contains(e) && estado != EstadoSolicitud.PENDIENTE_REPUESTO) {
                    destinoAvance = e;
                    break;
                }
            }
            if (validos.contains(EstadoSolicitud.PENDIENTE_REPUESTO)) {
                destinoPausa = EstadoSolicitud.PENDIENTE_REPUESTO;
                btnPausar.setText("Pausar por repuesto");
            } else if (estado == EstadoSolicitud.PENDIENTE_REPUESTO && validos.contains(EstadoSolicitud.EN_PROCESO)) {
                destinoPausa = EstadoSolicitud.EN_PROCESO;
                btnPausar.setText("Reanudar obra");
            }
            btnPausar.setVisible(destinoPausa != null);
            btnAvanzar.setVisible(destinoAvance != null);
            if (destinoAvance != null) {
                btnAvanzar.setText("Avanzar a " + TextosEnum.solicitud(destinoAvance));
            }
            if (destinoAvance == null && destinoPausa == null) {
                lblSinAccion.setText(estado == EstadoSolicitud.FINALIZADO
                    ? "Esperando a que el cliente confirme el trabajo para cobrar lo que queda de tu parte."
                    : "No hay más pasos para ti en este estado.");
            }
            btnAvanzar.getParent().revalidate();
        });
    }

    // ---- Acciones ----

    private void abrirMensajes() {
        if (actual == null) {
            return;
        }
        int idSolicitud = actual.getIdSolicitud();
        int idCliente = actual.getIdCliente();
        String nombre = valCliente.getText() == null || valCliente.getText().isBlank()
            || "-".equals(valCliente.getText()) ? "Cliente" : valCliente.getText();
        DialogoMensajes.abrir(this, "Mensajes con " + nombre + " · " + actual.getTitulo(), idCliente, nombre,
            () -> general.listarConversacion(idSolicitud, idCliente),
            texto -> general.enviar(idSolicitud, idCliente, texto),
            () -> general.marcarLeidos(idSolicitud, idCliente));
        // El diálogo es modal: al cerrarlo se pone al día el número del botón.
        contarMensajes(idSolicitud);
    }

    // Pone en el botón cuántos mensajes del cliente de esta obra quedan sin leer.
    private void contarMensajes(int idSolicitud) {
        btnMensajes.setText("Mensajes");
        TareaAsync.ejecutarSilencioso(general::misConversaciones, r -> {
            if (actual == null || actual.getIdSolicitud() != idSolicitud || r.esFallo()) {
                return;
            }
            int n = r.valor().stream().filter(c -> c.idSolicitud() == idSolicitud)
                .mapToInt(c -> c.noLeidos()).sum();
            btnMensajes.setText(n == 0 ? "Mensajes" : "Mensajes (" + n + ")");
        });
    }

    private void cambiarEstado(EstadoSolicitud nuevo) {
        if (actual == null || nuevo == null) {
            return;
        }
        int id = actual.getIdSolicitud();
        if (!Dialogos.confirmar(this, "Cambiar estado",
            "¿Cambiar el estado de la obra #" + id + " a " + InsigniaEstado.texto(nuevo) + "?")) {
            return;
        }
        TareaAsync.ejecutar(this, "Actualizando estado...", () -> controlador.avanzarEstado(id, nuevo), r -> {
            if (r.ok()) {
                idPendiente = id;
                recargar();
            } else {
                Dialogos.error(this, r.mensaje());
            }
        });
    }

    private void cambiarFecha() {
        if (actual == null) {
            return;
        }
        int id = actual.getIdSolicitud();
        Cita cita = citas.get(id);
        Presupuesto p = presupuestos.get(id);
        if (cita == null || p == null) {
            Dialogos.aviso(this, "No se encuentra la cita de esta obra.");
            return;
        }
        DialogoCambiarFecha.abrir(this, cita,
            dia -> controlador.franjasParaReprogramar(id, dia),
            (dia, ini, fin, motivo, justificada) -> controlador.reprogramar(id, dia, ini, fin, motivo, justificada),
            true, this::recargar);
    }

    private void cancelarObra() {
        if (actual == null) {
            return;
        }
        int id = actual.getIdSolicitud();
        JTextArea motivo = new JTextArea(4, 32);
        motivo.setLineWrap(true);
        motivo.setWrapStyleWord(true);
        motivo.getAccessibleContext().setAccessibleName("Motivo de la cancelación");
        JCheckBox justificada = new JCheckBox("Cancelación justificada (fuerza mayor)");
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.add(new JLabel("<html><body style='width:320px'>Indica el motivo. Si marcas la cancelación como "
            + "justificada, no cuenta para la congelación preventiva, pero un administrador puede revisarla."
            + "</body></html>"), BorderLayout.NORTH);
        panel.add(Scroll.redondo(motivo), BorderLayout.CENTER);
        panel.add(justificada, BorderLayout.SOUTH);
        String[] opciones = {"Cancelar obra", "Volver"};
        int r = JOptionPane.showOptionDialog(this, panel, "Cancelar obra #" + id, JOptionPane.DEFAULT_OPTION,
            JOptionPane.PLAIN_MESSAGE, Iconos.aviso(32, Tema::naranja), opciones, opciones[1]);
        if (r != 0) {
            return;
        }
        String texto = motivo.getText().trim();
        if (texto.isEmpty()) {
            Dialogos.aviso(this, "El motivo de la cancelación es obligatorio.");
            return;
        }
        boolean esJustificada = justificada.isSelected();
        TareaAsync.ejecutar(this, "Cancelando obra...", () -> controlador.cancelarComoProfesional(id, texto,
            esJustificada), res -> {
                if (res.ok()) {
                    Dialogos.exito(this, "La obra se ha cancelado. El cliente recibirá un aviso.");
                    idPendiente = -1;
                    recargar();
                } else {
                    Dialogos.error(this, res.mensaje());
                }
            });
    }

    // ---- Componentes ----

    /** Los cinco pasos de la obra: circulos unidos por una linea. Hecho = check, actual = numero resaltado. */
    private static final class PasosObra extends JPanel {
        private EstadoSolicitud estado = EstadoSolicitud.CITA_CONFIRMADA;

        PasosObra() {
            setOpaque(false);
            setPreferredSize(new Dimension(400, 84));
            getAccessibleContext().setAccessibleName("Pasos de la obra");
        }

        void setEstado(EstadoSolicitud estado) {
            this.estado = estado;
            repaint();
        }

        private int indice() {
            if (estado == EstadoSolicitud.PENDIENTE_REPUESTO) {
                return ORDEN_PASOS.indexOf(EstadoSolicitud.EN_PROCESO);
            }
            return ORDEN_PASOS.indexOf(estado);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int actualIdx = indice();
            int n = ORDEN_PASOS.size();
            int diametro = 28;
            int margen = 44;
            int paso = (getWidth() - 2 * margen) / (n - 1);
            int y = 4;
            Color azul = Tema.acento();
            Color gris = Tema.borde();
            for (int i = 0; i < n - 1; i++) {
                g.setColor(i < actualIdx ? azul : gris);
                g.fillRect(margen + i * paso + diametro / 2, y + diametro / 2 - 1, paso - diametro, 2);
            }
            java.awt.Font base = getFont();
            for (int i = 0; i < n; i++) {
                int cx = margen + i * paso;
                int x = cx - diametro / 2;
                boolean hecho = i < actualIdx || estado == EstadoSolicitud.PAGADO;
                boolean esActual = i == actualIdx && !hecho;
                Color relleno = hecho ? azul : null;
                if (esActual && estado == EstadoSolicitud.PENDIENTE_REPUESTO) {
                    relleno = null;
                }
                g.setColor(relleno != null ? relleno : Tema.superficie());
                g.fillOval(x, y, diametro, diametro);
                g.setStroke(new java.awt.BasicStroke(esActual ? 2f : 1.5f));
                g.setColor(hecho || esActual ? (estado == EstadoSolicitud.PENDIENTE_REPUESTO && esActual
                    ? Tema.naranja() : azul) : gris);
                g.drawOval(x, y, diametro, diametro);
                g.setFont(base.deriveFont(java.awt.Font.BOLD, 12f));
                FontMetrics fm = g.getFontMetrics();
                if (hecho) {
                    g.setColor(Color.WHITE);
                    g.setStroke(new java.awt.BasicStroke(2.2f, java.awt.BasicStroke.CAP_ROUND,
                        java.awt.BasicStroke.JOIN_ROUND));
                    g.drawLine(cx - 6, y + 15, cx - 2, y + 19);
                    g.drawLine(cx - 2, y + 19, cx + 6, y + 9);
                } else {
                    g.setColor(esActual ? (estado == EstadoSolicitud.PENDIENTE_REPUESTO ? Tema.naranja() : azul)
                        : Tema.textoTenue());
                    String t = String.valueOf(i + 1);
                    g.drawString(t, cx - fm.stringWidth(t) / 2, y + (diametro + fm.getAscent() - fm.getDescent()) / 2);
                }
                g.setFont(base.deriveFont(esActual ? java.awt.Font.BOLD : java.awt.Font.PLAIN, 10f));
                fm = g.getFontMetrics();
                g.setColor(esActual ? Tema.texto() : Tema.textoTenue());
                String[] lineas = TextosEnum.solicitud(ORDEN_PASOS.get(i)).split(" ");
                for (int l = 0; l < lineas.length; l++) {
                    g.drawString(lineas[l], cx - fm.stringWidth(lineas[l]) / 2, y + diametro + 16 + l * 13);
                }
            }
            g.dispose();
        }
    }

    /** Burbuja de chat con fondo redondeado. */
    private static final class Burbuja extends JPanel {
        private final boolean delUsuario;
        private final JLabel texto = new JLabel();

        Burbuja(String mensaje, boolean delUsuario) {
            super(new BorderLayout());
            this.delUsuario = delUsuario;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            setTexto(mensaje);
            add(texto, BorderLayout.CENTER);
        }

        void setTexto(String mensaje) {
            texto.setText(AyudaVista.html(mensaje, 200));
            revalidate();
            repaint();
        }

        @Override
        public void updateUI() {
            super.updateUI();
            if (texto != null) {
                texto.setForeground(delUsuario ? Color.WHITE : Tema.texto());
            }
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            texto.setForeground(delUsuario ? Color.WHITE : Tema.texto());
            g.setColor(delUsuario ? Tema.AZUL : Tema.fondo());
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, Tema.RADIO, Tema.RADIO));
            if (!delUsuario) {
                g.setColor(Tema.borde());
                g.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 2, getHeight() - 2, Tema.RADIO, Tema.RADIO));
            }
            g.dispose();
        }
    }

    /** Chat de soporte tecnico (RF-22). Solo envia lo escrito al controlador. */
    private final class ChatServiBot extends Tarjeta {
        private final JPanel mensajes = new JPanel();
        private final JScrollPane scroll;
        private final JTextField campo = new JTextField();
        private final JButton enviar = new JButton(Iconos.flecha(16, Iconos.fijo(Color.WHITE)));
        private final JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));

        ChatServiBot() {
            super(new BorderLayout(0, 10));
            setPreferredSize(new Dimension(300, 10));
            JPanel cab = new JPanel(new BorderLayout(10, 0));
            cab.setOpaque(false);
            cab.add(new JLabel(Iconos.chat(26, Tema::acento)), BorderLayout.WEST);
            JPanel t = new JPanel();
            t.setOpaque(false);
            t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
            t.add(new Etiqueta("ServiBot", Etiqueta.Estilo.NEGRITA));
            Etiqueta sub = new Etiqueta("Soporte técnico · en línea", Etiqueta.Estilo.PEQUENA);
            sub.setForeground(Tema.verde());
            t.add(sub);
            cab.add(t, BorderLayout.CENTER);
            add(cab, BorderLayout.NORTH);

            mensajes.setOpaque(false);
            mensajes.setLayout(new BoxLayout(mensajes, BoxLayout.Y_AXIS));
            JPanel envol = new JPanel(new BorderLayout());
            envol.setOpaque(false);
            envol.add(mensajes, BorderLayout.NORTH);
            scroll = Scroll.redondo(envol);
            scroll.getViewport().setOpaque(false);
            add(scroll, BorderLayout.CENTER);

            chips.setOpaque(false);
            for (String q : new String[] {"¿Qué normativa aplica?", "Secuencia de diagnóstico", "Falta un repuesto"}) {
                JButton chip = new JButton(q);
                com.localrepair.views.components.Botones.secundario(chip);
                chip.addActionListener(e -> preguntar(q));
                chips.add(chip);
            }
            JPanel entrada = new JPanel(new BorderLayout(6, 0));
            entrada.setOpaque(false);
            campo.putClientProperty("JTextField.placeholderText", "Escribe tu consulta...");
            campo.getAccessibleContext().setAccessibleName("Consulta a ServiBot");
            campo.addActionListener(e -> enviarEscrito());
            AyudaVista.destacar(enviar);
            enviar.getAccessibleContext().setAccessibleName("Enviar consulta");
            enviar.addActionListener(e -> enviarEscrito());
            entrada.add(campo, BorderLayout.CENTER);
            entrada.add(enviar, BorderLayout.EAST);
            JPanel sur = new JPanel(new BorderLayout(0, 6));
            sur.setOpaque(false);
            sur.add(chips, BorderLayout.NORTH);
            sur.add(entrada, BorderLayout.SOUTH);
            add(sur, BorderLayout.SOUTH);
        }

        void reiniciar(SolicitudAveria obra) {
            mensajes.removeAll();
            String saludo = obra == null ? "Hola, soy ServiBot. Estoy aquí para ayudarte con dudas técnicas."
                : "Hola, soy ServiBot. Estoy aquí para ayudarte con dudas técnicas durante la intervención #"
                    + obra.getIdSolicitud() + ".";
            anadir(saludo, false);
        }

        private Burbuja anadir(String texto, boolean delUsuario) {
            Burbuja b = new Burbuja(texto, delUsuario);
            JPanel fila = new JPanel(new FlowLayout(delUsuario ? FlowLayout.RIGHT : FlowLayout.LEFT, 8, 4));
            fila.setOpaque(false);
            fila.add(b);
            mensajes.add(fila);
            mensajes.revalidate();
            mensajes.repaint();
            javax.swing.SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar()
                .setValue(scroll.getVerticalScrollBar().getMaximum()));
            return b;
        }

        private void enviarEscrito() {
            String q = campo.getText().trim();
            if (!q.isEmpty()) {
                campo.setText("");
                preguntar(q);
            }
        }

        private void preguntar(String pregunta) {
            anadir(pregunta, true);
            Burbuja respuesta = anadir("Escribiendo...", false);
            campo.setEnabled(false);
            enviar.setEnabled(false);
            TareaAsync.ejecutarSilencioso(() -> controlador.consultarServiBot(pregunta), r -> {
                campo.setEnabled(true);
                enviar.setEnabled(true);
                if (r.ok() && r.valor() != null && !r.valor().isBlank()) {
                    respuesta.setTexto(r.valor());
                } else {
                    respuesta.setTexto("ServiBot no está disponible ahora mismo. Puedes seguir trabajando; "
                        + "tus datos no se han perdido.");
                }
                campo.requestFocusInWindow();
            });
        }
    }
}
