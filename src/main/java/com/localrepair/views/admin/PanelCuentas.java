package com.localrepair.views.admin;

import com.localrepair.views.components.TextosEnum;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.RolUsuario;
import com.localrepair.models.AuditoriaAdmin;
import com.localrepair.models.Profesional;
import com.localrepair.models.Usuario;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.PanelNavegable;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.InsigniaEstado;
import com.localrepair.views.components.TablaFiltrable;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tema;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.table.DefaultTableCellRenderer;

/** V-13 Gestion de cuentas (CU-23, CU-24). Solo habla con AdminController. */
public class PanelCuentas extends PanelNavegable {
    private static final int LIMITE_EXPEDIENTES = 300;

    private final ContextoApp contexto;
    private final Etiqueta subtitulo = Etiqueta.tenue("Medidas disciplinarias preventivas sobre profesionales.");
    private final JTabbedPane pestanas = new JTabbedPane();
    private final TablaFiltrable tabla = new TablaFiltrable("ID", "Usuario", "Valoración", "Cancel.", "Estado");
    private final ExpedienteCuenta expediente;
    private final PanelDisputas disputas;
    private final PanelRegistroAdmin registro;
    private final JToggleButton[] filtros = new JToggleButton[4];
    private final EstadoCuenta[] estadoDeFiltro = {null, EstadoCuenta.ACTIVO, EstadoCuenta.CONGELADO_REVISION,
        EstadoCuenta.BLOQUEADO};

    private final Map<String, Usuario> porId = new HashMap<>();
    private List<Usuario> cuentas = List.of();
    private List<AuditoriaAdmin> acciones = List.of();
    private int filtroActual;
    private String idSeleccionado;

    public PanelCuentas(ContextoApp contexto) {
        this.contexto = contexto;
        this.expediente = new ExpedienteCuenta(contexto, this::cargar);
        this.disputas = new PanelDisputas(contexto, n -> pestanas.setTitleAt(1, "Disputas (" + n + ")"));
        this.registro = new PanelRegistroAdmin(contexto);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        add(CeldasAdmin.cabecera("Gestión de cuentas", subtitulo),
            BorderLayout.NORTH);

        pestanas.addTab("Cuentas", crearVistaCuentas());
        pestanas.addTab("Disputas", disputas);
        pestanas.addTab("Registro de acciones", registro);
        pestanas.addChangeListener(e -> alCambiarPestana());
        add(pestanas, BorderLayout.CENTER);
    }

    private JPanel crearVistaCuentas() {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));

        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        chips.setOpaque(false);
        ButtonGroup grupo = new ButtonGroup();
        String[] textos = {"Todos", "Activos", "Congeladas", "Bloqueados"};
        for (int i = 0; i < filtros.length; i++) {
            int indice = i;
            filtros[i] = new JToggleButton(textos[i]);
            filtros[i].putClientProperty("JButton.buttonType", "roundRect");
            filtros[i].getAccessibleContext().setAccessibleName("Filtrar cuentas: " + textos[i]);
            filtros[i].addActionListener(e -> {
                filtroActual = indice;
                pintarTabla();
            });
            grupo.add(filtros[i]);
            chips.add(filtros[i]);
        }
        filtros[0].setSelected(true);
        p.add(chips, BorderLayout.NORTH);

        tabla.setPlaceholderFiltro("Filtrar por nombre o ID...");
        tabla.setRenderer(1, CeldasAdmin.rendererDosLineas());
        tabla.setRenderer(2, CeldasAdmin.rendererValoracion());
        tabla.setRenderer(3, rendererCancelaciones());
        tabla.setRenderer(4, CeldasAdmin.rendererEstado());
        tabla.setAnchoColumna(0, 60);
        tabla.setAnchoColumna(1, 160);
        tabla.setAnchoColumna(2, 170);
        tabla.setAnchoColumna(3, 60);
        tabla.setAnchoColumna(4, 190);
        tabla.setAlSeleccionar(fila -> {
            idSeleccionado = fila == null ? null : fila[0].toString();
            expediente.mostrar(idSeleccionado == null ? null : porId.get(idSeleccionado), acciones);
        });

        JPanel centro = new JPanel(new GridBagLayout());
        centro.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.BOTH;
        gc.weighty = 1;
        gc.gridx = 0;
        gc.weightx = 0.6;
        gc.insets = new Insets(0, 0, 0, 12);
        centro.add(tabla, gc);
        gc.gridx = 1;
        gc.weightx = 0.4;
        gc.insets = new Insets(0, 0, 0, 0);
        centro.add(expediente, gc);
        p.add(centro, BorderLayout.CENTER);
        return p;
    }

    private static DefaultTableCellRenderer rendererCancelaciones() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object valor, boolean sel, boolean foco,
                                                           int fila, int col) {
                super.getTableCellRendererComponent(t, valor, sel, foco, fila, col);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                boolean alto = valor instanceof Integer n && n >= 2;
                setFont(getFont().deriveFont(alto ? java.awt.Font.BOLD : java.awt.Font.PLAIN));
                if (!sel) {
                    setForeground(alto ? Tema.rojoUrgencia() : Tema.texto());
                }
                return this;
            }
        };
    }

    @Override
    public void alMostrarse(Object parametro) {
        pestanas.setSelectedIndex(0);
        cargar();
    }

    private void alCambiarPestana() {
        switch (pestanas.getSelectedIndex()) {
            case 0 -> cargar();
            case 1 -> disputas.cargar();
            default -> registro.cargar();
        }
    }

    // ---- Carga: profesionales, luego clientes y por ultimo los expedientes ----

    private void cargar() {
        TareaAsync.ejecutar(this, "Cargando cuentas...", () -> contexto.admin().listarCuentasProfesionales(null),
            rPro -> {
                if (!rPro.ok()) {
                    Dialogos.error(this, rPro.mensaje());
                    return;
                }
                TareaAsync.ejecutarSilencioso(() -> contexto.admin().listarUsuarios(RolUsuario.CLIENTE), rCli ->
                    TareaAsync.ejecutarSilencioso(() -> contexto.admin().listarExpedientes(LIMITE_EXPEDIENTES),
                        rExp -> {
                            List<Usuario> todas = new ArrayList<>(rPro.valor());
                            if (rCli.ok()) {
                                todas.addAll(rCli.valor());
                            }
                            acciones = rExp.ok() ? rExp.valor() : List.of();
                            cuentas = todas;
                            pintarTabla();
                            if (!rCli.ok()) {
                                Dialogos.aviso(this, "No se pudo cargar la lista de clientes: " + rCli.mensaje());
                            }
                        }));
            });
    }

    private void pintarTabla() {
        EstadoCuenta filtro = estadoDeFiltro[filtroActual];
        porId.clear();
        List<Object[]> filas = new ArrayList<>();
        for (Usuario u : cuentas) {
            Profesional pro = u instanceof Profesional p ? p : null;
            if (filtro != null && (pro == null || pro.getEstadoCuenta() != filtro)) {
                continue;
            }
            String id = "#" + u.getIdUsuario();
            porId.put(id, u);
            filas.add(new Object[] {id,
                new CeldasAdmin.DosLineas((u.getNombre() + " " + u.getApellidos()).trim(), TextosEnum.rol(u.getRol())),
                new CeldasAdmin.Valoracion(pro == null ? null : pro.getPuntuacionMedia()),
                pro == null ? (Object) "-" : (Object) pro.getCancelacionesSemana(),
                estadoCelda(u, pro)});
        }
        String recordado = idSeleccionado;
        tabla.setFilas(filas);
        filtros[0].setText("Todos (" + cuentas.size() + ")");
        idSeleccionado = recordado;
        if (recordado != null) {
            reseleccionar();
        }
    }

    private static CeldasAdmin.EstadoCelda estadoCelda(Usuario u, Profesional pro) {
        if (!u.isActivo()) {
            return new CeldasAdmin.EstadoCelda("Suspendido", Tema::rojoUrgencia);
        }
        if (pro == null) {
            return new CeldasAdmin.EstadoCelda("Activo", Tema::verde);
        }
        return new CeldasAdmin.EstadoCelda(TextosEnum.cuenta(pro.getEstadoCuenta()),
            InsigniaEstado.color(pro.getEstadoCuenta()));
    }

    /** Tras recargar, vuelve a seleccionar la misma cuenta para que el expediente se refresque. */
    private void reseleccionar() {
        JTable t = tabla.getTabla();
        for (int i = 0; i < t.getRowCount(); i++) {
            if (idSeleccionado.equals(t.getValueAt(i, 0).toString())) {
                t.setRowSelectionInterval(i, i);
                return;
            }
        }
        idSeleccionado = null;
        expediente.mostrar(null, acciones);
    }

}
