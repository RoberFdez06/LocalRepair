package com.localrepair.views.profesional;

import com.localrepair.controllers.ProfesionalController;
import com.localrepair.controllers.Resultado;
import com.localrepair.models.AcreditacionProfesional;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Profesional;
import com.localrepair.models.Usuario;
import com.localrepair.models.Valoracion;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.Navegador;
import com.localrepair.views.PanelNavegable;
import com.localrepair.views.components.CampoValidado;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Estrellas;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.InsigniaEstado;
import com.localrepair.views.components.TablaFiltrable;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tarjeta;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;

/** RF-12. Perfil profesional, acreditaciones por categoria y valoraciones recibidas. */
public class PanelPerfilProfesional extends PanelNavegable {
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private record Carga(Profesional perfil, List<CategoriaServicio> categorias,
                         List<AcreditacionProfesional> acreditaciones, List<Valoracion> valoraciones) {
    }

    private final ProfesionalController controlador;

    private final CampoValidado campoNombre = new CampoValidado("Nombre", "Nombre", false);
    private final CampoValidado campoApellidos = new CampoValidado("Apellidos", "Apellidos", false);
    private final CampoValidado campoTarifa = new CampoValidado("Tarifa base (€/h)", "35", false);
    private final CampoValidado campoRadio = new CampoValidado("Radio de cobertura (km)", "15", false);
    private final CampoValidado campoCodigoPostal = new CampoValidado("Código postal base", "41749", false);
    private final JButton btnGuardar = AyudaVista.boton("Guardar cambios", true);
    private final Etiqueta lblCuenta = Etiqueta.tenue(" ");
    private final TablaFiltrable tablaAcreditaciones = new TablaFiltrable("CATEGORÍA", "LICENCIA", "ESTADO", "SOLICITADA");
    private final TablaFiltrable tablaValoraciones = new TablaFiltrable("FECHA", "PUNTUACIÓN", "COMENTARIO");
    private final JPanel filaMedia = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));

    private List<CategoriaServicio> categorias = new ArrayList<>();

    public PanelPerfilProfesional(ContextoApp contexto, Navegador navegador) {
        this.controlador = contexto.profesional();
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(24, 28, 20, 28));
        add(AyudaVista.cabecera("RF-12 · Perfil Profesional", Etiqueta.titulo("Mi perfil"), lblCuenta, null),
            BorderLayout.NORTH);

        JPanel fila = new JPanel(new GridLayout(1, 2, 16, 0));
        fila.setOpaque(false);
        fila.add(crearFormulario());
        fila.add(crearAcreditaciones());
        JPanel cuerpo = new JPanel(new BorderLayout(0, 16));
        cuerpo.setOpaque(false);
        cuerpo.add(fila, BorderLayout.CENTER);
        cuerpo.add(crearValoraciones(), BorderLayout.SOUTH);
        add(cuerpo, BorderLayout.CENTER);
        for (CampoValidado c : new CampoValidado[] {campoNombre, campoApellidos, campoTarifa, campoRadio,
            campoCodigoPostal}) {
            c.alEnter(this::guardar);
        }
    }

    // ---- Construccion ----

    private Tarjeta crearFormulario() {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 12));
        t.add(AyudaVista.seccion("Datos profesionales"), BorderLayout.NORTH);
        JPanel campos = new JPanel();
        campos.setOpaque(false);
        campos.setLayout(new BoxLayout(campos, BoxLayout.Y_AXIS));
        JPanel nombres = new JPanel(new GridLayout(1, 2, 12, 0));
        nombres.setOpaque(false);
        nombres.add(campoNombre);
        nombres.add(campoApellidos);
        JPanel numeros = new JPanel(new GridLayout(1, 3, 12, 0));
        numeros.setOpaque(false);
        numeros.add(campoTarifa);
        numeros.add(campoRadio);
        numeros.add(campoCodigoPostal);
        for (JComponent c : new JComponent[] {nombres, numeros}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
            campos.add(c);
            campos.add(AyudaVista.espacio(10));
        }
        JPanel envol = new JPanel(new BorderLayout());
        envol.setOpaque(false);
        envol.add(campos, BorderLayout.NORTH);
        t.add(envol, BorderLayout.CENTER);
        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pie.setOpaque(false);
        pie.add(btnGuardar);
        t.add(pie, BorderLayout.SOUTH);
        btnGuardar.addActionListener(e -> guardar());
        return t;
    }

    private Tarjeta crearAcreditaciones() {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 10));
        JPanel cab = new JPanel(new BorderLayout());
        cab.setOpaque(false);
        cab.add(AyudaVista.seccion("Acreditaciones"), BorderLayout.WEST);
        JButton solicitar = AyudaVista.boton("Solicitar acreditación", false);
        solicitar.addActionListener(e -> solicitarAcreditacion());
        cab.add(solicitar, BorderLayout.EAST);
        t.add(cab, BorderLayout.NORTH);
        tablaAcreditaciones.ocultarFiltro();
        tablaAcreditaciones.getTabla().setRowHeight(38);
        tablaAcreditaciones.setRenderer(2, InsigniaEstado.renderer());
        t.add(tablaAcreditaciones, BorderLayout.CENTER);
        return t;
    }

    private Tarjeta crearValoraciones() {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 10));
        t.setPreferredSize(new Dimension(10, 240));
        JPanel cab = new JPanel(new BorderLayout());
        cab.setOpaque(false);
        cab.add(AyudaVista.seccion("Valoraciones recibidas"), BorderLayout.WEST);
        filaMedia.setOpaque(false);
        cab.add(filaMedia, BorderLayout.EAST);
        t.add(cab, BorderLayout.NORTH);
        tablaValoraciones.ocultarFiltro();
        tablaValoraciones.getTabla().setRowHeight(34);
        tablaValoraciones.setAnchoColumna(0, 90);
        tablaValoraciones.setAnchoColumna(1, 110);
        tablaValoraciones.setAnchoColumna(2, 500);
        t.add(tablaValoraciones, BorderLayout.CENTER);
        return t;
    }

    // ---- Datos ----

    @Override
    public void alMostrarse(Object parametro) {
        recargar();
    }

    private void recargar() {
        TareaAsync.ejecutar(this, "Cargando perfil...", () -> {
            Resultado<Usuario> perfil = controlador.obtenerPerfilProfesional();
            if (perfil.esFallo() || !(perfil.valor() instanceof Profesional p)) {
                return Resultado.<Carga>error(perfil.mensaje() == null ? "No se encontró tu perfil profesional."
                    : perfil.mensaje());
            }
            List<CategoriaServicio> cats = controlador.listarCategorias().valor();
            List<AcreditacionProfesional> acs = controlador.misAcreditaciones().valor();
            List<Valoracion> vals = controlador.misValoracionesRecibidas().valor();
            return Resultado.ok(new Carga(p, cats == null ? List.of() : cats, acs == null ? List.of() : acs,
                vals == null ? List.of() : vals));
        }, r -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            Carga c = r.valor();
            categorias = c.categorias();
            Profesional p = c.perfil();
            campoNombre.setTexto(p.getNombre());
            campoApellidos.setTexto(p.getApellidos());
            campoTarifa.setTexto(AyudaVista.decimalATexto(p.getTarifaHoraBase()));
            campoRadio.setTexto(String.valueOf(p.getRadioCoberturaKm()));
            campoCodigoPostal.setTexto(p.getCodigoPostalBase());
            lblCuenta.setText(p.getEmail() + " · Cuenta " + InsigniaEstado.texto(p.getEstadoCuenta()));
            pintarAcreditaciones(c.acreditaciones());
            pintarValoraciones(p, c.valoraciones());
        });
    }

    private void pintarAcreditaciones(List<AcreditacionProfesional> lista) {
        Map<Integer, String> nombres = new HashMap<>();
        categorias.forEach(c -> nombres.put(c.getIdCategoria(), c.getNombreCategoria()));
        List<Object[]> filas = new ArrayList<>();
        for (AcreditacionProfesional a : lista) {
            filas.add(new Object[] {nombres.getOrDefault(a.getIdCategoria(), "Categoría #" + a.getIdCategoria()),
                a.getNumeroLicencia(), a.getEstadoValidacion(),
                a.getFechaSolicitud() == null ? "" : a.getFechaSolicitud().format(FORMATO_FECHA)});
        }
        tablaAcreditaciones.setFilas(filas);
    }

    private void pintarValoraciones(Profesional p, List<Valoracion> lista) {
        filaMedia.removeAll();
        filaMedia.add(new Estrellas(p.getPuntuacionMedia() == null ? 0 : p.getPuntuacionMedia().doubleValue()));
        filaMedia.add(Etiqueta.tenue((p.getPuntuacionMedia() == null ? BigDecimal.ZERO : p.getPuntuacionMedia())
            .setScale(2, java.math.RoundingMode.HALF_UP) + " de media · " + lista.size() + " valoraciones"));
        filaMedia.revalidate();
        filaMedia.repaint();
        List<Object[]> filas = new ArrayList<>();
        for (Valoracion v : lista) {
            filas.add(new Object[] {v.getFechaValoracion() == null ? "" : v.getFechaValoracion().format(FORMATO_FECHA),
                v.getPuntuacion() + " de 5", v.getComentario() == null ? "" : v.getComentario()});
        }
        tablaValoraciones.setFilas(filas);
    }

    // ---- Acciones ----

    private void guardar() {
        for (CampoValidado c : new CampoValidado[] {campoNombre, campoApellidos, campoTarifa, campoRadio,
            campoCodigoPostal}) {
            c.limpiar();
        }
        BigDecimal tarifa = AyudaVista.aDecimal(campoTarifa.getTexto());
        Integer radio = null;
        try {
            radio = Integer.valueOf(campoRadio.getTexto().trim());
        } catch (NumberFormatException e) {
            campoRadio.marcarError("Escribe un número entero de km");
            return;
        }
        String nombre = campoNombre.getTexto();
        String apellidos = campoApellidos.getTexto();
        String cp = campoCodigoPostal.getTexto();
        Integer radioFinal = radio;
        btnGuardar.setEnabled(false);
        TareaAsync.ejecutar(this, "Guardando perfil...", () -> controlador.actualizarPerfilProfesional(nombre,
            apellidos, tarifa, radioFinal, cp), r -> {
                btnGuardar.setEnabled(true);
                if (r.ok()) {
                    Dialogos.exito(this, "Perfil actualizado.");
                    return;
                }
                for (String campo : r.camposInvalidos()) {
                    String n = campo.toLowerCase();
                    if (n.contains("nombre")) {
                        campoNombre.marcarError("Obligatorio");
                    } else if (n.contains("apellidos")) {
                        campoApellidos.marcarError("Obligatorio");
                    } else if (n.contains("tarifa")) {
                        campoTarifa.marcarError("Entre 0,01 y 500,00 €/h");
                    } else if (n.contains("postal")) {
                        campoCodigoPostal.marcarError("Obligatorio");
                    }
                }
                Dialogos.error(this, r.mensaje());
            });
    }

    private void solicitarAcreditacion() {
        if (categorias.isEmpty()) {
            Dialogos.aviso(this, "No hay categorías disponibles para acreditar.");
            return;
        }
        JComboBox<CategoriaServicio> combo = new JComboBox<>(categorias.toArray(new CategoriaServicio[0]));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> l, Object v, int i, boolean s,
                                                          boolean f) {
                JLabel e = (JLabel) super.getListCellRendererComponent(l, v, i, s, f);
                e.setText(v instanceof CategoriaServicio c ? c.getNombreCategoria() : "");
                return e;
            }
        });
        combo.getAccessibleContext().setAccessibleName("Categoría");
        JTextField licencia = new JTextField(24);
        licencia.getAccessibleContext().setAccessibleName("Número de licencia");
        Path[] elegido = new Path[1];
        JLabel lblArchivo = Etiqueta.tenue("Ningún archivo seleccionado (JPG, PNG o PDF, máx. 10 MB)");
        JButton examinar = AyudaVista.boton("Elegir archivo...", false);
        examinar.addActionListener(e -> {
            JFileChooser selector = new JFileChooser();
            selector.setFileFilter(new FileNameExtensionFilter("JPG, PNG o PDF", "jpg", "jpeg", "png", "pdf"));
            if (selector.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                elegido[0] = selector.getSelectedFile().toPath();
                lblArchivo.setText(selector.getSelectedFile().getName());
            }
        });
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        for (Component c : new Component[] {new Etiqueta("Categoría", Etiqueta.Estilo.NEGRITA), combo,
            AyudaVista.espacio(8), new Etiqueta("Número de licencia o colegiado", Etiqueta.Estilo.NEGRITA), licencia,
            AyudaVista.espacio(8), new Etiqueta("Documento acreditativo", Etiqueta.Estilo.NEGRITA), examinar,
            lblArchivo}) {
            ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
            panel.add(c);
        }
        String[] opciones = {"Solicitar", "Cancelar"};
        int r = JOptionPane.showOptionDialog(this, panel, "Solicitar acreditación", JOptionPane.DEFAULT_OPTION,
            JOptionPane.PLAIN_MESSAGE, null, opciones, opciones[0]);
        if (r != 0) {
            return;
        }
        if (elegido[0] == null || licencia.getText().isBlank()) {
            Dialogos.aviso(this, "Indica el número de licencia y elige el documento.");
            return;
        }
        CategoriaServicio cat = (CategoriaServicio) combo.getSelectedItem();
        String numero = licencia.getText().trim();
        TareaAsync.ejecutar(this, "Enviando solicitud...", () -> controlador.solicitarAcreditacion(
            cat.getIdCategoria(), numero, elegido[0]), res -> {
                if (res.ok()) {
                    Dialogos.exito(this, "Solicitud enviada. Un administrador revisará tu documentación.");
                    recargar();
                } else {
                    Dialogos.error(this, res.mensaje());
                }
            });
    }
}
