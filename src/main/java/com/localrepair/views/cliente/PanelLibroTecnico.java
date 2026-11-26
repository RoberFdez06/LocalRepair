package com.localrepair.views.cliente;

import com.localrepair.controllers.Resultado;
import com.localrepair.dto.HistorialViviendaDTO;
import com.localrepair.models.Vivienda;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.Navegador;
import com.localrepair.views.components.Botones;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.EstadoVacio;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.InsigniaEstado;
import com.localrepair.views.components.Tarjeta;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.TextoAjustable;
import com.localrepair.views.components.Tema;
import com.localrepair.views.components.Iconos;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** V-07: libro tecnico de una vivienda con ficha del inmueble y linea de tiempo de intervenciones (CU-10). */
public class PanelLibroTecnico extends PanelPagina {
    private final ContextoApp ctx;
    private final JComboBox<Vivienda> cmbVivienda = new JComboBox<>();
    private final TextoAjustable lblAlias = new TextoAjustable("", Etiqueta.Estilo.NEGRITA);
    private final TextoAjustable lblDireccion = new TextoAjustable("", Etiqueta.Estilo.TENUE);
    private final Etiqueta lblCp = new Etiqueta("", Etiqueta.Estilo.NORMAL);
    private final Etiqueta lblIntervenciones = new Etiqueta("", Etiqueta.Estilo.NORMAL);
    private final Etiqueta lblInversion = new Etiqueta("", Etiqueta.Estilo.NORMAL);
    private final JPanel lineaTiempo = new JPanel();
    private final Navegador nav;
    private final JButton btnExportar = new JButton("Exportar expediente PDF", Iconos.documento(14, Tema::texto));
    private JPanel fila;
    private EstadoVacio vacioSinViviendas;
    private EstadoVacio vacioSinObras;
    private boolean cargando;

    public PanelLibroTecnico(ContextoApp ctx, Navegador nav) {
        super("Libro técnico", "Expediente histórico de intervenciones por inmueble.");
        this.ctx = ctx;
        this.nav = nav;
        construir();
    }

    private void construir() {
        cmbVivienda.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                Vivienda viv = (Vivienda) v;
                return super.getListCellRendererComponent(l, viv == null ? "Sin viviendas" : viv.getAlias(), i, s, f);
            }
        });
        cmbVivienda.getAccessibleContext().setAccessibleName("Vivienda");
        cmbVivienda.setPreferredSize(new Dimension(220, cmbVivienda.getPreferredSize().height));
        cmbVivienda.addActionListener(e -> {
            if (!cargando && cmbVivienda.getSelectedItem() instanceof Vivienda v) {
                cargarLibro(v);
            }
        });

        Botones.secundario(btnExportar);
        btnExportar.setEnabled(false);
        btnExportar.addActionListener(e -> {
            if (cmbVivienda.getSelectedItem() instanceof Vivienda v) {
                guardarPdf("expediente-" + v.getAlias(),
                    destino -> ctx.cliente().exportarExpediente(v.getIdVivienda(), destino));
            }
        });
        setAcciones(cmbVivienda, btnExportar);

        fila = new JPanel(new BorderLayout(20, 0));
        fila.setOpaque(false);
        fila.add(crearFicha(), BorderLayout.WEST);
        lineaTiempo.setOpaque(false);
        lineaTiempo.setLayout(new BoxLayout(lineaTiempo, BoxLayout.Y_AXIS));
        vacioSinObras = new EstadoVacio(EstadoVacio.iconoLibro(), "Esta vivienda aún no tiene intervenciones",
            "Cuando un profesional termine una reparación aparecerá aquí, con su factura.", "Publicar avería",
            () -> nav.irA("publicar"));
        vacioSinObras.setVisible(false);
        JPanel envoltorio = new JPanel(new BorderLayout());
        envoltorio.setOpaque(false);
        envoltorio.add(lineaTiempo, BorderLayout.NORTH);
        envoltorio.add(vacioSinObras, BorderLayout.CENTER);
        fila.add(envoltorio, BorderLayout.CENTER);
        agregar(fila);

        vacioSinViviendas = new EstadoVacio(EstadoVacio.iconoCasa(), "Aún no tienes viviendas",
            "El libro técnico se organiza por vivienda. Añade la primera para empezar.", "Añadir vivienda",
            this::anadirVivienda);
        vacioSinViviendas.setVisible(false);
        agregar(vacioSinViviendas);
    }

    private void anadirVivienda() {
        new DialogoViviendas(SwingUtilities.getWindowAncestor(this), ctx.cliente(), () -> alMostrarse(null))
            .setVisible(true);
    }

    /** Pide dónde guardar el PDF, lo genera en segundo plano y avisa del resultado. */
    private void guardarPdf(String nombreSugerido, Function<Path, Resultado<Void>> generar) {
        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle("Guardar PDF");
        selector.setSelectedFile(new File(nombreSugerido.replaceAll("[^\\p{L}\\p{N}_-]", "_") + ".pdf"));
        if (selector.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path destino = selector.getSelectedFile().toPath();
        if (!destino.getFileName().toString().toLowerCase().endsWith(".pdf")) {
            destino = destino.resolveSibling(destino.getFileName() + ".pdf");
        }
        Path ruta = destino;
        TareaAsync.ejecutar(this, "Generando el PDF...", () -> generar.apply(ruta), (Resultado<Void> r) -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
            } else {
                Dialogos.exito(this, "PDF guardado en " + ruta);
            }
        });
    }

    private JComponent crearFicha() {
        Tarjeta t = new Tarjeta(new BorderLayout());
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        lblAlias.setFont(lblAlias.getFont().deriveFont(lblAlias.getFont().getSize2D() + 2f));
        p.add(izq(lblAlias));
        p.add(izq(lblDireccion));
        p.add(Box.createVerticalStrut(12));
        p.add(izq(Etiqueta.seccion("C.P.")));
        p.add(izq(lblCp));
        p.add(Box.createVerticalStrut(8));
        p.add(izq(Etiqueta.seccion("INTERVENCIONES")));
        p.add(izq(lblIntervenciones));
        p.add(Box.createVerticalStrut(8));
        p.add(izq(Etiqueta.seccion("INVERSIÓN TOTAL")));
        p.add(izq(lblInversion));
        t.add(p, BorderLayout.CENTER);
        // Ancho fijo de 250 px y alto según el contenido, para que la ficha nunca se corte.
        JPanel arriba = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(250, super.getPreferredSize().height);
            }
        };
        arriba.setOpaque(false);
        arriba.add(t, BorderLayout.NORTH);
        return arriba;
    }

    private static JComponent izq(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        return c;
    }

    /** El parametro es el id de una vivienda (opcional) para abrir el libro en esa vivienda. */
    @Override
    public void alMostrarse(Object parametro) {
        int idPreferida = parametro instanceof Integer id ? id
            : cmbVivienda.getSelectedItem() instanceof Vivienda v ? v.getIdVivienda() : -1;
        TareaAsync.ejecutar(this, "Cargando tus viviendas...", ctx.cliente()::listarViviendas, r -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            cargando = true;
            DefaultComboBoxModel<Vivienda> modelo = new DefaultComboBoxModel<>();
            Vivienda elegida = null;
            for (Vivienda v : r.valor()) {
                modelo.addElement(v);
                if (v.getIdVivienda() == idPreferida) {
                    elegida = v;
                }
            }
            cmbVivienda.setModel(modelo);
            if (elegida != null) {
                cmbVivienda.setSelectedItem(elegida);
            }
            cargando = false;
            if (modelo.getSize() == 0) {
                mostrarVacio();
            } else {
                cargarLibro((Vivienda) cmbVivienda.getSelectedItem());
            }
        });
    }

    /** Caso sin viviendas: solo se ve el estado vacío con el botón para añadir una. */
    private void mostrarVacio() {
        lineaTiempo.removeAll();
        fila.setVisible(false);
        vacioSinViviendas.setVisible(true);
        cmbVivienda.setEnabled(false);
        btnExportar.setEnabled(false);
        contenido.revalidate();
        contenido.repaint();
    }

    private void cargarLibro(Vivienda v) {
        fila.setVisible(true);
        vacioSinViviendas.setVisible(false);
        cmbVivienda.setEnabled(true);
        btnExportar.setEnabled(false);
        lblAlias.setText(v.getAlias());
        lblDireccion.setText(v.getDireccion() + (v.getPoblacion() == null ? "" : ", " + v.getPoblacion()));
        lblCp.setText(v.getCodigoPostal());
        TareaAsync.ejecutar(this, "Cargando el libro técnico...", () -> ctx.cliente().libroTecnico(v.getIdVivienda()),
            (Resultado<List<HistorialViviendaDTO>> r) -> {
                if (r.esFallo()) {
                    Dialogos.error(this, r.mensaje());
                    return;
                }
                mostrarHistorial(r.valor());
            });
    }

    private void mostrarHistorial(List<HistorialViviendaDTO> historial) {
        List<HistorialViviendaDTO> orden = new ArrayList<>(historial);
        orden.sort(Comparator.comparing((HistorialViviendaDTO h) -> h.solicitud().getFechaCreacion(),
            Comparator.nullsLast(Comparator.reverseOrder())));
        BigDecimal total = BigDecimal.ZERO;
        for (HistorialViviendaDTO h : orden) {
            if (h.importeTotal() != null) {
                total = total.add(h.importeTotal());
            }
        }
        lblIntervenciones.setText(String.valueOf(orden.size()));
        lblInversion.setText(Formato.euros(total));
        lineaTiempo.removeAll();
        vacioSinObras.setVisible(orden.isEmpty());
        btnExportar.setEnabled(!orden.isEmpty());
        for (HistorialViviendaDTO h : orden) {
            lineaTiempo.add(izq(new Entrada(h, () -> {
                Vivienda v = (Vivienda) cmbVivienda.getSelectedItem();
                guardarPdf("factura-" + h.solicitud().getIdSolicitud(),
                    destino -> ctx.cliente().exportarFactura(v.getIdVivienda(), h.solicitud().getIdSolicitud(),
                        destino));
            })));
        }
        lineaTiempo.revalidate();
        lineaTiempo.repaint();
        contenido.revalidate();
    }

    /** Una intervencion: punto de color y linea a la izquierda, fecha y tarjeta a la derecha. */
    private static final class Entrada extends JPanel {
        private final Color punto;

        Entrada(HistorialViviendaDTO h, Runnable alPedirFactura) {
            super(new BorderLayout(10, 0));
            setOpaque(false);
            punto = InsigniaEstado.color(h.solicitud().getEstado()).get();
            JPanel guia = new JPanel() {
                @Override
                protected void paintComponent(Graphics g0) {
                    Graphics2D g = (Graphics2D) g0.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(Tema.borde());
                    g.setStroke(new BasicStroke(2f));
                    g.drawLine(10, 8, 10, getHeight());
                    g.setColor(InsigniaEstado.color(h.solicitud().getEstado()).get());
                    g.fillOval(4, 2, 12, 12);
                    g.dispose();
                }
            };
            guia.setOpaque(false);
            guia.setPreferredSize(new Dimension(22, 10));
            add(guia, BorderLayout.WEST);

            JPanel derecha = new JPanel();
            derecha.setOpaque(false);
            derecha.setLayout(new BoxLayout(derecha, BoxLayout.Y_AXIS));
            Etiqueta fecha = new Etiqueta(Formato.fecha(h.solicitud().getFechaCreacion()), Etiqueta.Estilo.MONO);
            fecha.setAlignmentX(LEFT_ALIGNMENT);
            derecha.add(fecha);
            derecha.add(Box.createVerticalStrut(4));
            Tarjeta t = new Tarjeta(new BorderLayout(0, 6));
            JPanel cab = new JPanel(new BorderLayout(12, 0));
            cab.setOpaque(false);
            cab.add(new TextoAjustable(h.solicitud().getTitulo(), Etiqueta.Estilo.NEGRITA), BorderLayout.CENTER);
            cab.add(new Etiqueta(Formato.euros(h.importeTotal()), Etiqueta.Estilo.NEGRITA), BorderLayout.EAST);
            t.add(cab, BorderLayout.NORTH);
            JPanel detalle = new JPanel();
            detalle.setOpaque(false);
            detalle.setLayout(new BoxLayout(detalle, BoxLayout.Y_AXIS));
            JLabel pro = new Etiqueta(h.nombreProfesional() == null ? "-" : h.nombreProfesional(),
                Iconos.casco(14, Tema::textoTenue), Etiqueta.Estilo.TENUE);
            pro.setAlignmentX(LEFT_ALIGNMENT);
            detalle.add(pro);
            StringBuilder extra = new StringBuilder();
            if (h.costeMateriales() != null && h.costeMateriales().signum() > 0) {
                extra.append("Materiales: ").append(Formato.euros(h.costeMateriales()));
            }
            if (h.descripcionPresupuesto() != null && !h.descripcionPresupuesto().isBlank()) {
                if (extra.length() > 0) {
                    extra.append(" · ");
                }
                extra.append(h.descripcionPresupuesto());
            }
            if (extra.length() > 0) {
                TextoAjustable e = new TextoAjustable(extra.toString(), Etiqueta.Estilo.PEQUENA);
                e.setAlignmentX(LEFT_ALIGNMENT);
                detalle.add(Box.createVerticalStrut(4));
                detalle.add(e);
            }
            JPanel estado = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
            estado.setOpaque(false);
            estado.add(new InsigniaEstado(h.solicitud().getEstado()));
            JButton btnFactura = new JButton("Factura PDF", Iconos.documento(12, Tema::texto));
            Botones.secundario(btnFactura);
            btnFactura.addActionListener(ev -> alPedirFactura.run());
            estado.add(Box.createHorizontalStrut(12));
            estado.add(btnFactura);
            estado.setAlignmentX(LEFT_ALIGNMENT);
            detalle.add(Box.createVerticalStrut(6));
            detalle.add(estado);
            t.add(detalle, BorderLayout.CENTER);
            t.setAlignmentX(LEFT_ALIGNMENT);
            derecha.add(t);
            derecha.add(Box.createVerticalStrut(4));
            add(derecha, BorderLayout.CENTER);
            setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        }
    }
}
