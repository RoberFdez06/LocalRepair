package com.localrepair.views.profesional;

import com.localrepair.views.components.Scroll;
import com.localrepair.controllers.ProfesionalController;
import com.localrepair.controllers.Resultado;
import com.localrepair.dto.PresupuestoDTO;
import com.localrepair.enums.EstadoValidacion;
import com.localrepair.models.AcreditacionProfesional;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.Profesional;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.Navegador;
import com.localrepair.views.PanelNavegable;
import com.localrepair.views.components.CampoValidado;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.GaleriaFotos;
import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.Tarjeta;
import com.localrepair.views.components.Tema;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/**
 * V-09. Formulario de presupuesto. Los importes se calculan siempre en el controlador (RN-03):
 * la vista solo manda horas, tarifa y materiales y pinta lo que devuelve.
 */
public class FormularioPresupuesto extends PanelNavegable {
    private static final String TEXTO_RN01 = "Acceso denegado: Requiere acreditación validada para esta categoría";
    private static final int RETARDO_CALCULO_MS = 350;
    private static final int COLUMNA_PAPELERA = 2;

    private record Carga(SolicitudAveria solicitud, CategoriaServicio categoria, boolean acreditado,
                         BigDecimal tarifaBase) {
    }

    private final ProfesionalController controlador;
    private final Navegador navegador;

    private final Etiqueta lblTitulo = Etiqueta.titulo("Emitir presupuesto");
    private final Etiqueta lblSubtitulo = Etiqueta.tenue(" ");
    private final GaleriaFotos fotos;
    private final CajaAviso cajaLicencia = new CajaAviso(Tema::verde);
    private final CampoValidado campoHoras = new CampoValidado("Horas estimadas", "0", false);
    private final CampoValidado campoTarifa = new CampoValidado("Tarifa base (€/h)", "0", false);
    private final Etiqueta lblManoObra = new Etiqueta("= 0,00 €", Etiqueta.Estilo.NEGRITA);
    private final DefaultTableModel modeloMateriales = new DefaultTableModel(
        new Object[] {"CONCEPTO", "PRECIO (€)", ""}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return columna != COLUMNA_PAPELERA;
        }
    };
    private final JTable tablaMateriales = new JTable(modeloMateriales);
    private final JTextArea txtNotas = new JTextArea(6, 30);
    private final JButton btnAsistente = AyudaVista.boton("Redactar con IA", false);
    private final Etiqueta lblAvisoNotas = new Etiqueta("", Etiqueta.Estilo.PEQUENA);
    // RF-27: tras redactar con IA el técnico dice si el texto le sirvió.
    private final JPanel filaValoracionIA = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JLabel lblValoracionIA = new JLabel("¿Te sirvió el texto?");
    private final JButton btnMeSirve = new JButton("Me sirve");
    private final JButton btnNoMeSirve = new JButton("No me sirve");
    private final JButton btnAnadir = AyudaVista.boton("+ Añadir", false);

    private final Etiqueta lblResManoObra = new Etiqueta("0,00 €", Etiqueta.Estilo.NORMAL);
    private final Etiqueta lblResMateriales = new Etiqueta("0,00 €", Etiqueta.Estilo.NORMAL);
    private final Etiqueta lblResMaterialesTitulo = new Etiqueta("Materiales (0)", Etiqueta.Estilo.TENUE);
    private final Etiqueta lblResTotal = new Etiqueta("0,00 €", Etiqueta.Estilo.TITULO_GRANDE);
    private final Etiqueta lblResComisionTitulo = new Etiqueta("Comisión plataforma", Etiqueta.Estilo.NORMAL);
    private final Etiqueta lblResComision = new Etiqueta("0,00 €", Etiqueta.Estilo.NORMAL);
    private final Etiqueta lblResNeto = new Etiqueta("0,00 €", Etiqueta.Estilo.NEGRITA);
    private final JButton btnEnviar = AyudaVista.boton("Enviar presupuesto", true);
    private final JButton btnCancelar = AyudaVista.boton("Cancelar", false);

    private final Timer retardoCalculo = new Timer(RETARDO_CALCULO_MS, e -> calcularVistaPrevia());
    private int secuenciaCalculo;
    private SolicitudAveria solicitud;
    private CategoriaServicio categoria;
    private boolean bloqueado;
    private boolean cargando;

    public FormularioPresupuesto(ContextoApp contexto, Navegador navegador) {
        this.controlador = contexto.profesional();
        this.navegador = navegador;
        this.fotos = new GaleriaFotos(controlador::fotosDe);
        retardoCalculo.setRepeats(false);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(24, 28, 20, 28));

        JButton volver = AyudaVista.boton("Volver al marketplace", false);
        volver.addActionListener(e -> navegador.irA("marketplace"));
        add(AyudaVista.cabecera(lblTitulo, lblSubtitulo, volver),
            BorderLayout.NORTH);

        JPanel izquierda = new JPanel();
        izquierda.setOpaque(false);
        izquierda.setLayout(new BoxLayout(izquierda, BoxLayout.Y_AXIS));
        alinear(izquierda, cajaLicencia, 14);
        alinear(izquierda, crearFotos(), 14);
        alinear(izquierda, crearManoDeObra(), 14);
        alinear(izquierda, crearMateriales(), 14);
        alinear(izquierda, crearNotas(), 0);
        JPanel envoltorio = new AyudaVista.PanelDesplazable(new BorderLayout());
        envoltorio.add(izquierda, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(envoltorio, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
            JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        Scroll.configurar(scroll);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);

        JPanel cuerpo = new JPanel(new BorderLayout(16, 0));
        cuerpo.setOpaque(false);
        cuerpo.add(scroll, BorderLayout.CENTER);
        cuerpo.add(crearResumen(), BorderLayout.EAST);
        add(cuerpo, BorderLayout.CENTER);

        configurarEventos();
    }

    // ---- Construccion ----

    private static void alinear(JPanel panel, JComponent c, int separacionDespues) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(c);
        if (separacionDespues > 0) {
            panel.add(AyudaVista.espacio(separacionDespues));
        }
    }

    private Tarjeta crearFotos() {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 10));
        t.add(AyudaVista.seccion("Fotos de la avería"), BorderLayout.NORTH);
        t.add(fotos, BorderLayout.CENTER);
        return t;
    }

    private Tarjeta crearManoDeObra() {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 10));
        t.add(AyudaVista.seccion("Cálculo de mano de obra"), BorderLayout.NORTH);
        JPanel fila = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        fila.setOpaque(false);
        campoHoras.setPreferredSize(new Dimension(150, campoHoras.getPreferredSize().height));
        campoTarifa.setPreferredSize(new Dimension(170, campoTarifa.getPreferredSize().height));
        Etiqueta por = Etiqueta.tenue("×");
        por.setBorder(BorderFactory.createEmptyBorder(22, 0, 0, 0));
        lblManoObra.setBorder(BorderFactory.createEmptyBorder(22, 0, 0, 0));
        fila.add(campoHoras);
        fila.add(por);
        fila.add(campoTarifa);
        fila.add(lblManoObra);
        t.add(fila, BorderLayout.CENTER);
        return t;
    }

    private Tarjeta crearMateriales() {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 10));
        JPanel cab = new JPanel(new BorderLayout());
        cab.setOpaque(false);
        cab.add(AyudaVista.seccion("Desglose de materiales y repuestos"), BorderLayout.WEST);
        cab.add(btnAnadir, BorderLayout.EAST);
        t.add(cab, BorderLayout.NORTH);

        tablaMateriales.setRowHeight(36);
        tablaMateriales.setFillsViewportHeight(true);
        tablaMateriales.setShowVerticalLines(false);
        tablaMateriales.setShowHorizontalLines(true);
        tablaMateriales.setIntercellSpacing(new Dimension(0, 1));
        tablaMateriales.setGridColor(Tema.borde());
        Tema.alCambiar(() -> tablaMateriales.setGridColor(Tema.borde()));
        tablaMateriales.getTableHeader().setReorderingAllowed(false);
        tablaMateriales.getColumnModel().getColumn(COLUMNA_PAPELERA).setMaxWidth(48);
        tablaMateriales.getColumnModel().getColumn(COLUMNA_PAPELERA).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object valor) {
                setIcon(AyudaVista.papelera(16));
                setText("");
                setHorizontalAlignment(SwingConstants.CENTER);
            }
        });
        tablaMateriales.getAccessibleContext().setAccessibleName("Materiales y repuestos");
        JScrollPane sp = Scroll.redondo(tablaMateriales);
        sp.setPreferredSize(new Dimension(300, 140));
        t.add(sp, BorderLayout.CENTER);
        return t;
    }

    private Tarjeta crearNotas() {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 10));
        JPanel cab = new JPanel(new BorderLayout());
        cab.setOpaque(false);
        cab.add(AyudaVista.seccion("Notas técnicas"), BorderLayout.WEST);
        btnAsistente.setIcon(Iconos.chispa(16, Tema::acento));
        cab.add(btnAsistente, BorderLayout.EAST);
        t.add(cab, BorderLayout.NORTH);
        txtNotas.setLineWrap(true);
        txtNotas.setWrapStyleWord(true);
        txtNotas.getAccessibleContext().setAccessibleName("Notas técnicas");
        txtNotas.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        JScrollPane sp = Scroll.redondo(txtNotas);
        t.add(sp, BorderLayout.CENTER);
        filaValoracionIA.setOpaque(false);
        com.localrepair.views.components.Botones.secundario(btnMeSirve);
        com.localrepair.views.components.Botones.secundario(btnNoMeSirve);
        btnMeSirve.addActionListener(e -> valorarRedaccion(true));
        btnNoMeSirve.addActionListener(e -> valorarRedaccion(false));
        filaValoracionIA.add(lblValoracionIA);
        filaValoracionIA.add(btnMeSirve);
        filaValoracionIA.add(btnNoMeSirve);
        filaValoracionIA.setVisible(false);
        JPanel pie = new JPanel();
        pie.setOpaque(false);
        pie.setLayout(new BoxLayout(pie, BoxLayout.Y_AXIS));
        lblAvisoNotas.setAlignmentX(Component.LEFT_ALIGNMENT);
        filaValoracionIA.setAlignmentX(Component.LEFT_ALIGNMENT);
        pie.add(lblAvisoNotas);
        pie.add(filaValoracionIA);
        t.add(pie, BorderLayout.SOUTH);
        lblAvisoNotas.setVisible(false);
        return t;
    }

    private Tarjeta crearResumen() {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 14));
        t.setPreferredSize(new Dimension(330, 10));
        JPanel cab = new JPanel(new BorderLayout());
        cab.setOpaque(false);
        cab.add(AyudaVista.seccion("Resumen económico"), BorderLayout.WEST);
        t.add(cab, BorderLayout.NORTH);

        JPanel filas = new JPanel();
        filas.setOpaque(false);
        filas.setLayout(new BoxLayout(filas, BoxLayout.Y_AXIS));
        alinear(filas, fila(new Etiqueta("Mano de obra", Etiqueta.Estilo.TENUE), lblResManoObra), 6);
        alinear(filas, fila(lblResMaterialesTitulo, lblResMateriales), 12);
        Etiqueta totalTitulo = new Etiqueta("Importe total", Etiqueta.Estilo.NEGRITA);
        alinear(filas, fila(totalTitulo, lblResTotal), 8);
        lblResComisionTitulo.setForeground(Tema.rojoUrgencia());
        lblResComision.setForeground(Tema.rojoUrgencia());
        lblResNeto.setForeground(Tema.verde());
        Etiqueta netoTitulo = new Etiqueta("Neto a recibir", Etiqueta.Estilo.NEGRITA);
        netoTitulo.setForeground(Tema.verde());
        alinear(filas, fila(lblResComisionTitulo, lblResComision), 6);
        alinear(filas, fila(netoTitulo, lblResNeto), 0);
        JPanel envol = new JPanel(new BorderLayout());
        envol.setOpaque(false);
        envol.add(filas, BorderLayout.NORTH);
        t.add(envol, BorderLayout.CENTER);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setOpaque(false);
        btnEnviar.setIcon(Iconos.flecha(16, Iconos.fijo(java.awt.Color.WHITE)));
        botones.add(btnCancelar);
        botones.add(btnEnviar);
        t.add(botones, BorderLayout.SOUTH);
        return t;
    }

    private static JPanel fila(JLabel izquierda, JLabel derecha) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(izquierda, BorderLayout.WEST);
        p.add(derecha, BorderLayout.EAST);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height + 6));
        return p;
    }

    private void configurarEventos() {
        javax.swing.event.DocumentListener alCambiar = new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                programarCalculo();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                programarCalculo();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                programarCalculo();
            }
        };
        campoHoras.getCampo().getDocument().addDocumentListener(alCambiar);
        campoTarifa.getCampo().getDocument().addDocumentListener(alCambiar);
        modeloMateriales.addTableModelListener(e -> programarCalculo());

        btnAnadir.addActionListener(e -> {
            modeloMateriales.addRow(new Object[] {"", "0", ""});
            int fila = modeloMateriales.getRowCount() - 1;
            tablaMateriales.editCellAt(fila, 0);
            tablaMateriales.changeSelection(fila, 0, false, false);
            if (tablaMateriales.getEditorComponent() != null) {
                tablaMateriales.getEditorComponent().requestFocusInWindow();
            }
        });
        tablaMateriales.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int fila = tablaMateriales.rowAtPoint(e.getPoint());
                int col = tablaMateriales.columnAtPoint(e.getPoint());
                if (fila >= 0 && col == COLUMNA_PAPELERA && !bloqueado) {
                    if (tablaMateriales.isEditing()) {
                        tablaMateriales.getCellEditor().stopCellEditing();
                    }
                    modeloMateriales.removeRow(fila);
                }
            }
        });
        btnCancelar.addActionListener(e -> navegador.irA("marketplace"));
        btnEnviar.addActionListener(e -> enviar());
        btnAsistente.addActionListener(e -> redactarConAsistente());
        // Esc vuelve al marketplace (RNF-13); Enter en los campos numericos pasa al siguiente.
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(javax.swing.KeyStroke.getKeyStroke("ESCAPE"), "volver");
        getActionMap().put("volver", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (isShowing() && !tablaMateriales.isEditing()) {
                    navegador.irA("marketplace");
                }
            }
        });
        campoHoras.alEnter(() -> campoHoras.getCampo().transferFocus());
        campoTarifa.alEnter(() -> campoTarifa.getCampo().transferFocus());
    }

    // ---- Carga ----

    @Override
    public void alMostrarse(Object parametro) {
        if (!(parametro instanceof Integer id)) {
            return;
        }
        reiniciarFormulario();
        fotos.cargar(id);
        cargando = true;
        com.localrepair.views.components.TareaAsync.ejecutar(this, "Cargando solicitud...", () -> {
            Resultado<SolicitudAveria> s = controlador.obtenerSolicitud(id);
            if (s.esFallo()) {
                return Resultado.<Carga>error(s.mensaje());
            }
            List<CategoriaServicio> cats = controlador.listarCategorias().valor();
            CategoriaServicio cat = cats == null ? null : cats.stream()
                .filter(c -> c.getIdCategoria() == s.valor().getIdCategoria()).findFirst().orElse(null);
            boolean ok = cat != null && !cat.isRequiereLicencia();
            List<AcreditacionProfesional> acs = controlador.misAcreditaciones().valor();
            if (!ok && acs != null) {
                ok = acs.stream().anyMatch(a -> a.getIdCategoria() == s.valor().getIdCategoria()
                    && a.getEstadoValidacion() == EstadoValidacion.VALIDADO);
            }
            Resultado<Usuario> perfil = controlador.obtenerPerfilProfesional();
            BigDecimal tarifa = perfil.ok() && perfil.valor() instanceof Profesional p ? p.getTarifaHoraBase() : null;
            return Resultado.ok(new Carga(s.valor(), cat, ok, tarifa));
        }, r -> {
            cargando = false;
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                navegador.irA("marketplace");
                return;
            }
            Carga c = r.valor();
            solicitud = c.solicitud();
            categoria = c.categoria();
            lblTitulo.setText("Emitir presupuesto — Solicitud #" + solicitud.getIdSolicitud());
            lblSubtitulo.setText(solicitud.getTitulo());
            String nombreCat = categoria == null ? "esta categoría" : categoria.getNombreCategoria();
            if (c.acreditado()) {
                boolean sinLicencia = categoria != null && !categoria.isRequiereLicencia();
                cajaLicencia.poner(Iconos.escudo(22, Tema::verde),
                    sinLicencia ? nombreCat + " no necesita licencia" : "Licencia validada para " + nombreCat,
                    sinLicencia ? "Puedes enviar tu presupuesto."
                        : "Tu acreditación está validada por un administrador.");
                bloquear(false);
            } else {
                mostrarDenegado();
            }
            if (c.tarifaBase() != null) {
                campoTarifa.setTexto(AyudaVista.decimalATexto(c.tarifaBase()));
            }
            if (categoria != null) {
                lblResComisionTitulo.setText("Comisión plataforma (" + AyudaVista.decimalATexto(
                    categoria.getPorcentajeComision()) + " %)");
            }
            calcularVistaPrevia();
        });
    }

    private void reiniciarFormulario() {
        solicitud = null;
        categoria = null;
        campoHoras.setTexto("");
        campoTarifa.setTexto("");
        campoHoras.limpiar();
        campoTarifa.limpiar();
        modeloMateriales.setRowCount(0);
        txtNotas.setText("");
        lblAvisoNotas.setVisible(false);
        filaValoracionIA.setVisible(false);
        lblTitulo.setText("Emitir presupuesto");
        lblSubtitulo.setText(" ");
        cajaLicencia.poner(Iconos.escudo(22, Tema::verde), "Comprobando licencia...", null);
        ponerResumenVacio();
        bloquear(true);
    }

    private void mostrarDenegado() {
        cajaLicencia.poner(Iconos.error(22, Tema::rojoUrgencia), TEXTO_RN01,
            "Solicita o espera la validación de tu acreditación en Mi perfil.");
        bloquear(true);
    }

    private void bloquear(boolean bloquear) {
        bloqueado = bloquear;
        campoHoras.setEnabled(!bloquear);
        campoTarifa.setEnabled(!bloquear);
        tablaMateriales.setEnabled(!bloquear);
        txtNotas.setEnabled(!bloquear);
        btnAnadir.setEnabled(!bloquear);
        btnAsistente.setEnabled(!bloquear);
        btnEnviar.setEnabled(!bloquear);
    }

    // ---- Calculo en vivo (siempre por el controlador) ----

    private void programarCalculo() {
        if (!cargando && solicitud != null) {
            retardoCalculo.restart();
        }
    }

    private void calcularVistaPrevia() {
        if (solicitud == null) {
            return;
        }
        BigDecimal horas = AyudaVista.aDecimal(campoHoras.getTexto());
        BigDecimal tarifa = AyudaVista.aDecimal(campoTarifa.getTexto());
        BigDecimal materiales = sumaMateriales();
        int idCategoria = solicitud.getIdCategoria();
        int secuencia = ++secuenciaCalculo;
        com.localrepair.views.components.TareaAsync.ejecutarSilencioso(
            () -> controlador.calcularVistaPrevia(horas, tarifa, materiales, idCategoria), r -> {
                if (secuencia != secuenciaCalculo) {
                    return;
                }
                if (r.ok()) {
                    pintarResumen(r.valor());
                } else {
                    ponerResumenVacio();
                }
            });
    }

    private void pintarResumen(Presupuesto p) {
        BigDecimal manoObra = p.getImporteTotal().subtract(p.getCosteMateriales());
        lblManoObra.setText("= " + AyudaVista.euros(manoObra));
        lblResManoObra.setText(AyudaVista.euros(manoObra));
        lblResMateriales.setText(AyudaVista.euros(p.getCosteMateriales()));
        lblResTotal.setText(AyudaVista.euros(p.getImporteTotal()));
        lblResComision.setText("− " + AyudaVista.euros(p.getComisionPlataforma()));
        lblResNeto.setText(AyudaVista.euros(p.getImporteTotal().subtract(p.getComisionPlataforma())));
        lblResMaterialesTitulo.setText("Materiales (" + modeloMateriales.getRowCount() + ")");
    }

    private void ponerResumenVacio() {
        String vacio = "—";
        lblManoObra.setText("= " + vacio);
        lblResManoObra.setText(vacio);
        lblResMateriales.setText(vacio);
        lblResTotal.setText(vacio);
        lblResComision.setText(vacio);
        lblResNeto.setText(vacio);
        lblResMaterialesTitulo.setText("Materiales (" + modeloMateriales.getRowCount() + ")");
    }

    /** Suma los precios de la tabla en un unico coste de materiales (la base de datos guarda un solo importe). */
    private BigDecimal sumaMateriales() {
        BigDecimal suma = BigDecimal.ZERO;
        for (int i = 0; i < modeloMateriales.getRowCount(); i++) {
            BigDecimal precio = AyudaVista.aDecimal(String.valueOf(modeloMateriales.getValueAt(i, 1)));
            if (precio != null) {
                suma = suma.add(precio);
            }
        }
        return suma;
    }

    private boolean preciosMaterialesValidos() {
        for (int i = 0; i < modeloMateriales.getRowCount(); i++) {
            if (AyudaVista.aDecimal(String.valueOf(modeloMateriales.getValueAt(i, 1))) == null) {
                return false;
            }
        }
        return true;
    }

    // ---- Acciones ----

    private void enviar() {
        if (bloqueado || solicitud == null) {
            return;
        }
        if (tablaMateriales.isEditing()) {
            tablaMateriales.getCellEditor().stopCellEditing();
        }
        campoHoras.limpiar();
        campoTarifa.limpiar();
        if (!preciosMaterialesValidos()) {
            Dialogos.aviso(this, "Hay un precio de materiales que no es un número. Corrígelo antes de enviar.");
            return;
        }
        BigDecimal horas = AyudaVista.aDecimal(campoHoras.getTexto());
        BigDecimal tarifa = AyudaVista.aDecimal(campoTarifa.getTexto());
        BigDecimal materiales = sumaMateriales();
        int idCategoria = solicitud.getIdCategoria();
        PresupuestoDTO dto = new PresupuestoDTO(solicitud.getIdSolicitud(), horas, tarifa, materiales,
            textoNotasConMateriales());
        btnEnviar.setEnabled(false);
        // El importe de la confirmacion se pide al controlador (RN-03).
        com.localrepair.views.components.TareaAsync.ejecutar(this, "Calculando importe...",
            () -> controlador.calcularVistaPrevia(horas, tarifa, materiales, idCategoria), r -> {
                btnEnviar.setEnabled(!bloqueado);
                if (r.esFallo()) {
                    mostrarFallo(r.mensaje(), r.camposInvalidos());
                    return;
                }
                if (Dialogos.confirmar(this, "Enviar presupuesto", "Vas a enviar un presupuesto de "
                    + AyudaVista.euros(r.valor().getImporteTotal()) + ".\nDespués no podrás cambiarlo. "
                    + "¿Quieres enviarlo?")) {
                    emitir(dto);
                }
            });
    }

    private void emitir(PresupuestoDTO dto) {
        btnEnviar.setEnabled(false);
        com.localrepair.views.components.TareaAsync.ejecutar(this, "Enviando presupuesto...",
            () -> controlador.emitirPresupuesto(dto), r -> {
                btnEnviar.setEnabled(!bloqueado);
                if (r.ok()) {
                    Dialogos.exito(this, "Presupuesto enviado. El cliente recibirá un aviso y tiene 72 horas para aceptarlo.");
                    navegador.irA("marketplace");
                    return;
                }
                mostrarFallo(r.mensaje(), r.camposInvalidos());
            });
    }

    private void mostrarFallo(String mensaje, List<String> camposInvalidos) {
        marcarCamposInvalidos(camposInvalidos);
        String msg = mensaje == null ? "" : mensaje;
        if (msg.toLowerCase().contains("acredit")) {
            mostrarDenegado();
        }
        Dialogos.error(this, msg);
    }

    private void marcarCamposInvalidos(List<String> campos) {
        for (String c : campos) {
            String n = c.toLowerCase();
            if (n.contains("horas")) {
                campoHoras.marcarError("Debe ser mayor que cero");
            } else if (n.contains("tarifa")) {
                campoTarifa.marcarError("Entre 0,01 y 500,00 €/h");
            }
        }
    }

    /** Las notas viajan como descripcion; el concepto de cada material se anade para que el cliente lo vea. */
    private String textoNotasConMateriales() {
        List<String> lineas = new ArrayList<>();
        for (int i = 0; i < modeloMateriales.getRowCount(); i++) {
            String concepto = String.valueOf(modeloMateriales.getValueAt(i, 0)).trim();
            if (!concepto.isEmpty()) {
                BigDecimal precio = AyudaVista.aDecimal(String.valueOf(modeloMateriales.getValueAt(i, 1)));
                lineas.add("- " + concepto + ": " + AyudaVista.euros(precio));
            }
        }
        String notas = txtNotas.getText().trim();
        if (lineas.isEmpty()) {
            return notas;
        }
        return (notas.isEmpty() ? "" : notas + "\n\n") + "Materiales:\n" + String.join("\n", lineas);
    }

    // Guarda la decisión en segundo plano. Si falla no se molesta al técnico: el texto ya está en las notas.
    private void valorarRedaccion(boolean aceptada) {
        btnMeSirve.setVisible(false);
        btnNoMeSirve.setVisible(false);
        lblValoracionIA.setText("Gracias, lo tendremos en cuenta.");
        com.localrepair.views.components.TareaAsync.ejecutarSilencioso(
            () -> controlador.valorarRedaccion(aceptada), r -> { });
    }

    private void redactarConAsistente() {
        String notas = txtNotas.getText();
        lblAvisoNotas.setVisible(false);
        filaValoracionIA.setVisible(false);
        btnAsistente.setEnabled(false);
        com.localrepair.views.components.TareaAsync.ejecutar(this, "Redactando con el asistente...",
            () -> controlador.redactarConAsistente(notas), r -> {
                btnAsistente.setEnabled(!bloqueado);
                if (r.ok() && r.valor() != null && !r.valor().isBlank()) {
                    txtNotas.setText(r.valor());
                    lblValoracionIA.setText("¿Te sirvió el texto?");
                    btnMeSirve.setVisible(true);
                    btnNoMeSirve.setVisible(true);
                    filaValoracionIA.setVisible(true);
                } else {
                    // Las notas escritas se conservan: solo se avisa.
                    lblAvisoNotas.setText("Asistente no disponible: continúa en modo manual");
                    lblAvisoNotas.setForeground(Tema.naranja());
                    lblAvisoNotas.setIcon(Iconos.aviso(14, Tema::naranja));
                    lblAvisoNotas.setVisible(true);
                }
            });
    }
}
