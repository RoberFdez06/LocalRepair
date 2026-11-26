package com.localrepair.views.cliente;

import com.localrepair.controllers.Resultado;
import com.localrepair.dto.PresupuestoConProfesionalDTO;
import com.localrepair.dto.RecomendacionDTO;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Vivienda;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.Navegador;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.InsigniaEstado;
import com.localrepair.views.components.InsigniaUrgencia;
import com.localrepair.views.components.Tarjeta;
import com.localrepair.views.components.TarjetaPresupuesto;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.TextoAjustable;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

/** V-05: comparador de presupuestos en tarjetas de una solicitud (CU-06). */
public class PanelComparador extends PanelPagina {
    private final ContextoApp ctx;
    private final Navegador nav;
    private final JPanel filaEstado = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
    private final Etiqueta lblSeccion = Etiqueta.seccion("PRESUPUESTOS RECIBIDOS");
    private final JPanel rejilla = new JPanel(new GridLayout(0, 2, 16, 16));
    private final JPanel vacio = new JPanel();
    private final Etiqueta lblRecomendados = Etiqueta.seccion("TÉCNICOS RECOMENDADOS PARA TU AVERÍA");
    private final JPanel panelRecomendados = new JPanel(new GridLayout(1, 0, 16, 0));
    private SolicitudAveria solicitud;
    private String nombreCategoria = "";

    public PanelComparador(ContextoApp ctx, Navegador nav) {
        super("Comparador de presupuestos", "Elige la propuesta que mejor te encaje.");
        this.ctx = ctx;
        this.nav = nav;
        construir();
    }

    private void construir() {
        JButton btnVolver = new JButton("Volver");
        btnVolver.addActionListener(e -> volver());
        setAcciones(btnVolver);
        // Esc vuelve a la lista (RNF-13).
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("ESCAPE"), "volver");
        getActionMap().put("volver", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                volver();
            }
        });

        filaEstado.setOpaque(false);
        filaEstado.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        agregar(filaEstado);
        espacio(16);
        lblRecomendados.setVisible(false);
        agregar(lblRecomendados);
        espacio(8);
        panelRecomendados.setOpaque(false);
        panelRecomendados.setVisible(false);
        agregar(panelRecomendados);
        espacio(16);
        agregar(lblSeccion);
        espacio(8);
        rejilla.setOpaque(false);
        agregar(rejilla);
        vacio.setOpaque(false);
        vacio.setLayout(new BoxLayout(vacio, BoxLayout.Y_AXIS));
        vacio.setVisible(false);
        agregar(vacio);
    }

    private void volver() {
        nav.irA("presupuestos");
    }

    @Override
    public void alMostrarse(Object parametro) {
        if (!(parametro instanceof Integer idSolicitud)) {
            return;
        }
        TareaAsync.ejecutar(this, "Cargando presupuestos...", () -> {
            var rSol = ctx.cliente().obtenerSolicitud(idSolicitud);
            if (rSol.esFallo()) {
                return Resultado.<Object[]>error(rSol.mensaje());
            }
            var rPre = ctx.cliente().compararPresupuestos(idSolicitud);
            if (rPre.esFallo()) {
                return Resultado.<Object[]>error(rPre.mensaje());
            }
            var rViv = ctx.cliente().listarViviendas();
            var rCat = ctx.cliente().listarCategorias();
            return Resultado.ok(new Object[] {rSol.valor(), rPre.valor(),
                rViv.ok() ? rViv.valor() : List.<Vivienda>of(), rCat.ok() ? rCat.valor() : List.<CategoriaServicio>of()});
        }, r -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                nav.irA("presupuestos");
                return;
            }
            @SuppressWarnings("unchecked")
            List<PresupuestoConProfesionalDTO> lista = (List<PresupuestoConProfesionalDTO>) r.valor()[1];
            @SuppressWarnings("unchecked")
            List<Vivienda> viviendas = (List<Vivienda>) r.valor()[2];
            @SuppressWarnings("unchecked")
            List<CategoriaServicio> categorias = (List<CategoriaServicio>) r.valor()[3];
            mostrar((SolicitudAveria) r.valor()[0], lista, viviendas, categorias);
        });
    }

    private void mostrar(SolicitudAveria s, List<PresupuestoConProfesionalDTO> lista, List<Vivienda> viviendas,
                         List<CategoriaServicio> categorias) {
        this.solicitud = s;
        String vivienda = viviendas.stream().filter(v -> v.getIdVivienda() == s.getIdVivienda())
            .map(Vivienda::getAlias).findFirst().orElse("-");
        nombreCategoria = categorias.stream().filter(c -> c.getIdCategoria() == s.getIdCategoria())
            .map(CategoriaServicio::getNombreCategoria).findFirst().orElse("");
        setTitulo("Solicitud #" + s.getIdSolicitud() + ": " + s.getTitulo() + " — " + vivienda);
        setSubtitulo(" ");

        filaEstado.removeAll();
        filaEstado.add(Etiqueta.tenue("Urgencia:"));
        filaEstado.add(new InsigniaUrgencia(s.getUrgencia()));
        filaEstado.add(Etiqueta.tenue("Estado:"));
        filaEstado.add(new InsigniaEstado(s.getEstado()));
        filaEstado.add(Etiqueta.tenue("Creada: " + Formato.fecha(s.getFechaCreacion())));
        filaEstado.revalidate();
        filaEstado.repaint();

        lblSeccion.setText("PRESUPUESTOS RECIBIDOS (" + lista.size() + ")");
        rejilla.removeAll();
        vacio.removeAll();
        BigDecimal mejor = lista.stream().filter(p -> p.presupuesto().getEstado() == EstadoPresupuesto.EMITIDO)
            .map(p -> p.presupuesto().getImporteTotal()).min(Comparator.naturalOrder()).orElse(null);
        boolean yaAceptado = lista.stream().anyMatch(p -> p.presupuesto().getEstado() == EstadoPresupuesto.ACEPTADO);
        for (PresupuestoConProfesionalDTO dto : lista) {
            rejilla.add(crearTarjeta(dto, mejor, yaAceptado));
        }
        if (lista.isEmpty()) {
            vacio.add(Etiqueta.tenue("Todavía no has recibido presupuestos. Te avisaremos cuando llegue el primero."));
        }
        vacio.setVisible(lista.isEmpty());
        rejilla.setVisible(!lista.isEmpty());
        contenido.revalidate();
        contenido.repaint();
        cargarRecomendados(s);
    }

    /** RF-20: los 3 técnicos mejor puntuados. Solo se muestran mientras la solicitud sigue sin cita. */
    private void cargarRecomendados(SolicitudAveria s) {
        lblRecomendados.setVisible(false);
        panelRecomendados.setVisible(false);
        panelRecomendados.removeAll();
        boolean sinCita = s.getEstado() == EstadoSolicitud.SOLICITUD_ABIERTA
            || s.getEstado() == EstadoSolicitud.PRESUPUESTADA;
        if (!sinCita) {
            return;
        }
        TareaAsync.ejecutarSilencioso(() -> ctx.cliente().recomendarProfesionales(s.getIdSolicitud()), r -> {
            if (r.esFallo() || r.valor().isEmpty() || solicitud != s) {
                return;
            }
            for (RecomendacionDTO rec : r.valor()) {
                panelRecomendados.add(crearTarjetaRecomendado(rec));
            }
            lblRecomendados.setVisible(true);
            panelRecomendados.setVisible(true);
            contenido.revalidate();
            contenido.repaint();
        });
    }

    private JPanel crearTarjetaRecomendado(RecomendacionDTO rec) {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 6));
        JPanel datos = new JPanel();
        datos.setOpaque(false);
        datos.setLayout(new BoxLayout(datos, BoxLayout.Y_AXIS));
        datos.add(new Etiqueta(rec.nombreProfesional(), Etiqueta.Estilo.NEGRITA));
        String media = rec.puntuacionMedia() == null || rec.puntuacionMedia().signum() == 0
            ? "Sin valoraciones" : "Valoración media " + rec.puntuacionMedia().setScale(1, RoundingMode.HALF_UP) + " de 5";
        datos.add(Etiqueta.tenue(media));
        datos.add(Etiqueta.tenue("Distancia aproximada: " + Math.round(rec.distanciaKm()) + " km"));
        datos.add(Etiqueta.tenue("Puntuación: " + rec.puntuacionCalculada() + " de 100"));
        t.add(datos, BorderLayout.CENTER);
        t.add(new TextoAjustable(rec.motivo(), Etiqueta.Estilo.PEQUENA), BorderLayout.SOUTH);
        return t;
    }

    private JPanel crearTarjeta(PresupuestoConProfesionalDTO dto, BigDecimal mejor, boolean yaAceptado) {
        Presupuesto p = dto.presupuesto();
        boolean emitido = p.getEstado() == EstadoPresupuesto.EMITIDO;
        boolean esMejor = emitido && mejor != null && mejor.compareTo(p.getImporteTotal()) == 0;
        TarjetaPresupuesto tarjeta = new TarjetaPresupuesto(dto, esMejor, () -> verDetalle(dto),
            () -> aceptar(dto));
        tarjeta.mostrarAcreditado(nombreCategoria.isEmpty() ? "la categoría de la avería" : nombreCategoria);
        boolean aceptable = emitido && !p.estaCaducado() && !yaAceptado;
        tarjeta.setAccionesActivas(aceptable);

        JPanel envoltorio = new JPanel(new BorderLayout(0, 4));
        envoltorio.setOpaque(false);
        if (!emitido || p.estaCaducado()) {
            JPanel estado = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            estado.setOpaque(false);
            estado.add(new InsigniaEstado(p.estaCaducado() && emitido ? EstadoPresupuesto.CADUCADO : p.getEstado()));
            envoltorio.add(estado, BorderLayout.NORTH);
        }
        envoltorio.add(tarjeta, BorderLayout.CENTER);
        return envoltorio;
    }

    private void verDetalle(PresupuestoConProfesionalDTO dto) {
        Presupuesto p = dto.presupuesto();
        BigDecimal manoObra = p.getHorasEstimadas().multiply(p.getTarifaHoraAplicada());
        String descripcion = p.getDescripcion() == null || p.getDescripcion().isBlank()
            ? "Sin descripción." : Formato.escapar(p.getDescripcion()).replace("\n", "<br>");
        String html = "<html><body style='width:340px'><b>" + Formato.escapar(dto.nombreProfesional()) + "</b><br><br>"
            + "Mano de obra: " + p.getHorasEstimadas().stripTrailingZeros().toPlainString() + " h × "
            + Formato.euros(p.getTarifaHoraAplicada()) + " = " + Formato.euros(manoObra) + "<br>"
            + "Materiales: " + Formato.euros(p.getCosteMateriales()) + "<br>"
            + "<b>Importe total: " + Formato.euros(p.getImporteTotal()) + "</b><br>"
            + "Comisión de plataforma incluida: " + Formato.euros(p.getComisionPlataforma()) + "<br><br>"
            + "Emitido: " + Formato.fecha(p.getFechaEmision()) + " · Válido hasta: "
            + Formato.fecha(p.getFechaCaducidad()) + "<br><br>" + descripcion + "</body></html>";
        Dialogos.info(this, "Detalle del presupuesto", html);
    }

    private void aceptar(PresupuestoConProfesionalDTO dto) {
        nav.irA("agendar", new ParametroAgenda(dto, solicitud));
    }
}
