package com.localrepair.views.cliente;

import com.localrepair.views.components.Scroll;
import com.localrepair.views.components.TextosEnum;
import com.formdev.flatlaf.FlatClientProperties;
import com.localrepair.controllers.Resultado;
import com.localrepair.dto.TriajeResultadoDTO;
import com.localrepair.enums.NivelUrgencia;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Vivienda;
import com.localrepair.util.FileManager;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.Navegador;
import com.localrepair.views.components.CampoValidado;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.InsigniaUrgencia;
import com.localrepair.views.components.Tarjeta;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.TextoAjustable;
import com.localrepair.views.components.Tema;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.datatransfer.DataFlavor;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.TransferHandler;
import javax.swing.filechooser.FileNameExtensionFilter;

/** V-04: formulario para publicar una averia (CU-05). La categoria se elige a mano o con el triaje asistido. */
public class PanelNuevaSolicitud extends PanelPagina {
    private static final int MAX_IMAGENES = 6;
    // Solo para el aviso en pantalla. La regla real la aplica SolicitudService.
    private static final int MIN_FOTOS = 2;
    private static final String SUGERENCIA_NO_DISPONIBLE = "Asistente no disponible: continúa en modo manual";

    private final ContextoApp ctx;
    private final Navegador nav;

    private final JComboBox<Vivienda> cmbVivienda = new JComboBox<>();
    private final JComboBox<Object> cmbCategoria = new JComboBox<>();
    private final CampoValidado campoTitulo = new CampoValidado("Título", "Fuga de agua en baño principal", false);
    private final JTextArea txtDescripcion = new JTextArea(4, 40);
    private final Etiqueta errDescripcion = new Etiqueta(" ", Etiqueta.Estilo.PEQUENA);
    private final Etiqueta errVivienda = new Etiqueta(" ", Etiqueta.Estilo.PEQUENA);
    private final Etiqueta errCategoria = new Etiqueta(" ", Etiqueta.Estilo.PEQUENA);
    private final Map<NivelUrgencia, TarjetaUrgencia> tarjetasUrgencia = new EnumMap<>(NivelUrgencia.class);
    private NivelUrgencia urgencia = NivelUrgencia.NORMAL;
    private final List<Path> imagenes = new ArrayList<>();
    private final JPanel listaImagenes = new JPanel();
    private final ZonaImagenes zonaImagenes = new ZonaImagenes();
    private final Etiqueta lblContadorFotos = new Etiqueta(" ", Etiqueta.Estilo.PEQUENA);
    private boolean hayViviendas;
    // Evita que escribir mientras se publica vuelva a habilitar el botón.
    private boolean publicando;
    private final JPanel avisoSinVivienda = new JPanel(new BorderLayout(12, 0));
    private final JButton btnPublicar = new JButton("Publicar avería");
    private final JLabel lblResultadoIA = new JLabel();
    // RF-27: tras la sugerencia el cliente dice si le sirvió. Alimenta la tasa de aceptación del administrador.
    private final JPanel filaValoracionIA = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JLabel lblValoracionIA = new JLabel("¿Te sirvió la sugerencia?");
    private final JButton btnMeSirve = new JButton("Me sirve");
    private final JButton btnNoMeSirve = new JButton("No me sirve");
    private final JButton btnTriaje = new JButton("Verificar con IA", Iconos.chispa(16, () -> Tema.BLANCO));

    public PanelNuevaSolicitud(ContextoApp ctx, Navegador nav) {
        super("Publicar avería", "Describe el problema. La IA te ayudará a clasificarlo y fijar la urgencia.");
        this.ctx = ctx;
        this.nav = nav;
        construir();
    }

    private void construir() {
        Tarjeta formulario = new Tarjeta(new BorderLayout());
        formulario.add(crearFormulario(), BorderLayout.CENTER);

        JPanel lateral = new JPanel(new BorderLayout());
        lateral.setOpaque(false);
        lateral.add(crearPanelTriaje(), BorderLayout.NORTH);
        lateral.setPreferredSize(new Dimension(300, 10));

        JPanel fila = new JPanel(new BorderLayout(16, 0));
        fila.setOpaque(false);
        fila.add(formulario, BorderLayout.CENTER);
        fila.add(lateral, BorderLayout.EAST);
        agregar(fila);

        // Esc vuelve al dashboard si no hay nada escrito (RNF-13).
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("ESCAPE"), "cancelarFormulario");
        getActionMap().put("cancelarFormulario", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                cancelar();
            }
        });
    }

    private JComponent crearFormulario() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        // Vivienda
        JPanel filaVivienda = new JPanel(new BorderLayout());
        filaVivienda.setOpaque(false);
        filaVivienda.add(new Etiqueta("Vivienda", Etiqueta.Estilo.NEGRITA), BorderLayout.WEST);
        Etiqueta enlace = new Etiqueta("Gestionar viviendas", Etiqueta.Estilo.ENLACE);
        enlace.setFocusable(true);
        enlace.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                gestionarViviendas();
            }
        });
        enlace.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) {
                    gestionarViviendas();
                }
            }
        });
        filaVivienda.add(enlace, BorderLayout.EAST);
        cmbVivienda.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                Vivienda viv = (Vivienda) v;
                String texto = viv == null ? "Selecciona una vivienda" : viv.getAlias() + " — "
                    + viv.getDireccion() + " (" + viv.getCodigoPostal() + ")";
                return super.getListCellRendererComponent(l, texto, i, s, f);
            }
        });
        cmbVivienda.getAccessibleContext().setAccessibleName("Vivienda");
        configurarAvisoSinVivienda();

        // Descripcion
        txtDescripcion.setLineWrap(true);
        txtDescripcion.setWrapStyleWord(true);
        txtDescripcion.getAccessibleContext().setAccessibleName("Descripción");
        txtDescripcion.getDocument().addDocumentListener(new SimpleDocListener(this::actualizarAvisos));
        // Tab sale del area de texto en lugar de insertar tabuladores.
        txtDescripcion.setFocusTraversalKeys(java.awt.KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS,
            java.util.Set.of(KeyStroke.getKeyStroke("TAB")));
        txtDescripcion.setFocusTraversalKeys(java.awt.KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS,
            java.util.Set.of(KeyStroke.getKeyStroke("shift TAB")));
        JScrollPane scrollDescripcion = Scroll.redondo(txtDescripcion);
        scrollDescripcion.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));

        // Categoria
        cmbCategoria.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                String texto = v instanceof CategoriaServicio c ? c.getNombreCategoria() : "Selecciona una categoría";
                return super.getListCellRendererComponent(l, texto, i, s, f);
            }
        });
        cmbCategoria.getAccessibleContext().setAccessibleName("Categoría");
        cmbVivienda.addActionListener(e -> {
            cmbVivienda.putClientProperty(FlatClientProperties.OUTLINE, null);
            errVivienda.setText(" ");
        });
        cmbCategoria.addActionListener(e -> {
            cmbCategoria.putClientProperty(FlatClientProperties.OUTLINE, null);
            errCategoria.setText(" ");
        });
        campoTitulo.alEnter(txtDescripcion::requestFocusInWindow);

        for (Etiqueta err : new Etiqueta[] {errDescripcion, errVivienda, errCategoria}) {
            err.setForeground(Tema.rojoUrgencia());
        }

        poner(p, filaVivienda);
        poner(p, cmbVivienda);
        poner(p, errVivienda);
        poner(p, avisoSinVivienda);
        poner(p, Box.createVerticalStrut(6));
        poner(p, campoTitulo);
        poner(p, Box.createVerticalStrut(10));
        poner(p, new Etiqueta("Descripción", Etiqueta.Estilo.NEGRITA));
        poner(p, Box.createVerticalStrut(4));
        poner(p, scrollDescripcion);
        poner(p, errDescripcion);
        poner(p, Box.createVerticalStrut(6));
        poner(p, new Etiqueta("Categoría", Etiqueta.Estilo.NEGRITA));
        poner(p, Box.createVerticalStrut(4));
        poner(p, cmbCategoria);
        poner(p, errCategoria);
        poner(p, Box.createVerticalStrut(6));
        poner(p, new Etiqueta("Urgencia", Etiqueta.Estilo.NEGRITA));
        poner(p, Box.createVerticalStrut(4));
        poner(p, crearTarjetasUrgencia());
        poner(p, Box.createVerticalStrut(14));
        poner(p, new Etiqueta("Fotos de la avería", Etiqueta.Estilo.NEGRITA));
        poner(p, Box.createVerticalStrut(2));
        poner(p, new Etiqueta("Formatos JPG o PNG. Recomendamos PNG, porque no pierde calidad.",
            Etiqueta.Estilo.TENUE));
        poner(p, Box.createVerticalStrut(4));
        poner(p, zonaImagenes);
        poner(p, lblContadorFotos);
        listaImagenes.setOpaque(false);
        listaImagenes.setLayout(new BoxLayout(listaImagenes, BoxLayout.Y_AXIS));
        poner(p, listaImagenes);
        poner(p, Box.createVerticalStrut(16));

        JButton btnCancelar = new JButton("Cancelar");
        btnCancelar.addActionListener(e -> cancelar());
        Formato.primario(btnPublicar);
        btnPublicar.addActionListener(e -> publicar());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setOpaque(false);
        botones.add(btnCancelar);
        botones.add(btnPublicar);
        poner(p, botones);
        seleccionarUrgencia(NivelUrgencia.NORMAL);
        actualizarAvisos();
        return p;
    }

    private static void poner(JPanel padre, java.awt.Component comp) {
        if (comp instanceof JComponent c) {
            c.setAlignmentX(LEFT_ALIGNMENT);
        }
        padre.add(comp);
    }


    private void configurarAvisoSinVivienda() {
        avisoSinVivienda.setOpaque(false);
        avisoSinVivienda.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        JLabel aviso = new Etiqueta("Aún no tienes ninguna vivienda registrada. Añade una para poder publicar.",
            Iconos.aviso(16, Tema::naranja), Etiqueta.Estilo.NORMAL);
        JButton btnAlta = new JButton("Añadir vivienda");
        btnAlta.addActionListener(e -> gestionarViviendas());
        avisoSinVivienda.add(aviso, BorderLayout.CENTER);
        avisoSinVivienda.add(btnAlta, BorderLayout.EAST);
        avisoSinVivienda.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        avisoSinVivienda.setVisible(false);
    }

    private JComponent crearTarjetasUrgencia() {
        JPanel fila = new JPanel(new GridLayout(1, 3, 10, 0));
        fila.setOpaque(false);
        fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        String[] subtitulos = {"Programable", "En menos de 24 h", "Atención inmediata"};
        NivelUrgencia[] niveles = NivelUrgencia.values();
        for (int i = 0; i < niveles.length; i++) {
            TarjetaUrgencia t = new TarjetaUrgencia(niveles[i], subtitulos[i]);
            tarjetasUrgencia.put(niveles[i], t);
            fila.add(t);
        }
        return fila;
    }

    private JComponent crearPanelTriaje() {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 10));
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        Etiqueta titulo = new Etiqueta("Triaje asistido por IA", Iconos.chispa(18, Tema::acento), Etiqueta.Estilo.NEGRITA);
        JComponent texto = new TextoAjustable("Pulsa «Verificar con IA» para obtener la categoría sugerida, una "
            + "estimación de urgencia y los repuestos asociados. Tú decides si la aceptas.", Etiqueta.Estilo.TENUE);
        Formato.primario(btnTriaje);
        btnTriaje.addActionListener(e -> verificarConIA());
        lblResultadoIA.setVerticalAlignment(JLabel.TOP);
        filaValoracionIA.setOpaque(false);
        com.localrepair.views.components.Botones.secundario(btnMeSirve);
        com.localrepair.views.components.Botones.secundario(btnNoMeSirve);
        btnMeSirve.addActionListener(e -> valorarSugerencia(true));
        btnNoMeSirve.addActionListener(e -> valorarSugerencia(false));
        filaValoracionIA.add(lblValoracionIA);
        filaValoracionIA.add(btnMeSirve);
        filaValoracionIA.add(btnNoMeSirve);
        filaValoracionIA.setVisible(false);
        for (JComponent c : new JComponent[] {titulo, texto, btnTriaje, lblResultadoIA, filaValoracionIA}) {
            c.setAlignmentX(LEFT_ALIGNMENT);
        }
        p.add(titulo);
        p.add(Box.createVerticalStrut(8));
        p.add(texto);
        p.add(Box.createVerticalStrut(12));
        p.add(btnTriaje);
        p.add(Box.createVerticalStrut(10));
        p.add(lblResultadoIA);
        p.add(filaValoracionIA);
        t.add(p, BorderLayout.CENTER);
        return t;
    }

    // ---- Datos ----

    @Override
    public void alMostrarse(Object parametro) {
        int idVivienda = cmbVivienda.getSelectedItem() instanceof Vivienda v ? v.getIdVivienda() : -1;
        int idCategoria = cmbCategoria.getSelectedItem() instanceof CategoriaServicio c ? c.getIdCategoria() : -1;
        TareaAsync.ejecutar(this, "Cargando viviendas y categorías...", () -> {
            var rViv = ctx.cliente().listarViviendas();
            if (rViv.esFallo()) {
                return Resultado.<Object[]>error(rViv.mensaje());
            }
            var rCat = ctx.cliente().listarCategorias();
            if (rCat.esFallo()) {
                return Resultado.<Object[]>error(rCat.mensaje());
            }
            return Resultado.ok(new Object[] {rViv.valor(), rCat.valor()});
        }, r -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            @SuppressWarnings("unchecked")
            List<Vivienda> viviendas = (List<Vivienda>) r.valor()[0];
            @SuppressWarnings("unchecked")
            List<CategoriaServicio> categorias = (List<CategoriaServicio>) r.valor()[1];
            cargarCombos(viviendas, categorias, idVivienda, idCategoria);
        });
    }

    private void cargarCombos(List<Vivienda> viviendas, List<CategoriaServicio> categorias, int idVivienda,
                              int idCategoria) {
        DefaultComboBoxModel<Vivienda> mv = new DefaultComboBoxModel<>();
        Vivienda elegida = null;
        for (Vivienda v : viviendas) {
            mv.addElement(v);
            if (v.getIdVivienda() == idVivienda) {
                elegida = v;
            }
        }
        cmbVivienda.setModel(mv);
        if (elegida != null) {
            cmbVivienda.setSelectedItem(elegida);
        }
        boolean hay = !viviendas.isEmpty();
        cmbVivienda.setEnabled(hay);
        avisoSinVivienda.setVisible(!hay);
        hayViviendas = hay;
        actualizarAvisos();

        DefaultComboBoxModel<Object> mc = new DefaultComboBoxModel<>();
        mc.addElement("");
        Object cat = null;
        for (CategoriaServicio c : categorias) {
            mc.addElement(c);
            if (c.getIdCategoria() == idCategoria) {
                cat = c;
            }
        }
        cmbCategoria.setModel(mc);
        cmbCategoria.setSelectedItem(cat != null ? cat : "");
        revalidate();
        repaint();
    }

    private void gestionarViviendas() {
        new DialogoViviendas(SwingUtilities.getWindowAncestor(this), ctx.cliente(), () -> { }).setVisible(true);
        alMostrarse(null);
    }

    // ---- Triaje ----

    private void verificarConIA() {
        String descripcion = txtDescripcion.getText().trim();
        if (descripcion.isEmpty()) {
            marcarDescripcion("Escribe la descripción para poder analizarla.");
            txtDescripcion.requestFocusInWindow();
            return;
        }
        btnTriaje.setEnabled(false);
        filaValoracionIA.setVisible(false);
        TareaAsync.ejecutar(this, "Analizando la avería...", () -> ctx.cliente().sugerirTriaje(descripcion), r -> {
            btnTriaje.setEnabled(true);
            TriajeResultadoDTO t = r.valor();
            if (r.esFallo() || t == null || !t.usaIA()) {
                lblResultadoIA.setText("<html><b>" + SUGERENCIA_NO_DISPONIBLE + "</b></html>");
                lblResultadoIA.setForeground(Tema.naranja());
                return;
            }
            aplicarSugerencia(t);
        });
    }

    private void aplicarSugerencia(TriajeResultadoDTO t) {
        StringBuilder sb = new StringBuilder("<html><b>Sugerencia del asistente</b><br>");
        boolean categoriaAplicada = false;
        for (int i = 0; i < cmbCategoria.getItemCount(); i++) {
            if (cmbCategoria.getItemAt(i) instanceof CategoriaServicio c
                && Formato.normalizar(c.getNombreCategoria()).equals(Formato.normalizar(t.categoria()))) {
                cmbCategoria.setSelectedIndex(i);
                categoriaAplicada = true;
            }
        }
        sb.append("Categoría: ").append(Formato.escapar(t.categoria() == null ? "-" : t.categoria()));
        if (!categoriaAplicada) {
            sb.append(" (elígela en la lista)");
        }
        if (t.urgencia() != null) {
            seleccionarUrgencia(t.urgencia());
            sb.append("<br>Urgencia: ").append(InsigniaUrgencia.texto(t.urgencia()));
        }
        if (t.repuestos() != null && !t.repuestos().isEmpty()) {
            sb.append("<br>Repuestos orientativos: ").append(Formato.escapar(String.join(", ", t.repuestos())));
        }
        sb.append("<br><i>Puedes cambiar la categoría y la urgencia antes de publicar.</i></html>");
        lblResultadoIA.setText(sb.toString());
        lblResultadoIA.setForeground(Tema.texto());
        lblValoracionIA.setText("¿Te sirvió la sugerencia?");
        btnMeSirve.setVisible(true);
        btnNoMeSirve.setVisible(true);
        filaValoracionIA.setVisible(true);
    }

    // Guarda la decisión en segundo plano. Si falla no se molesta al cliente: la sugerencia ya está aplicada.
    private void valorarSugerencia(boolean aceptada) {
        btnMeSirve.setVisible(false);
        btnNoMeSirve.setVisible(false);
        lblValoracionIA.setText("Gracias, lo tendremos en cuenta.");
        TareaAsync.ejecutarSilencioso(() -> ctx.cliente().valorarSugerenciaTriaje(aceptada), r -> { });
    }

    // ---- Publicar ----

    private void publicar() {
        limpiarErrores();
        SolicitudAveria s = new SolicitudAveria();
        if (cmbVivienda.getSelectedItem() instanceof Vivienda v) {
            s.setIdVivienda(v.getIdVivienda());
        }
        if (cmbCategoria.getSelectedItem() instanceof CategoriaServicio c) {
            s.setIdCategoria(c.getIdCategoria());
        }
        s.setTitulo(campoTitulo.getTexto().trim());
        s.setDescripcion(txtDescripcion.getText().trim());
        s.setUrgencia(urgencia);
        List<Path> adjuntos = new ArrayList<>(imagenes);
        boolean sinVivienda = s.getIdVivienda() == 0;
        boolean sinCategoria = s.getIdCategoria() == 0;
        if (sinVivienda || sinCategoria) {
            if (sinVivienda) {
                marcarCombo(cmbVivienda, errVivienda, "Selecciona una vivienda.");
            }
            if (sinCategoria) {
                marcarCombo(cmbCategoria, errCategoria, "Selecciona una categoría (o usa Verificar con IA).");
            }
            if (s.getTitulo().isEmpty()) {
                campoTitulo.marcarError("El título es obligatorio");
            }
            if (s.getDescripcion().isEmpty()) {
                marcarDescripcion("La descripción es obligatoria");
            }
            Dialogos.aviso(this, "Revisa los campos marcados en rojo antes de publicar.");
            return;
        }
        publicando = true;
        btnPublicar.setEnabled(false);
        TareaAsync.ejecutar(this, "Publicando la avería...", () -> ctx.cliente().registrarSolicitud(s, adjuntos), r -> {
            publicando = false;
            actualizarAvisos();
            if (r.esFallo()) {
                marcarCampos(r.camposInvalidos());
                Dialogos.error(this, r.mensaje());
                return;
            }
            Dialogos.exito(this, "Tu avería se ha publicado. Los profesionales de tu zona ya pueden enviarte "
                + "presupuestos.");
            reiniciar();
            nav.irA("dashboard");
        });
    }

    private void marcarCampos(List<String> campos) {
        for (String campo : campos) {
            String c = Formato.normalizar(campo);
            if (c.contains("titulo")) {
                campoTitulo.marcarError("Revisa el título");
            } else if (c.contains("descripcion")) {
                marcarDescripcion("Revisa la descripción");
            } else if (c.contains("vivienda")) {
                marcarCombo(cmbVivienda, errVivienda, "Revisa la vivienda");
            } else if (c.contains("categoria")) {
                marcarCombo(cmbCategoria, errCategoria, "Revisa la categoría");
            } else if (c.contains("fotos")) {
                zonaImagenes.setError(true);
            }
        }
    }

    private void marcarDescripcion(String mensaje) {
        txtDescripcion.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
        errDescripcion.setText(mensaje);
    }

    private void marcarCombo(JComboBox<?> combo, Etiqueta error, String mensaje) {
        combo.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
        error.setText(mensaje);
    }

    private void limpiarErrores() {
        campoTitulo.limpiar();
        txtDescripcion.putClientProperty(FlatClientProperties.OUTLINE, null);
        errDescripcion.setText(" ");
        zonaImagenes.setError(false);
        for (JComboBox<?> c : List.of(cmbVivienda, cmbCategoria)) {
            c.putClientProperty(FlatClientProperties.OUTLINE, null);
        }
        errVivienda.setText(" ");
        errCategoria.setText(" ");
    }

    private int contarFotos() {
        return (int) imagenes.stream().filter(FileManager::esFoto).count();
    }

    // Habilita "Publicar" solo con vivienda, descripción y el mínimo de fotos.
    // Marca en rojo lo que falta en cuanto el usuario empieza a rellenar el formulario.
    private void actualizarAvisos() {
        int fotos = contarFotos();
        boolean faltaDescripcion = txtDescripcion.getText().isBlank();
        boolean faltanFotos = fotos < MIN_FOTOS;
        boolean marcar = hayContenido();

        lblContadorFotos.setText(Math.min(fotos, MIN_FOTOS) + " de " + MIN_FOTOS + " fotos mínimas"
            + (faltanFotos ? ". Los PDF no cuentan como foto." : ""));
        lblContadorFotos.setForeground(faltanFotos ? Tema.rojoUrgencia() : Tema.verde());
        zonaImagenes.setError(marcar && faltanFotos);

        if (marcar && faltaDescripcion) {
            marcarDescripcion("La descripción es obligatoria");
        } else {
            txtDescripcion.putClientProperty(FlatClientProperties.OUTLINE, null);
            errDescripcion.setText(" ");
        }
        btnPublicar.setEnabled(!publicando && hayViviendas && !faltaDescripcion && !faltanFotos);
        btnPublicar.setToolTipText(btnPublicar.isEnabled() ? null
            : "Completa la descripción y sube al menos " + MIN_FOTOS + " fotos JPG o PNG.");
    }

    private boolean hayContenido() {
        return !campoTitulo.getTexto().isBlank() || !txtDescripcion.getText().isBlank() || !imagenes.isEmpty();
    }

    private void cancelar() {
        if (hayContenido() && !Dialogos.confirmar(this, "Descartar avería",
            "Has escrito datos que no se han publicado. ¿Descartarlos?")) {
            return;
        }
        reiniciar();
        nav.irA("dashboard");
    }

    private void reiniciar() {
        limpiarErrores();
        campoTitulo.setTexto("");
        txtDescripcion.setText("");
        imagenes.clear();
        refrescarImagenes();
        seleccionarUrgencia(NivelUrgencia.NORMAL);
        lblResultadoIA.setText("");
        filaValoracionIA.setVisible(false);
        cmbCategoria.setSelectedIndex(0);
    }

    // ---- Urgencia ----

    private void seleccionarUrgencia(NivelUrgencia nivel) {
        urgencia = nivel;
        tarjetasUrgencia.forEach((n, t) -> t.setSeleccionada(n == nivel));
    }

    // ---- Imagenes ----

    private void agregarArchivos(List<File> archivos) {
        for (File f : archivos) {
            if (imagenes.size() >= MAX_IMAGENES) {
                Dialogos.aviso(this, "Puedes adjuntar como máximo " + MAX_IMAGENES + " imágenes.");
                break;
            }
            Path p = f.toPath();
            if (!imagenes.contains(p)) {
                imagenes.add(p);
            }
        }
        refrescarImagenes();
    }

    private void elegirArchivos() {
        JFileChooser selector = new JFileChooser();
        selector.setMultiSelectionEnabled(true);
        selector.setDialogTitle("Selecciona fotos (máx. " + MAX_IMAGENES + ", 10 MB cada una)");
        selector.setFileFilter(new FileNameExtensionFilter("Fotos (PNG, JPG)", "png", "jpg", "jpeg"));
        selector.addChoosableFileFilter(new FileNameExtensionFilter("Documentos PDF (no cuentan como foto)", "pdf"));
        if (selector.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            agregarArchivos(List.of(selector.getSelectedFiles()));
        }
    }

    private void refrescarImagenes() {
        listaImagenes.removeAll();
        for (Path p : imagenes) {
            JPanel fila = new JPanel(new BorderLayout());
            fila.setOpaque(false);
            fila.add(new Etiqueta(p.getFileName().toString(), Iconos.documento(16, Tema::textoTenue),
                Etiqueta.Estilo.NORMAL), BorderLayout.CENTER);
            JButton quitar = new JButton("Quitar", Iconos.cerrar(12, Tema::textoTenue));
            quitar.putClientProperty("JButton.buttonType", "borderless");
            quitar.addActionListener(e -> {
                imagenes.remove(p);
                refrescarImagenes();
            });
            fila.add(quitar, BorderLayout.EAST);
            fila.setAlignmentX(LEFT_ALIGNMENT);
            fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
            listaImagenes.add(fila);
        }
        listaImagenes.revalidate();
        listaImagenes.repaint();
        actualizarAvisos();
    }

    /** Zona punteada para elegir archivos con clic o arrastrando. */
    private final class ZonaImagenes extends JPanel {
        private boolean error;

        void setError(boolean error) {
            this.error = error;
            repaint();
        }

        ZonaImagenes() {
            setOpaque(false);
            setLayout(new BorderLayout());
            setFocusable(true);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
            setPreferredSize(new Dimension(200, 96));
            getAccessibleContext().setAccessibleName("Zona para adjuntar imágenes");
            JPanel centro = new JPanel();
            centro.setOpaque(false);
            centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));
            JLabel icono = new JLabel(Iconos.camara(26, Tema::textoTenue));
            Etiqueta l1 = new Etiqueta("Arrastra fotos aquí o haz clic para seleccionar", Etiqueta.Estilo.NEGRITA);
            Etiqueta l2 = new Etiqueta("Mínimo " + MIN_FOTOS + " fotos PNG o JPG · máx. " + MAX_IMAGENES
                + " archivos de 10 MB",
                Etiqueta.Estilo.PEQUENA);
            for (JComponent c : new JComponent[] {icono, l1, l2}) {
                c.setAlignmentX(CENTER_ALIGNMENT);
                centro.add(c);
            }
            JPanel envoltorio = new JPanel(new java.awt.GridBagLayout());
            envoltorio.setOpaque(false);
            envoltorio.add(centro);
            add(envoltorio, BorderLayout.CENTER);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    elegirArchivos();
                }
            });
            envoltorio.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    elegirArchivos();
                }
            });
            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) {
                        elegirArchivos();
                    }
                }
            });
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            setTransferHandler(new TransferHandler() {
                @Override
                public boolean canImport(TransferSupport soporte) {
                    return soporte.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
                }

                @Override
                @SuppressWarnings("unchecked")
                public boolean importData(TransferSupport soporte) {
                    try {
                        agregarArchivos((List<File>) soporte.getTransferable()
                            .getTransferData(DataFlavor.javaFileListFlavor));
                        return true;
                    } catch (java.awt.datatransfer.UnsupportedFlavorException | java.io.IOException e) {
                        return false;
                    }
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Tema.conAlfa(Tema.textoTenue(), 20));
            g.fill(new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, Tema.RADIO, Tema.RADIO));
            g.setColor(error ? Tema.rojoUrgencia() : isFocusOwner() ? Tema.acento() : Tema.textoTenue());
            g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f,
                new float[] {5f, 4f}, 0f));
            g.draw(new RoundRectangle2D.Double(1, 1, getWidth() - 3, getHeight() - 3, Tema.RADIO, Tema.RADIO));
            g.dispose();
        }
    }

    /** Tarjeta seleccionable de urgencia: nombre, descripcion corta, color y marca de seleccion. */
    private final class TarjetaUrgencia extends JPanel {
        private final NivelUrgencia nivel;
        private boolean seleccionada;

        TarjetaUrgencia(NivelUrgencia nivel, String subtitulo) {
            this.nivel = nivel;
            setOpaque(false);
            setFocusable(true);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            Etiqueta nombre = new Etiqueta(TextosEnum.urgencia(nivel), Etiqueta.Estilo.NEGRITA);
            nombre.setFont(nombre.getFont().deriveFont(java.awt.Font.BOLD));
            nombre.setForeground(Tema.texto());
            Etiqueta sub = new Etiqueta(subtitulo, Etiqueta.Estilo.PEQUENA);
            nombre.setAlignmentX(LEFT_ALIGNMENT);
            sub.setAlignmentX(LEFT_ALIGNMENT);
            add(nombre);
            add(sub);
            getAccessibleContext().setAccessibleName("Urgencia " + TextosEnum.urgencia(nivel) + ": " + subtitulo);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    requestFocusInWindow();
                    seleccionarUrgencia(nivel);
                }
            });
            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    if (e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) {
                        seleccionarUrgencia(nivel);
                    }
                }
            });
            addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusGained(java.awt.event.FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(java.awt.event.FocusEvent e) {
                    repaint();
                }
            });
        }

        void setSeleccionada(boolean s) {
            this.seleccionada = s;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            java.awt.Color color = InsigniaUrgencia.colorActual(nivel);
            g.setColor(seleccionada ? Tema.conAlfa(color, 30) : Tema.conAlfa(Tema.textoTenue(), 14));
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, Tema.RADIO, Tema.RADIO));
            g.setColor(seleccionada ? color : Tema.borde());
            g.setStroke(new BasicStroke(seleccionada || isFocusOwner() ? 2f : 1f));
            g.draw(new RoundRectangle2D.Double(1, 1, getWidth() - 3, getHeight() - 3, Tema.RADIO, Tema.RADIO));
            if (seleccionada) {
                Iconos.check(14, () -> color).paintIcon(this, g, getWidth() - 22, 8);
            }
            g.dispose();
        }
    }

    /** DocumentListener de una sola accion. */
    private static final class SimpleDocListener implements javax.swing.event.DocumentListener {
        private final Runnable accion;

        SimpleDocListener(Runnable accion) {
            this.accion = accion;
        }

        @Override
        public void insertUpdate(javax.swing.event.DocumentEvent e) {
            accion.run();
        }

        @Override
        public void removeUpdate(javax.swing.event.DocumentEvent e) {
            accion.run();
        }

        @Override
        public void changedUpdate(javax.swing.event.DocumentEvent e) {
            accion.run();
        }
    }
}
