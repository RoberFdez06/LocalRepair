package com.localrepair.views.profesional;

import com.localrepair.views.components.TextosEnum;
import com.localrepair.controllers.ProfesionalController;
import com.localrepair.controllers.Resultado;
import com.localrepair.dto.FiltroMarketplaceDTO;
import com.localrepair.dto.ResumenMarketplaceDTO;
import com.localrepair.enums.EstadoValidacion;
import com.localrepair.enums.NivelUrgencia;
import com.localrepair.models.AcreditacionProfesional;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Profesional;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.Navegador;
import com.localrepair.views.PanelNavegable;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.GaleriaFotos;
import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.InsigniaUrgencia;
import com.localrepair.views.components.TablaFiltrable;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tarjeta;
import com.localrepair.views.components.Tema;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;

/** V-08. Tablero de averias abiertas con filtros y panel de detalle. Solo habla con ProfesionalController. */
public class PanelMarketplace extends PanelNavegable {
    private static final String CARTA_TABLA = "tabla";
    private static final String AVISO = "aviso";

    /** Celda de la columna AVERIA: titulo y una linea secundaria. toString sirve para el filtro de texto. */
    private record CeldaAveria(String titulo, String detalle) {
        @Override
        public String toString() {
            return titulo + " " + detalle;
        }
    }

    private record Datos(List<CategoriaServicio> categorias, Set<Integer> acreditadas,
                         List<ResumenMarketplaceDTO> averias, Integer radioKm) {
    }

    // Espera tras la última tecla antes de buscar por zona.
    private static final int ESPERA_ZONA_MS = 400;

    private final ProfesionalController controlador;
    private final Navegador navegador;

    private final Etiqueta lblSubtitulo = Etiqueta.tenue(" ");
    private final JTextField txtZona = new JTextField();
    private final JPanel listaCategorias = new JPanel();
    private final Map<String, JCheckBox> casillasUrgencia = new LinkedHashMap<>();
    private final Map<String, JCheckBox> casillasCategoria = new LinkedHashMap<>();
    private final TablaFiltrable tabla = new TablaFiltrable("ID", "AVERÍA", "ZONA", "URGENCIA");
    private final CardLayout cartas = new CardLayout();
    private final JPanel centro = new JPanel(cartas);
    private final Etiqueta lblAviso = new Etiqueta("", Etiqueta.Estilo.NORMAL);

    // Detalle de la solicitud seleccionada
    private final JPanel detalle = new JPanel(new BorderLayout(0, 12));
    private final Etiqueta lblDetalleVacio = Etiqueta.tenue("Selecciona una avería para ver su detalle.");
    private final Etiqueta lblCodigoDetalle = Etiqueta.codigo("");
    private final JPanel filaInsignia = new JPanel(new BorderLayout());
    private final Etiqueta lblTituloDetalle = new Etiqueta("", Etiqueta.Estilo.NEGRITA);
    private final Etiqueta lblZonaDetalle = Etiqueta.tenue("");
    private final JLabel lblDescripcion = new JLabel();
    private boolean puedeOfertar = true;
    private boolean fueraDeZona;
    private static final String MENSAJE_FUERA_DE_ZONA = "Esta avería no está en tu zona de cobertura";
    private final CajaAviso cajaAcreditacion = new CajaAviso(() -> puedeOfertar ? Tema.verde() : Tema.naranja());
    private final GaleriaFotos fotos;
    private final JButton btnDetalle = AyudaVista.boton("Ver Detalle", false);
    private final JButton btnOfertar = AyudaVista.boton("Ofertar", true);

    private final CajaAviso avisoSinAcreditar = new CajaAviso(Tema::naranja);
    private final Etiqueta lblZonaAyuda = Etiqueta.tenue(" ");
    private final Timer esperaZona = new Timer(ESPERA_ZONA_MS, e -> recargar(false));
    private int numeroCarga;
    private boolean tableroDisponible;

    private List<CategoriaServicio> categorias = new ArrayList<>();
    private Set<Integer> acreditadas = new HashSet<>();
    private List<ResumenMarketplaceDTO> todas = new ArrayList<>();
    private final Map<Integer, ResumenMarketplaceDTO> porId = new HashMap<>();
    private SolicitudAveria solicitudActual;
    private int idSeleccionada = -1;

    public PanelMarketplace(ContextoApp contexto, Navegador navegador) {
        this.controlador = contexto.profesional();
        this.navegador = navegador;
        this.fotos = new GaleriaFotos(controlador::fotosDe, 78);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(24, 28, 20, 28));

        Etiqueta titulo = Etiqueta.titulo("Tablero de averías");
        add(AyudaVista.cabecera(titulo, lblSubtitulo, null), BorderLayout.NORTH);

        JPanel cuerpo = new JPanel(new BorderLayout(16, 0));
        cuerpo.setOpaque(false);
        cuerpo.add(crearFiltros(), BorderLayout.WEST);
        JPanel columnaCentral = new JPanel(new BorderLayout(0, 12));
        columnaCentral.setOpaque(false);
        columnaCentral.add(crearAvisoSinAcreditar(), BorderLayout.NORTH);
        columnaCentral.add(crearCentro(), BorderLayout.CENTER);
        cuerpo.add(columnaCentral, BorderLayout.CENTER);
        cuerpo.add(crearDetalle(), BorderLayout.EAST);
        add(cuerpo, BorderLayout.CENTER);
        mostrarDetalle(null);
    }

    // ---- Construccion ----

    private Tarjeta crearFiltros() {
        Tarjeta t = new Tarjeta();
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.setPreferredSize(new Dimension(250, 10));
        Etiqueta tit = new Etiqueta("Filtros", Iconos.filtro(16, Tema::textoTenue), Etiqueta.Estilo.NEGRITA);
        izquierda(t, tit, 12);

        izquierda(t, new Etiqueta("Zona / C.P.", Etiqueta.Estilo.NEGRITA), 4);
        txtZona.putClientProperty("JTextField.placeholderText", "41749");
        txtZona.getAccessibleContext().setAccessibleName("Zona o código postal");
        txtZona.setMaximumSize(new Dimension(Integer.MAX_VALUE, txtZona.getPreferredSize().height + 6));
        txtZona.addActionListener(e -> recargar(true));
        esperaZona.setRepeats(false);
        txtZona.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                esperaZona.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                esperaZona.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                esperaZona.restart();
            }
        });
        izquierda(t, txtZona, 10);
        ponerAyudaZona(null);
        izquierda(t, lblZonaAyuda, 14);

        izquierda(t, new Etiqueta("Categoría", Etiqueta.Estilo.NEGRITA), 4);
        listaCategorias.setOpaque(false);
        listaCategorias.setLayout(new BoxLayout(listaCategorias, BoxLayout.Y_AXIS));
        izquierda(t, listaCategorias, 14);

        izquierda(t, new Etiqueta("Nivel de urgencia", Etiqueta.Estilo.NEGRITA), 4);
        for (NivelUrgencia n : new NivelUrgencia[] {NivelUrgencia.EMERGENCIA, NivelUrgencia.URGENTE_24H,
            NivelUrgencia.NORMAL}) {
            JCheckBox c = new JCheckBox(TextosEnum.urgencia(n));
            c.setOpaque(false);
            c.addActionListener(e -> pintarTabla());
            casillasUrgencia.put(n.name(), c);
            izquierda(t, c, 0);
        }
        t.add(Box.createVerticalGlue());
        t.add(AyudaVista.espacio(10));
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        botones.setOpaque(false);
        JButton limpiar = AyudaVista.boton("Limpiar", false);
        limpiar.addActionListener(e -> limpiarFiltros());
        botones.add(limpiar);
        botones.setMaximumSize(new Dimension(Integer.MAX_VALUE, limpiar.getPreferredSize().height + 4));
        izquierda(t, botones, 0);
        return t;
    }

    // El servicio filtra la zona por código postal; el radio del perfil todavía no calcula distancias.
    private void ponerAyudaZona(Integer radioKm) {
        String texto = "Si lo dejas vacío, se usan los 3 primeros dígitos de tu código postal.";
        if (radioKm != null && radioKm > 0) {
            texto += " Tu radio de " + radioKm + " km todavía no filtra por distancia.";
        }
        lblZonaAyuda.setText(AyudaVista.html(texto, 200));
    }

    private CajaAviso crearAvisoSinAcreditar() {
        avisoSinAcreditar.poner(Iconos.candado(20, Tema::naranja), "No puedes ofertar en estas averías",
            AyudaVista.html("Te falta la acreditación validada en sus categorías. Pídela en Mi perfil y podrás "
                + "ofertar cuando un administrador la apruebe.", 300));
        JButton pedir = AyudaVista.boton("Pedir acreditación", true);
        pedir.addActionListener(e -> navegador.irA("perfil"));
        JPanel pie = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pie.setOpaque(false);
        pie.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        pie.add(pedir);
        avisoSinAcreditar.add(pie, BorderLayout.SOUTH);
        avisoSinAcreditar.setVisible(false);
        return avisoSinAcreditar;
    }

    private static void izquierda(JPanel panel, JComponent c, int separacionDespues) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(c);
        if (separacionDespues > 0) {
            panel.add(AyudaVista.espacio(separacionDespues));
        }
    }

    private JPanel crearCentro() {
        tabla.ocultarFiltro();
        tabla.getTabla().setRowHeight(58);
        tabla.setAnchoColumna(0, 55);
        tabla.setAnchoColumna(1, 200);
        tabla.setAnchoColumna(2, 100);
        tabla.setAnchoColumna(3, 150);
        tabla.getTabla().getColumnModel().getColumn(3).setMinWidth(150);
        DefaultTableCellRenderer idRenderer = new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object valor) {
                setText("#" + valor);
            }
        };
        idRenderer.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        tabla.setRenderer(0, idRenderer);
        DefaultTableCellRenderer averia = new DefaultTableCellRenderer() {
            @Override
            protected void setValue(Object valor) {
                if (valor instanceof CeldaAveria c) {
                    setText("<html><b>" + AyudaVista.escapar(c.titulo()) + "</b><br>"
                        + AyudaVista.escapar(c.detalle()) + "</html>");
                } else {
                    super.setValue(valor);
                }
            }
        };
        averia.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        tabla.setRenderer(1, averia);
        tabla.setRenderer(3, InsigniaUrgencia.renderer());
        tabla.setAlSeleccionar(fila -> seleccionar(fila == null ? -1 : (Integer) fila[0]));
        tabla.setAlDobleClic(fila -> ofertar());

        Tarjeta caja = new Tarjeta(new BorderLayout(14, 0));
        caja.add(new JLabel(Iconos.aviso(36, Tema::naranja)), BorderLayout.WEST);
        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        izquierda(textos, new Etiqueta("No puedes ver el tablero ahora", Etiqueta.Estilo.NEGRITA), 4);
        izquierda(textos, lblAviso, 10);
        JButton reintentar = AyudaVista.boton("Reintentar", false);
        reintentar.addActionListener(e -> recargar(true));
        izquierda(textos, reintentar, 0);
        caja.add(textos, BorderLayout.CENTER);
        JPanel avisoPanel = new JPanel(new BorderLayout());
        avisoPanel.setOpaque(false);
        avisoPanel.add(caja, BorderLayout.NORTH);

        centro.setOpaque(false);
        centro.add(tabla, CARTA_TABLA);
        centro.add(avisoPanel, AVISO);
        return centro;
    }

    private Tarjeta crearDetalle() {
        Tarjeta t = new Tarjeta(new BorderLayout());
        t.setPreferredSize(new Dimension(290, 10));

        JPanel contenido = new JPanel();
        contenido.setOpaque(false);
        contenido.setLayout(new BoxLayout(contenido, BoxLayout.Y_AXIS));
        filaInsignia.setOpaque(false);
        filaInsignia.add(lblCodigoDetalle, BorderLayout.WEST);
        lblDescripcion.setVerticalAlignment(JLabel.TOP);
        izquierda(contenido, filaInsignia, 8);
        izquierda(contenido, lblTituloDetalle, 4);
        izquierda(contenido, lblZonaDetalle, 10);
        izquierda(contenido, lblDescripcion, 10);
        izquierda(contenido, Etiqueta.tenue("Fotos de la avería"), 4);
        izquierda(contenido, fotos, 0);

        JPanel botones = new JPanel();
        botones.setOpaque(false);
        botones.setLayout(new BoxLayout(botones, BoxLayout.Y_AXIS));
        for (JButton b : new JButton[] {btnOfertar, btnDetalle}) {
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, b.getPreferredSize().height + 6));
        }
        // El motivo va pegado al botón para que se vea aunque la descripción sea larga.
        izquierda(botones, cajaAcreditacion, 10);
        izquierda(botones, btnOfertar, 8);
        izquierda(botones, btnDetalle, 0);
        btnOfertar.addActionListener(e -> ofertar());
        btnDetalle.addActionListener(e -> verDetalle());

        detalle.setOpaque(false);
        detalle.add(contenido, BorderLayout.NORTH);
        detalle.add(botones, BorderLayout.SOUTH);
        t.add(lblDetalleVacio, BorderLayout.NORTH);
        t.add(detalle, BorderLayout.CENTER);
        return t;
    }

    // ---- Datos ----

    @Override
    public void alMostrarse(Object parametro) {
        recargar(true);
    }

    // Sin diálogo cuando se busca al escribir la zona: el modal quitaría el foco del campo.
    private void recargar(boolean conDialogo) {
        esperaZona.stop();
        int numero = ++numeroCarga;
        String cp = txtZona.getText().trim();
        FiltroMarketplaceDTO filtro = new FiltroMarketplaceDTO(null, null, cp.isEmpty() ? null : cp, null);
        Supplier<Resultado<Datos>> tarea = () -> {
            Resultado<List<ResumenMarketplaceDTO>> averias = controlador.listarMarketplace(filtro);
            if (averias.esFallo()) {
                return Resultado.<Datos>error(averias.mensaje());
            }
            List<CategoriaServicio> cats = controlador.listarCategorias().valor();
            List<AcreditacionProfesional> acs = controlador.misAcreditaciones().valor();
            Set<Integer> validadas = new HashSet<>();
            if (acs != null) {
                for (AcreditacionProfesional a : acs) {
                    if (a.getEstadoValidacion() == EstadoValidacion.VALIDADO) {
                        validadas.add(a.getIdCategoria());
                    }
                }
            }
            Integer radio = controlador.obtenerPerfilProfesional().valor() instanceof Profesional p
                ? p.getRadioCoberturaKm() : null;
            return Resultado.ok(new Datos(cats == null ? List.of() : cats, validadas, averias.valor(), radio));
        };
        Consumer<Resultado<Datos>> alTerminar = r -> {
            // Si mientras tanto se ha lanzado otra búsqueda, esta respuesta ya no vale.
            if (numero == numeroCarga) {
                mostrarResultado(r);
            }
        };
        if (conDialogo) {
            TareaAsync.ejecutar(this, "Cargando averías...", tarea, alTerminar);
        } else {
            lblSubtitulo.setText("Cargando averías...");
            TareaAsync.ejecutarSilencioso(tarea, alTerminar);
        }
    }

    private void mostrarResultado(Resultado<Datos> r) {
        tableroDisponible = !r.esFallo();
        if (r.esFallo()) {
            // Cuenta congelada o bloqueada (RN-04) u otro error: se avisa en lugar de la tabla y no queda
            // ninguna avería seleccionable.
            todas = new ArrayList<>();
            porId.clear();
            tabla.limpiar();
            avisoSinAcreditar.setVisible(false);
            lblAviso.setText(AyudaVista.html(r.mensaje(), 360));
            lblSubtitulo.setText("Tablero no disponible");
            cartas.show(centro, AVISO);
            mostrarDetalle(null);
            return;
        }
        categorias = new ArrayList<>(r.valor().categorias());
        acreditadas = r.valor().acreditadas();
        todas = new ArrayList<>(r.valor().averias());
        porId.clear();
        todas.forEach(a -> porId.put(a.idSolicitud(), a));
        ponerAyudaZona(r.valor().radioKm());
        reconstruirCategorias();
        cartas.show(centro, CARTA_TABLA);
        pintarTabla();
    }

    private void reconstruirCategorias() {
        Set<String> marcadas = new HashSet<>();
        casillasCategoria.forEach((n, c) -> {
            if (c.isSelected()) {
                marcadas.add(n);
            }
        });
        listaCategorias.removeAll();
        casillasCategoria.clear();
        for (CategoriaServicio c : categorias) {
            JPanel fila = new JPanel(new BorderLayout());
            fila.setOpaque(false);
            fila.setAlignmentX(Component.LEFT_ALIGNMENT);
            JCheckBox box = new JCheckBox(c.getNombreCategoria(), marcadas.contains(c.getNombreCategoria()));
            box.setOpaque(false);
            box.addActionListener(e -> pintarTabla());
            casillasCategoria.put(c.getNombreCategoria(), box);
            fila.add(box, BorderLayout.CENTER);
            boolean ok = estaAcreditado(c);
            Etiqueta estado = ok
                ? new Etiqueta("", Iconos.checkCirculo(14, Tema::verde), Etiqueta.Estilo.PEQUENA)
                : new Etiqueta("No acreditado", Iconos.candado(14, Tema::naranja), Etiqueta.Estilo.PEQUENA);
            estado.setToolTipText(ok ? "Acreditado" : "No acreditado: no podrás ofertar en esta categoría");
            fila.add(estado, BorderLayout.EAST);
            fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, fila.getPreferredSize().height));
            listaCategorias.add(fila);
        }
        listaCategorias.revalidate();
        listaCategorias.repaint();
    }

    private boolean estaAcreditado(CategoriaServicio c) {
        return !c.isRequiereLicencia() || acreditadas.contains(c.getIdCategoria());
    }

    private void pintarTabla() {
        if (!tableroDisponible) {
            return;
        }
        Set<String> cats = new HashSet<>();
        casillasCategoria.forEach((n, c) -> {
            if (c.isSelected()) {
                cats.add(n);
            }
        });
        Set<String> urgs = new HashSet<>();
        casillasUrgencia.forEach((n, c) -> {
            if (c.isSelected()) {
                urgs.add(n);
            }
        });
        // Orden: urgencia mas alta primero y, a igual urgencia, la mas reciente.
        Comparator<ResumenMarketplaceDTO> orden = Comparator
            .comparingInt((ResumenMarketplaceDTO a) -> a.urgencia() == null ? -1 : a.urgencia().ordinal())
            .reversed()
            .thenComparing(ResumenMarketplaceDTO::fechaCreacion, Comparator.nullsLast(Comparator.reverseOrder()));
        List<ResumenMarketplaceDTO> visibles = todas.stream()
            .filter(a -> cats.isEmpty() || cats.contains(a.nombreCategoria()))
            .filter(a -> urgs.isEmpty() || (a.urgencia() != null && urgs.contains(a.urgencia().name())))
            .sorted(orden)
            .toList();
        List<Object[]> filas = new ArrayList<>();
        for (ResumenMarketplaceDTO a : visibles) {
            filas.add(new Object[] {a.idSolicitud(),
                new CeldaAveria(a.titulo(), a.nombreCategoria() + " · " + AyudaVista.hace(a.fechaCreacion())),
                a.poblacion(), a.urgencia()});
        }
        tabla.setFilas(filas);
        avisoSinAcreditar.setVisible(!visibles.isEmpty()
            && visibles.stream().noneMatch(ResumenMarketplaceDTO::acreditado));
        lblSubtitulo.setText(visibles.size() + " solicitudes abiertas en tu zona de cobertura");
        mostrarDetalle(null);
        if (!filas.isEmpty()) {
            tabla.getTabla().setRowSelectionInterval(0, 0);
        }
    }

    private void limpiarFiltros() {
        txtZona.setText("");
        casillasUrgencia.values().forEach(c -> c.setSelected(false));
        casillasCategoria.values().forEach(c -> c.setSelected(false));
        recargar(true);
    }

    // ---- Detalle ----

    private void seleccionar(int id) {
        if (id < 0 || !porId.containsKey(id)) {
            mostrarDetalle(null);
            return;
        }
        idSeleccionada = id;
        mostrarDetalle(porId.get(id));
        fotos.cargar(id);
        // El técnico puede escribir otro código postal y ver averías de fuera de su zona: el servicio dice si
        // esta cae dentro y, si no, no se deja ofertar.
        TareaAsync.ejecutarSilencioso(() -> controlador.estaEnMiZona(id), res -> {
            if (idSeleccionada == id && res.ok() && !res.valor()) {
                fueraDeZona = true;
                btnOfertar.setEnabled(false);
                btnOfertar.setToolTipText(MENSAJE_FUERA_DE_ZONA);
                cajaAcreditacion.poner(Iconos.candado(20, Tema::naranja), textoCaja("No puedes ofertar"),
                    textoCaja(MENSAJE_FUERA_DE_ZONA));
            }
        });
        TareaAsync.ejecutarSilencioso(() -> controlador.obtenerSolicitud(id), res -> {
            if (idSeleccionada != id) {
                return;
            }
            if (res.ok()) {
                solicitudActual = res.valor();
                lblDescripcion.setText(textoAjustado(solicitudActual.getDescripcion()));
            } else {
                solicitudActual = null;
                lblDescripcion.setText(textoAjustado(res.mensaje()));
            }
        });
    }

    private void mostrarDetalle(ResumenMarketplaceDTO r) {
        boolean hay = r != null;
        lblDetalleVacio.setVisible(!hay);
        detalle.setVisible(hay);
        if (!hay) {
            idSeleccionada = -1;
            solicitudActual = null;
            if (fotos != null) {
                fotos.limpiar();
            }
            return;
        }
        lblCodigoDetalle.setText("Solicitud #" + r.idSolicitud());
        for (Component c : filaInsignia.getComponents()) {
            if (c instanceof InsigniaUrgencia) {
                filaInsignia.remove(c);
            }
        }
        filaInsignia.add(new InsigniaUrgencia(r.urgencia()), BorderLayout.EAST);
        lblTituloDetalle.setText(textoAjustado(r.titulo()));
        lblZonaDetalle.setIcon(Iconos.ubicacion(14, Tema::textoTenue));
        lblZonaDetalle.setText(r.poblacion() + " · " + r.nombreCategoria());
        lblDescripcion.setText(textoAjustado("Cargando descripción..."));
        // RN-01: la acreditación llega calculada en cada fila del marketplace.
        puedeOfertar = r.acreditado();
        fueraDeZona = false;
        btnOfertar.setToolTipText(null);
        btnOfertar.setEnabled(puedeOfertar);
        if (puedeOfertar) {
            cajaAcreditacion.poner(Iconos.checkCirculo(20, Tema::verde),
                textoCaja("Acreditado en " + r.nombreCategoria()), null);
        } else {
            cajaAcreditacion.poner(Iconos.candado(20, Tema::naranja), textoCaja("No puedes ofertar"),
                textoCaja("Te falta la acreditación validada en " + r.nombreCategoria()
                    + ". Pídela en Mi perfil."));
        }
        filaInsignia.revalidate();
        detalle.revalidate();
        detalle.repaint();
    }

    private static String textoAjustado(String texto) {
        return AyudaVista.html(texto, 230);
    }

    private static String textoCaja(String texto) {
        return AyudaVista.html(texto, 160);
    }

    // También llega aquí el doble clic en la tabla, así que se vuelve a mirar la acreditación.
    private void ofertar() {
        ResumenMarketplaceDTO r = porId.get(idSeleccionada);
        if (r != null && r.acreditado() && !fueraDeZona) {
            navegador.irA("emitir", idSeleccionada);
        }
    }

    private void verDetalle() {
        ResumenMarketplaceDTO r = porId.get(idSeleccionada);
        if (r == null) {
            return;
        }
        String desc = solicitudActual != null ? solicitudActual.getDescripcion() : "";
        Dialogos.info(this, "Solicitud #" + r.idSolicitud() + " · " + TextosEnum.urgencia(r.urgencia()),
            r.titulo() + "\n" + r.nombreCategoria() + " · " + r.poblacion() + "\n\n" + desc);
    }
}
