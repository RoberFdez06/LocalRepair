package com.localrepair.views.cliente;

import com.localrepair.dto.PresupuestoConProfesionalDTO;
import com.localrepair.enums.EstadoCita;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.models.Cita;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.Navegador;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.InsigniaEstado;
import com.localrepair.views.components.InsigniaUrgencia;
import com.localrepair.views.components.TablaFiltrable;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tema;
import com.localrepair.views.components.TarjetaKpi;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JPanel;

/** V-03: resumen del cliente con indicadores, aviso de presupuestos y ultimas solicitudes. */
public class PanelDashboard extends PanelPagina {
    private static final int MAX_FILAS = 8;

    private final ContextoApp ctx;
    private final Navegador nav;
    private final TarjetaKpi kpiActivas = new TarjetaKpi("Solicitudes activas", "-", " ",
        Iconos.portapapeles(18, Tema::textoTenue));
    private final TarjetaKpi kpiCitas = new TarjetaKpi("Próximas citas", "-", " ",
        Iconos.calendario(18, Tema::textoTenue));
    private final TarjetaKpi kpiCompletadas = new TarjetaKpi("Reparaciones completadas", "-", " ",
        Iconos.checkCirculo(18, Tema::textoTenue));
    private final JPanel zonaBanner = new JPanel(new BorderLayout());
    private final Etiqueta lblRegistros = new Etiqueta("", Etiqueta.Estilo.PEQUENA);
    private final TablaFiltrable tabla = new TablaFiltrable("ID", "Avería", "Vivienda", "Urgencia", "Estado",
        "Presup.", "Fecha", "");

    public PanelDashboard(ContextoApp ctx, Navegador nav) {
        super("Dashboard", "Resumen del estado de las averías de tus viviendas.");
        this.ctx = ctx;
        this.nav = nav;
        construir();
    }

    private void construir() {
        setTitulo("Hola");
        JButton btnPublicar = new JButton("Publicar Avería", Iconos.mas(16, () -> Tema.BLANCO));
        Formato.primario(btnPublicar);
        btnPublicar.addActionListener(e -> nav.irA("publicar"));
        setAcciones(btnPublicar);

        JPanel kpis = new JPanel(new GridLayout(1, 3, 16, 0));
        kpis.setOpaque(false);
        kpis.add(kpiActivas);
        kpis.add(kpiCitas);
        kpis.add(kpiCompletadas);
        kpis.setMaximumSize(new Dimension(Integer.MAX_VALUE, kpis.getPreferredSize().height));
        agregar(kpis);
        espacio(16);

        zonaBanner.setOpaque(false);
        zonaBanner.setLayout(new BoxLayout(zonaBanner, BoxLayout.Y_AXIS));
        agregar(zonaBanner);
        espacio(12);

        JPanel cabeceraTabla = new JPanel(new BorderLayout());
        cabeceraTabla.setOpaque(false);
        cabeceraTabla.add(Etiqueta.seccion("ÚLTIMAS SOLICITUDES PUBLICADAS"), BorderLayout.WEST);
        cabeceraTabla.add(lblRegistros, BorderLayout.EAST);
        cabeceraTabla.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        agregar(cabeceraTabla);
        espacio(6);

        tabla.ocultarFiltro();
        tabla.getTabla().setRowHeight(52);
        tabla.setRenderer(3, InsigniaUrgencia.renderer());
        tabla.setRenderer(4, InsigniaEstado.renderer());
        tabla.setAnchoColumna(0, 50);
        tabla.setAnchoColumna(1, 220);
        tabla.setAnchoColumna(2, 110);
        tabla.setAnchoColumna(3, 140);
        tabla.setAnchoColumna(4, 200);
        tabla.setAnchoColumna(6, 90);
        tabla.setAnchoColumna(5, 60);
        tabla.setAnchoColumna(7, 140);
        ColumnaAccion.instalar(tabla, 7,
            o -> textoAccion((SolicitudAveria) o),
            o -> ((SolicitudAveria) o).getEstado() == EstadoSolicitud.PRESUPUESTADA,
            o -> abrirFila((SolicitudAveria) o));
        tabla.setAlDobleClic(fila -> abrirFila((SolicitudAveria) fila[7]));
        agregar(tabla);
    }

    // El libro técnico solo muestra obras terminadas. Para el resto se abre la ficha de seguimiento.
    private static boolean estaEnLibro(SolicitudAveria s) {
        return s.getEstado() == EstadoSolicitud.FINALIZADO || s.getEstado() == EstadoSolicitud.PAGADO;
    }

    private static String textoAccion(SolicitudAveria s) {
        if (s.getEstado() == EstadoSolicitud.PRESUPUESTADA) {
            return "Comparar";
        }
        return estaEnLibro(s) ? "Ver en libro" : "Ver detalle";
    }

    private void abrirFila(SolicitudAveria s) {
        if (s.getEstado() == EstadoSolicitud.PRESUPUESTADA) {
            nav.irA("comparador", s.getIdSolicitud());
        } else if (estaEnLibro(s)) {
            nav.irA("libro", s.getIdVivienda());
        } else {
            DialogoFichaSolicitud.abrir(this, ctx.cliente(), s.getIdSolicitud());
        }
    }

    @Override
    public void alMostrarse(Object parametro) {
        TareaAsync.ejecutarSilencioso(ctx.general()::obtenerPerfil, r -> {
            if (r.ok() && r.valor() != null) {
                setTitulo("Hola, " + r.valor().getNombre());
            }
        });
        TareaAsync.ejecutar(this, "Cargando tu resumen...", () -> DatosCliente.cargar(ctx.cliente()), r -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            mostrar(r.valor());
        });
    }

    private void mostrar(DatosCliente d) {
        List<SolicitudAveria> todas = new ArrayList<>(d.solicitudes());
        todas.sort(Comparator.comparing(SolicitudAveria::getFechaCreacion,
            Comparator.nullsLast(Comparator.reverseOrder())));

        long activas = todas.stream().filter(s -> !s.getEstado().esTerminal()).count();
        long conPresupuestos = todas.stream().filter(s -> s.getEstado() == EstadoSolicitud.PRESUPUESTADA).count();
        long completadas = todas.stream().filter(s -> s.getEstado() == EstadoSolicitud.FINALIZADO
            || s.getEstado() == EstadoSolicitud.PAGADO).count();
        kpiActivas.setValor(String.valueOf(activas));
        kpiActivas.setSubtitulo(conPresupuestos + " con presupuestos por revisar");
        kpiCompletadas.setValor(String.valueOf(completadas));
        kpiCompletadas.setSubtitulo("En total");

        LocalDate hoy = LocalDate.now();
        List<Cita> proximas = d.citas().stream()
            .filter(c -> c.getEstado() == EstadoCita.PROGRAMADA && !c.getFechaIntervencion().isBefore(hoy))
            .sorted(Comparator.comparing(Cita::getFechaIntervencion).thenComparing(Cita::getHoraInicio))
            .toList();
        kpiCitas.setValor(String.valueOf(proximas.size()));
        if (proximas.isEmpty()) {
            kpiCitas.setSubtitulo("Sin citas programadas");
        } else {
            Cita c = proximas.get(0);
            LocalTime h = c.getHoraInicio();
            kpiCitas.setSubtitulo(Formato.diaCorto(c.getFechaIntervencion()) + " · " + h);
        }

        mostrarBanner(todas, d);

        List<Object[]> filas = new ArrayList<>();
        for (SolicitudAveria s : todas.stream().limit(MAX_FILAS).toList()) {
            filas.add(new Object[] {"#" + s.getIdSolicitud(), s.getTitulo(), d.nombreVivienda(s.getIdVivienda()),
                s.getUrgencia(), s.getEstado(), d.numeroPresupuestos(s.getIdSolicitud()),
                Formato.fecha(s.getFechaCreacion()), s});
        }
        tabla.setFilas(filas);
        ajustarAltura(tabla, filas.size(), false);
        lblRegistros.setText(todas.size() + (todas.size() == 1 ? " registro" : " registros"));
        contenido.revalidate();
    }

    private void mostrarBanner(List<SolicitudAveria> todas, DatosCliente d) {
        zonaBanner.removeAll();
        SolicitudAveria con = todas.stream().filter(s -> s.getEstado() == EstadoSolicitud.PRESUPUESTADA)
            .findFirst().orElse(null);
        if (con != null) {
            List<PresupuestoConProfesionalDTO> lista = d.presupuestos().getOrDefault(con.getIdSolicitud(), List.of());
            BigDecimal minimo = lista.stream().map(p -> p.presupuesto().getImporteTotal())
                .filter(i -> i != null).min(Comparator.naturalOrder()).orElse(null);
            String detalle = con.getTitulo() + " · " + d.nombreVivienda(con.getIdVivienda())
                + (minimo == null ? "" : " · desde " + Formato.euros(minimo));
            Caja banner = Caja.azul(new BorderLayout(14, 0));
            banner.add(new javax.swing.JLabel(Iconos.documento(28, Tema::acento)), BorderLayout.WEST);
            JPanel textos = new JPanel();
            textos.setOpaque(false);
            textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
            textos.add(new Etiqueta("Has recibido " + lista.size() + (lista.size() == 1 ? " presupuesto"
                : " presupuestos") + " para la solicitud #" + con.getIdSolicitud(), Etiqueta.Estilo.NEGRITA));
            textos.add(Etiqueta.tenue(detalle));
            banner.add(textos, BorderLayout.CENTER);
            JButton comparar = new JButton("Comparar");
            Formato.primario(comparar);
            comparar.addActionListener(e -> nav.irA("comparador", con.getIdSolicitud()));
            banner.add(comparar, BorderLayout.EAST);
            banner.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
            banner.setAlignmentX(LEFT_ALIGNMENT);
            zonaBanner.add(banner);
        }
        zonaBanner.revalidate();
        zonaBanner.repaint();
    }
}
