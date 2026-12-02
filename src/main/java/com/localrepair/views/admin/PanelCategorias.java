package com.localrepair.views.admin;

import com.formdev.flatlaf.FlatClientProperties;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.services.CategoriaService;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.PanelNavegable;
import com.localrepair.views.components.Botones;
import com.localrepair.views.components.CampoValidado;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.EstadoVacio;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Scroll;
import com.localrepair.views.components.TablaFiltrable;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tarjeta;
import com.localrepair.views.components.Tema;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;

/** Categorías de servicio y comisiones (CU-22, RF-29). Solo habla con AdminController. */
public class PanelCategorias extends PanelNavegable {
    private static final String CARTA_TABLA = "tabla";
    private static final String CARTA_VACIO = "vacio";

    private final ContextoApp contexto;
    private final Etiqueta subtitulo = Etiqueta.tenue(
        "Define las categorías, su comisión para la plataforma y si piden licencia.");
    private final TablaFiltrable tabla = new TablaFiltrable("Categoría", "Descripción", "Comisión", "Licencia");
    private final JPanel cartas = new JPanel(new CardLayout());
    private final Map<String, CategoriaServicio> porNombre = new HashMap<>();

    private final Etiqueta tituloForm = Etiqueta.seccion("Nueva categoría");
    private final CampoValidado campoNombre = new CampoValidado("Nombre", "Ej. Fontanería", false);
    private final CampoValidado campoComision = new CampoValidado("Comisión (%)", "Ej. 10", false);
    private final JTextArea campoDescripcion = new JTextArea(4, 20);
    private final Etiqueta errorDescripcion = Etiqueta.tenue("");
    private JComponent scrollDescripcion;
    private final JCheckBox chkLicencia = new JCheckBox("Pide licencia validada por un administrador", true);
    private final JButton btnGuardar = new JButton("Guardar");
    private final JButton btnNueva = new JButton("Nueva categoría");
    private final JButton btnEliminar = new JButton("Eliminar");

    private CategoriaServicio seleccionada;

    public PanelCategorias(ContextoApp contexto) {
        this.contexto = contexto;
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        add(CeldasAdmin.cabecera("Categorías y comisiones", subtitulo), BorderLayout.NORTH);

        JPanel centro = new JPanel(new GridBagLayout());
        centro.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.BOTH;
        gc.weighty = 1;
        gc.gridx = 0;
        gc.weightx = 0.6;
        gc.insets = new Insets(0, 0, 0, 12);
        centro.add(crearZonaTabla(), gc);
        gc.gridx = 1;
        gc.weightx = 0.4;
        gc.insets = new Insets(0, 0, 0, 0);
        centro.add(crearFormulario(), gc);
        add(centro, BorderLayout.CENTER);

        // Esc vuelve a un formulario en blanco (RNF-13).
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "nuevaCategoria");
        getActionMap().put("nuevaCategoria", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                limpiarFormulario();
            }
        });
        limpiarFormulario();
    }

    private JComponent crearZonaTabla() {
        tabla.setPlaceholderFiltro("Filtrar por nombre o descripción...");
        tabla.setAnchoColumna(0, 130);
        tabla.setAnchoColumna(1, 220);
        tabla.setAnchoColumna(2, 90);
        tabla.setAnchoColumna(3, 80);
        tabla.setAlSeleccionar(fila -> {
            if (fila == null) {
                return;
            }
            seleccionada = porNombre.get(fila[0].toString());
            rellenarFormulario();
        });
        EstadoVacio vacio = new EstadoVacio(EstadoVacio.iconoEtiqueta(), "Aún no hay categorías",
            "Sin categorías los clientes no pueden publicar averías. Crea la primera.", "Nueva categoría",
            () -> campoNombre.getCampo().requestFocusInWindow());
        cartas.setOpaque(false);
        cartas.add(tabla, CARTA_TABLA);
        cartas.add(vacio, CARTA_VACIO);
        return cartas;
    }

    private JComponent crearFormulario() {
        Tarjeta tarjeta = new Tarjeta(new BorderLayout());
        JPanel cuerpo = new JPanel();
        cuerpo.setOpaque(false);
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));

        campoDescripcion.setLineWrap(true);
        campoDescripcion.setWrapStyleWord(true);
        campoDescripcion.getAccessibleContext().setAccessibleName("Descripción");
        scrollDescripcion = Scroll.redondo(campoDescripcion);
        errorDescripcion.setForeground(Tema.rojoUrgencia());
        errorDescripcion.setVisible(false);
        Etiqueta lblDescripcion = new Etiqueta("Descripción (máximo " + CategoriaService.MAX_DESCRIPCION
            + " caracteres)", Etiqueta.Estilo.NORMAL);
        lblDescripcion.setLabelFor(campoDescripcion);
        chkLicencia.setOpaque(false);

        btnGuardar.addActionListener(e -> guardar());
        btnNueva.addActionListener(e -> limpiarFormulario());
        btnEliminar.addActionListener(e -> eliminar());
        Botones.primario(btnGuardar);
        Botones.secundario(btnNueva);
        Botones.secundario(btnEliminar);
        campoNombre.alEnter(this::guardar);
        campoComision.alEnter(this::guardar);

        JPanel botones = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        botones.setOpaque(false);
        botones.add(btnGuardar);
        botones.add(btnNueva);
        botones.add(btnEliminar);

        for (JComponent c : new JComponent[] {tituloForm, campoNombre, campoComision, lblDescripcion,
            scrollDescripcion, errorDescripcion, chkLicencia, botones}) {
            c.setAlignmentX(LEFT_ALIGNMENT);
        }
        cuerpo.add(tituloForm);
        cuerpo.add(Box.createVerticalStrut(12));
        cuerpo.add(campoNombre);
        cuerpo.add(Box.createVerticalStrut(10));
        cuerpo.add(campoComision);
        cuerpo.add(Box.createVerticalStrut(10));
        cuerpo.add(lblDescripcion);
        cuerpo.add(Box.createVerticalStrut(4));
        cuerpo.add(scrollDescripcion);
        cuerpo.add(errorDescripcion);
        cuerpo.add(Box.createVerticalStrut(10));
        cuerpo.add(chkLicencia);
        cuerpo.add(Box.createVerticalStrut(16));
        cuerpo.add(botones);
        tarjeta.add(cuerpo, BorderLayout.NORTH);
        return tarjeta;
    }

    @Override
    public void alMostrarse(Object parametro) {
        cargar(null);
    }

    // ---- Carga ----

    // nombreARecordar: tras guardar, vuelve a seleccionar esa categoría.
    private void cargar(String nombreARecordar) {
        TareaAsync.ejecutar(this, "Cargando categorías...", () -> contexto.admin().listarCategorias(), r -> {
            if (!r.ok()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            pintarTabla(r.valor(), nombreARecordar);
        });
    }

    private void pintarTabla(List<CategoriaServicio> categorias, String nombreARecordar) {
        porNombre.clear();
        List<Object[]> filas = new ArrayList<>();
        for (CategoriaServicio c : categorias) {
            porNombre.put(c.getNombreCategoria(), c);
            filas.add(new Object[] {c.getNombreCategoria(), textoDescripcion(c),
                String.format(java.util.Locale.forLanguageTag("es-ES"), "%.2f %%", c.getPorcentajeComision()),
                c.isRequiereLicencia() ? "Sí" : "No"});
        }
        tabla.setFilas(filas);
        ((CardLayout) cartas.getLayout()).show(cartas, filas.isEmpty() ? CARTA_VACIO : CARTA_TABLA);
        subtitulo.setText(filas.isEmpty() ? "Todavía no hay categorías."
            : filas.size() + (filas.size() == 1 ? " categoría" : " categorías")
                + ". Elige una para editarla o crea una nueva.");
        if (nombreARecordar != null && porNombre.containsKey(nombreARecordar)) {
            seleccionarFila(nombreARecordar);
        } else {
            limpiarFormulario();
        }
    }

    private static String textoDescripcion(CategoriaServicio c) {
        return c.getDescripcion() == null || c.getDescripcion().isBlank() ? "-" : c.getDescripcion();
    }

    private void seleccionarFila(String nombre) {
        javax.swing.JTable t = tabla.getTabla();
        for (int i = 0; i < t.getRowCount(); i++) {
            if (nombre.equals(t.getValueAt(i, 0).toString())) {
                t.setRowSelectionInterval(i, i);
                return;
            }
        }
        // La fila puede estar oculta por el filtro: se vuelve a un formulario en blanco.
        limpiarFormulario();
    }

    // ---- Formulario ----

    private void limpiarFormulario() {
        seleccionada = null;
        tabla.getTabla().clearSelection();
        campoNombre.setTexto("");
        campoComision.setTexto("");
        campoDescripcion.setText("");
        chkLicencia.setSelected(true);
        campoNombre.limpiar();
        campoComision.limpiar();
        limpiarErrorDescripcion();
        actualizarModo();
        campoNombre.getCampo().requestFocusInWindow();
    }

    private void rellenarFormulario() {
        if (seleccionada == null) {
            return;
        }
        campoNombre.setTexto(seleccionada.getNombreCategoria());
        campoComision.setTexto(seleccionada.getPorcentajeComision().toPlainString().replace('.', ','));
        campoDescripcion.setText(seleccionada.getDescripcion() == null ? "" : seleccionada.getDescripcion());
        chkLicencia.setSelected(seleccionada.isRequiereLicencia());
        campoNombre.limpiar();
        campoComision.limpiar();
        limpiarErrorDescripcion();
        actualizarModo();
    }

    private void actualizarModo() {
        boolean editando = seleccionada != null;
        tituloForm.setText(editando ? "Editar categoría" : "Nueva categoría");
        btnGuardar.setText(editando ? "Guardar cambios" : "Crear categoría");
        btnEliminar.setEnabled(editando);
        btnEliminar.setToolTipText(editando ? null : "Elige una categoría de la tabla para eliminarla.");
    }

    // ---- Acciones ----

    private void limpiarErrorDescripcion() {
        scrollDescripcion.putClientProperty(FlatClientProperties.OUTLINE, null);
        errorDescripcion.setVisible(false);
    }

    private void guardar() {
        campoNombre.limpiar();
        campoComision.limpiar();
        limpiarErrorDescripcion();
        BigDecimal comision;
        try {
            comision = new BigDecimal(campoComision.getTexto().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            campoComision.marcarError("Escribe un número, por ejemplo 12,5.");
            return;
        }
        String nombre = campoNombre.getTexto();
        String descripcion = campoDescripcion.getText();
        boolean licencia = chkLicencia.isSelected();
        CategoriaServicio actual = seleccionada;
        TareaAsync.ejecutar(this, "Guardando categoría...",
            () -> actual == null
                ? contexto.admin().crearCategoria(nombre, descripcion, comision, licencia)
                : contexto.admin().actualizarCategoria(actual.getIdCategoria(), nombre, descripcion, comision,
                    licencia),
            r -> {
                if (!r.ok()) {
                    marcarFallo(r.mensaje(), r.camposInvalidos());
                    return;
                }
                Dialogos.exito(this, actual == null ? "Categoría creada." : "Categoría actualizada.");
                cargar(r.valor().getNombreCategoria());
            });
    }

    private void marcarFallo(String mensaje, List<String> campos) {
        boolean marcado = false;
        if (campos.contains("nombre de la categoría")) {
            campoNombre.marcarError(mensaje);
            marcado = true;
        }
        // El error de rango no trae lista de campos: se reconoce por el nombre del campo en el mensaje.
        if (campos.contains("porcentaje de comisión") || mensaje.contains("porcentaje de comisión")) {
            campoComision.marcarError(mensaje);
            marcado = true;
        }
        if (campos.contains("descripción")) {
            scrollDescripcion.putClientProperty(FlatClientProperties.OUTLINE, FlatClientProperties.OUTLINE_ERROR);
            errorDescripcion.setText(mensaje);
            errorDescripcion.setVisible(true);
            marcado = true;
        }
        if (!marcado) {
            Dialogos.error(this, mensaje);
        }
    }

    private void eliminar() {
        CategoriaServicio actual = seleccionada;
        if (actual == null) {
            return;
        }
        if (!Dialogos.confirmar(this, "Eliminar categoría",
            "¿Seguro que quieres eliminar la categoría \"" + actual.getNombreCategoria() + "\"? "
                + "No se puede deshacer.")) {
            return;
        }
        TareaAsync.ejecutar(this, "Eliminando categoría...",
            () -> contexto.admin().eliminarCategoria(actual.getIdCategoria()), r -> {
                if (!r.ok()) {
                    Dialogos.error(this, r.mensaje());
                    return;
                }
                Dialogos.exito(this, "Categoría eliminada.");
                cargar(null);
            });
    }
}
