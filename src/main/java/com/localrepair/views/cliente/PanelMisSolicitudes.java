package com.localrepair.views.cliente;

import com.localrepair.controllers.Resultado;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.models.Cancelacion;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.Navegador;
import com.localrepair.views.components.Botones;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.GaleriaFotos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.InsigniaEstado;
import com.localrepair.views.components.InsigniaUrgencia;
import com.localrepair.views.components.TablaFiltrable;
import com.localrepair.views.components.TareaAsync;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** V-05 (lista): mis solicitudes con acceso al comparador, cancelacion, disputa, conformidad y valoracion. */
public class PanelMisSolicitudes extends PanelPagina {
    private static final Set<EstadoSolicitud> CANCELABLES = EnumSet.of(EstadoSolicitud.SOLICITUD_ABIERTA,
        EstadoSolicitud.PRESUPUESTADA, EstadoSolicitud.CITA_CONFIRMADA, EstadoSolicitud.EN_CAMINO);
    private static final Set<EstadoSolicitud> DISPUTABLES = EnumSet.of(EstadoSolicitud.CITA_CONFIRMADA,
        EstadoSolicitud.EN_CAMINO, EstadoSolicitud.EN_PROCESO, EstadoSolicitud.PENDIENTE_REPUESTO,
        EstadoSolicitud.FINALIZADO);

    private final ContextoApp ctx;
    private final Navegador nav;
    private final TablaFiltrable tabla = new TablaFiltrable("ID", "Avería", "Vivienda", "Urgencia", "Estado",
        "Presup.", "Fecha", "Solicitud");
    private final JButton btnComparar = new JButton("Comparar presupuestos");
    private final JButton btnFotos = new JButton("Ver fotos");
    private final JButton btnCancelar = new JButton("Cancelar solicitud");
    private final JButton btnDisputa = new JButton("Abrir disputa");
    private final JButton btnConformidad = new JButton("Confirmar conformidad");
    private final JButton btnValorar = new JButton("Valorar");
    private final JButton btnPagar = new JButton("Pagar ahora");
    private Set<Integer> valoradas = Set.of();
    // Lo decide PagoService: solicitudes con cita y presupuesto aceptado sin pago. Clave: id de la solicitud.
    private Map<Integer, Presupuesto> pendientesDePago = Map.of();

    private record Carga(DatosCliente datos, Map<Integer, Presupuesto> pendientes) {
    }

    public PanelMisSolicitudes(ContextoApp ctx, Navegador nav) {
        super("Mis solicitudes", "Tus solicitudes y los presupuestos recibidos de los técnicos.");
        this.ctx = ctx;
        this.nav = nav;
        construir();
    }

    private void construir() {
        tabla.setPlaceholderFiltro("Filtrar por avería, vivienda, estado...");
        tabla.getTabla().removeColumn(tabla.getTabla().getColumnModel().getColumn(7));
        tabla.setRenderer(3, InsigniaUrgencia.renderer());
        tabla.setRenderer(4, InsigniaEstado.renderer());
        tabla.setAnchoColumna(0, 50);
        tabla.setAnchoColumna(1, 220);
        tabla.setAnchoColumna(2, 110);
        tabla.setAnchoColumna(3, 140);
        tabla.setAnchoColumna(4, 200);
        tabla.setAnchoColumna(6, 90);
        tabla.setAnchoColumna(5, 60);
        tabla.setAlSeleccionar(fila -> actualizarBotones());
        tabla.setAlDobleClic(fila -> comparar());
        agregar(tabla);
        espacio(12);

        Botones.primario(btnComparar);
        Botones.primario(btnPagar);
        for (JButton b : List.of(btnFotos, btnConformidad, btnValorar, btnDisputa, btnCancelar)) {
            Botones.secundario(b);
        }
        btnPagar.addActionListener(e -> pagar());
        btnComparar.addActionListener(e -> comparar());
        btnFotos.addActionListener(e -> verFotos());
        btnCancelar.addActionListener(e -> cancelar());
        btnDisputa.addActionListener(e -> abrirDisputa());
        btnConformidad.addActionListener(e -> confirmarConformidad());
        btnValorar.addActionListener(e -> valorar());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        botones.setOpaque(false);
        botones.add(btnComparar);
        botones.add(btnPagar);
        botones.add(btnFotos);
        botones.add(btnConformidad);
        botones.add(btnValorar);
        botones.add(btnDisputa);
        botones.add(btnCancelar);
        botones.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 40));
        agregar(botones);
        espacio(6);
        agregar(Etiqueta.tenue("Selecciona una solicitud. Doble clic o Enter abren el comparador."));
        actualizarBotones();
    }

    @Override
    public void alMostrarse(Object parametro) {
        cargar();
    }

    private void cargar() {
        TareaAsync.ejecutar(this, "Cargando tus solicitudes...", this::cargarDatos, r -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            DatosCliente d = r.valor().datos();
            pendientesDePago = r.valor().pendientes();
            valoradas = d.valoradas();
            List<SolicitudAveria> orden = new ArrayList<>(d.solicitudes());
            orden.sort(Comparator.comparing(SolicitudAveria::getFechaCreacion,
                Comparator.nullsLast(Comparator.reverseOrder())));
            List<Object[]> filas = new ArrayList<>();
            for (SolicitudAveria s : orden) {
                filas.add(new Object[] {"#" + s.getIdSolicitud(), s.getTitulo(),
                    d.nombreVivienda(s.getIdVivienda()), s.getUrgencia(), s.getEstado(),
                    d.numeroPresupuestos(s.getIdSolicitud()), Formato.fecha(s.getFechaCreacion()), s});
            }
            tabla.setFilas(filas);
            ajustarAltura(tabla, filas.size(), true);
            contenido.revalidate();
            actualizarBotones();
        });
    }

    // Fuera del hilo de eventos. Si falla la consulta de pagos pendientes, la lista se muestra igual.
    private Resultado<Carga> cargarDatos() {
        Resultado<DatosCliente> rDatos = DatosCliente.cargar(ctx.cliente());
        if (rDatos.esFallo()) {
            return Resultado.error(rDatos.mensaje());
        }
        Resultado<Map<Integer, Presupuesto>> rPend = ctx.cliente().pendientesDePago();
        return Resultado.ok(new Carga(rDatos.valor(), rPend.ok() ? rPend.valor() : Map.of()));
    }

    private SolicitudAveria seleccionada() {
        Object[] fila = tabla.filaSeleccionada();
        return fila == null ? null : (SolicitudAveria) fila[7];
    }

    private void actualizarBotones() {
        SolicitudAveria s = seleccionada();
        EstadoSolicitud e = s == null ? null : s.getEstado();
        btnComparar.setEnabled(s != null && e != EstadoSolicitud.CANCELADO_CLIENTE);
        btnPagar.setEnabled(s != null && pendientesDePago.containsKey(s.getIdSolicitud()));
        btnFotos.setEnabled(s != null);
        btnCancelar.setEnabled(e != null && CANCELABLES.contains(e));
        btnDisputa.setEnabled(e != null && DISPUTABLES.contains(e));
        btnConformidad.setEnabled(e == EstadoSolicitud.FINALIZADO);
        btnValorar.setEnabled(s != null && (e == EstadoSolicitud.FINALIZADO || e == EstadoSolicitud.PAGADO)
            && !valoradas.contains(s.getIdSolicitud()));
    }

    private void verFotos() {
        SolicitudAveria s = seleccionada();
        if (s == null) {
            return;
        }
        java.awt.Window ventana = SwingUtilities.getWindowAncestor(this);
        javax.swing.JDialog dialogo = new javax.swing.JDialog(ventana, "Fotos de la solicitud #"
            + s.getIdSolicitud(), java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        GaleriaFotos galeria = new GaleriaFotos(ctx.cliente()::fotosDe);
        galeria.cargar(s.getIdSolicitud());
        JButton cerrar = new JButton("Cerrar");
        Botones.secundario(cerrar);
        cerrar.addActionListener(e -> dialogo.dispose());
        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pie.setOpaque(false);
        pie.add(cerrar);
        JPanel cuerpo = new JPanel(new java.awt.BorderLayout(0, 12));
        cuerpo.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 16, 16));
        cuerpo.add(Etiqueta.tenue("Pulsa una foto para verla grande."), java.awt.BorderLayout.NORTH);
        cuerpo.add(galeria, java.awt.BorderLayout.CENTER);
        cuerpo.add(pie, java.awt.BorderLayout.SOUTH);
        dialogo.setContentPane(cuerpo);
        dialogo.getRootPane().registerKeyboardAction(e -> dialogo.dispose(),
            javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
            javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialogo.getRootPane().setDefaultButton(cerrar);
        dialogo.setMinimumSize(new java.awt.Dimension(380, 220));
        dialogo.pack();
        dialogo.setLocationRelativeTo(ventana);
        dialogo.setVisible(true);
    }

    // Reintento del pago si falló al reservar la cita. PagoService vuelve a comprobarlo todo y evita el pago doble.
    private void pagar() {
        SolicitudAveria s = seleccionada();
        Presupuesto p = s == null ? null : pendientesDePago.get(s.getIdSolicitud());
        if (p == null || !Dialogos.confirmar(this, "Pagar ahora",
            "Vas a pagar " + Formato.euros(p.getImporteTotal()) + " por \"" + s.getTitulo() + "\". El importe "
                + "queda retenido y se paga al técnico cuando la obra termine y tú la confirmes. ¿Continuar?")) {
            return;
        }
        btnPagar.setEnabled(false);
        TareaAsync.ejecutar(this, "Registrando el pago...", () -> ctx.cliente().registrarPago(p.getIdPresupuesto()),
            r -> {
                if (r.esFallo()) {
                    Dialogos.error(this, r.mensaje());
                } else {
                    Dialogos.exito(this, "Pago registrado. El importe queda retenido hasta que confirmes la obra.");
                }
                cargar();
            });
    }

    private void comparar() {
        SolicitudAveria s = seleccionada();
        if (s != null) {
            nav.irA("comparador", s.getIdSolicitud());
        }
    }

    private void cancelar() {
        SolicitudAveria s = seleccionada();
        if (s == null || !Dialogos.confirmar(this, "Cancelar solicitud",
            "Vas a cancelar la solicitud #" + s.getIdSolicitud() + ". Si ya hay una cita confirmada, puede "
                + "aplicarse una retención según la antelación. ¿Continuar?")) {
            return;
        }
        String motivo = Dialogos.pedirTexto(this, "Motivo de la cancelación", "Indica el motivo:");
        if (motivo == null) {
            return;
        }
        TareaAsync.ejecutar(this, "Cancelando la solicitud...", () -> ctx.cliente().cancelar(s.getIdSolicitud(),
            motivo), r -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            Cancelacion c = r.valor();
            BigDecimal retenido = c == null ? null : c.getImporteRetenido();
            Dialogos.exito(this, "La solicitud se ha cancelado."
                + (retenido != null && retenido.signum() > 0
                    ? " Importe retenido: " + Formato.euros(retenido) + "." : ""));
            cargar();
        });
    }

    private void abrirDisputa() {
        SolicitudAveria s = seleccionada();
        if (s == null) {
            return;
        }
        String motivo = Dialogos.pedirTexto(this, "Abrir disputa",
            "Cuéntanos qué ha pasado con la solicitud #" + s.getIdSolicitud() + ". Un administrador la revisará. "
                + "Máximo " + ctx.cliente().maxMotivoDisputa() + " caracteres:");
        if (motivo == null) {
            return;
        }
        TareaAsync.ejecutar(this, "Abriendo la disputa...", () -> ctx.cliente().abrirDisputa(s.getIdSolicitud(),
            motivo), r -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            Dialogos.exito(this, "La disputa está abierta. El pago queda retenido hasta la mediación.");
            cargar();
        });
    }

    private void confirmarConformidad() {
        SolicitudAveria s = seleccionada();
        if (s == null || !Dialogos.confirmar(this, "Confirmar conformidad",
            "Al confirmar, el pago retenido se libera al profesional. ¿Estás conforme con el trabajo?")) {
            return;
        }
        TareaAsync.ejecutar(this, "Confirmando...", () -> ctx.cliente().confirmarConformidad(s.getIdSolicitud()),
            r -> {
                if (r.esFallo()) {
                    Dialogos.error(this, r.mensaje());
                    return;
                }
                Dialogos.exito(this, "Gracias. El pago se ha liberado al profesional.");
                cargar();
            });
    }

    private void valorar() {
        SolicitudAveria s = seleccionada();
        if (s != null) {
            new DialogoValorar(SwingUtilities.getWindowAncestor(this), ctx.cliente(), s, this::cargar)
                .setVisible(true);
        }
    }
}
