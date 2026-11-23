package com.localrepair.views.admin;

import com.localrepair.views.components.Scroll;
import com.localrepair.views.components.TextosEnum;
import com.localrepair.dto.MetricasDashboardDTO;
import com.localrepair.enums.TipoOperacionIA;
import com.localrepair.models.AuditoriaIA;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.PanelNavegable;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.TablaFiltrable;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tarjeta;
import com.localrepair.views.components.TarjetaKpi;
import com.localrepair.views.components.Tema;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/** V-14 Analitica de negocio y auditoria de la IA (CU-25). Solo habla con AdminController. */
public class PanelDashboard extends PanelNavegable {
    private static final int LIMITE_AUDITORIA = 50;
    private static final int MAX_ZONAS = 10;
    private static final Locale ES = new Locale("es", "ES");

    private final ContextoApp contexto;
    private final Etiqueta subtitulo = Etiqueta.tenue("Actividad global de la plataforma y calidad de las "
        + "inferencias de la IA.");
    private final TarjetaKpi kpiFacturacion = new TarjetaKpi("Facturación total", "-", "Pagos registrados",
        Iconos.grafica(18, Tema::textoTenue));
    private final TarjetaKpi kpiComisiones = new TarjetaKpi("Comisiones acumuladas", "-", "Cobradas por la plataforma",
        Iconos.escudo(18, Tema::textoTenue));
    private final TarjetaKpi kpiAverias = new TarjetaKpi("Averías registradas", "-", "Suma de las averías por zona",
        Iconos.portapapeles(18, Tema::textoTenue));
    private final TarjetaKpi kpiTiempo = new TarjetaKpi("Tiempo medio de resolución", "-",
        "Desde la solicitud hasta el cierre", Iconos.reloj(18, Tema::textoTenue));
    private final BarrasZona barras = new BarrasZona();
    private final Etiqueta zonasVacio = Etiqueta.tenue("Aún no hay averías registradas por zona.");
    private final Etiqueta tasa = new Etiqueta("Datos anonimizados · tasa de aceptación: sin datos",
        Iconos.escudo(16, Tema::textoTenue), Etiqueta.Estilo.TENUE);
    private final Etiqueta iaVacio = Etiqueta.tenue("Aún no hay interacciones con el asistente.");
    private final TablaFiltrable tablaIA = new TablaFiltrable("ID", "Fecha", "Módulo", "Entrada (anonimizada)",
        "Inferencia", "Latencia", "Aceptado");

    public PanelDashboard(ContextoApp contexto) {
        this.contexto = contexto;
        setLayout(new BorderLayout());
        JPanel pagina = new JPanel();
        pagina.setOpaque(false);
        pagina.setLayout(new BoxLayout(pagina, BoxLayout.Y_AXIS));
        pagina.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JComponent cabecera = CeldasAdmin.cabecera(
            "Analítica de negocio", subtitulo);
        pagina.add(izq(cabecera));

        JPanel kpis = new JPanel(new GridLayout(1, 4, 12, 0));
        kpis.setOpaque(false);
        kpis.add(kpiFacturacion);
        kpis.add(kpiComisiones);
        kpis.add(kpiAverias);
        kpis.add(kpiTiempo);
        pagina.add(izq(kpis));
        pagina.add(Box.createVerticalStrut(12));

        pagina.add(alturaLibre(crearTarjetaZonas()));
        pagina.add(Box.createVerticalStrut(12));
        pagina.add(izq(crearTarjetaAuditoria()));

        JScrollPane scroll = new JScrollPane(pagina);
        Scroll.configurar(scroll);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        add(scroll, BorderLayout.CENTER);
    }

    private JComponent crearTarjetaZonas() {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 10));
        t.add(Etiqueta.seccion("VOLUMEN DE AVERÍAS POR ZONA"), BorderLayout.NORTH);
        JPanel centro = new JPanel(new BorderLayout());
        centro.setOpaque(false);
        centro.add(barras, BorderLayout.CENTER);
        centro.add(zonasVacio, BorderLayout.NORTH);
        zonasVacio.setVisible(false);
        t.add(centro, BorderLayout.CENTER);
        return t;
    }

    private JComponent crearTarjetaAuditoria() {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 10));
        JPanel cab = new JPanel(new BorderLayout());
        cab.setOpaque(false);
        cab.add(Etiqueta.seccion("AUDITORÍA DE INTERACCIONES CON LA IA"), BorderLayout.WEST);
        cab.add(tasa, BorderLayout.EAST);
        t.add(cab, BorderLayout.NORTH);

        tablaIA.setPlaceholderFiltro("Filtrar interacciones...");
        tablaIA.setAnchoColumna(0, 70);
        tablaIA.setAnchoColumna(1, 120);
        tablaIA.setAnchoColumna(2, 140);
        tablaIA.setAnchoColumna(3, 240);
        tablaIA.setAnchoColumna(4, 200);
        tablaIA.setAnchoColumna(5, 80);
        tablaIA.setAnchoColumna(6, 110);
        tablaIA.setRenderer(6, CeldasAdmin.rendererEstado());
        tablaIA.setPreferredSize(new Dimension(600, 280));

        JPanel centro = new JPanel(new BorderLayout(0, 6));
        centro.setOpaque(false);
        centro.add(iaVacio, BorderLayout.NORTH);
        centro.add(tablaIA, BorderLayout.CENTER);
        t.add(centro, BorderLayout.CENTER);
        return t;
    }

    /** Como izq, pero el alto maximo sigue al contenido (el numero de zonas cambia al cargar). */
    private static JComponent alturaLibre(JComponent contenido) {
        JPanel p = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.add(contenido, BorderLayout.CENTER);
        return p;
    }

    private static JComponent izq(JComponent c) {
        c.setAlignmentX(LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return c;
    }

    @Override
    public void alMostrarse(Object parametro) {
        TareaAsync.ejecutar(this, "Cargando métricas...", contexto.admin()::obtenerMetricas, rm -> {
            if (!rm.ok()) {
                Dialogos.error(this, rm.mensaje());
                return;
            }
            mostrarMetricas(rm.valor());
            TareaAsync.ejecutarSilencioso(() -> contexto.admin().listarAuditoriaIA(LIMITE_AUDITORIA), ra ->
                TareaAsync.ejecutarSilencioso(contexto.admin()::tasaAceptacion, rt -> {
                    if (!ra.ok()) {
                        Dialogos.error(this, ra.mensaje());
                        return;
                    }
                    mostrarAuditoria(ra.valor(), rt.ok() ? rt.valor() : null);
                }));
        });
    }

    private void mostrarMetricas(MetricasDashboardDTO m) {
        kpiFacturacion.setValor(euros(m.facturacionTotal()));
        kpiComisiones.setValor(euros(m.comisionesTotal()));
        int total = m.incidenciasPorZona() == null ? 0
            : m.incidenciasPorZona().values().stream().mapToInt(Integer::intValue).sum();
        kpiAverias.setValor(String.valueOf(total));
        kpiTiempo.setValor(duracion(m.tiempoMedioResolucionHoras()));
        barras.setDatos(m.incidenciasPorZona());
        zonasVacio.setVisible(total == 0);
    }

    private void mostrarAuditoria(List<AuditoriaIA> lista, Double tasaPorcentaje) {
        List<Object[]> filas = new ArrayList<>();
        for (AuditoriaIA a : lista) {
            filas.add(new Object[] {"IA-" + a.getIdAuditoria(), CeldasAdmin.fecha(a.getFechaRegistro()),
                modulo(a.getTipoOperacion()), recortar(a.getPromptAnonimizado(), 60),
                recortar(a.getRespuestaIa(), 50),
                a.getLatenciaMs() == null ? "-" : a.getLatenciaMs() + " ms",
                a.isAceptadoPorUsuario()
                    ? new CeldasAdmin.EstadoCelda("Aceptado", Tema::verde)
                    : new CeldasAdmin.EstadoCelda("Rechazado", Tema::rojoUrgencia)});
        }
        tablaIA.setFilas(filas);
        iaVacio.setVisible(filas.isEmpty());
        if (filas.isEmpty() || tasaPorcentaje == null) {
            tasa.setText("Datos anonimizados · tasa de aceptación: sin datos");
        } else {
            tasa.setText("Datos anonimizados · tasa de aceptación: " + Math.round(tasaPorcentaje) + " %");
        }
    }

    private static String modulo(TipoOperacionIA tipo) {
        if (tipo == null) {
            return "-";
        }
        return switch (tipo) {
            case TRIAJE -> "Triaje de avería";
            case MATCHING -> "Recomendación de técnicos";
            case REDACCION_PRESUPUESTO -> "Redacción de presupuesto";
            case SERVIBOT -> "ServiBot";
        };
    }

    private static String recortar(String t, int max) {
        if (t == null) {
            return "";
        }
        String limpio = t.replace('\n', ' ').trim();
        return limpio.length() > max ? limpio.substring(0, max - 3) + "..." : limpio;
    }

    private static String euros(BigDecimal importe) {
        return NumberFormat.getCurrencyInstance(ES).format(importe == null ? BigDecimal.ZERO : importe);
    }

    private static String duracion(double horas) {
        if (horas <= 0) {
            return "Sin datos";
        }
        if (horas < 1) {
            return Math.round(horas * 60) + " min";
        }
        if (horas < 48) {
            return String.format(ES, "%.1f h", horas);
        }
        return String.format(ES, "%.1f días", horas / 24);
    }

    /** Barras horizontales: zona, barra proporcional y valor. Ordenadas de mayor a menor. */
    private static final class BarrasZona extends JComponent {
        private static final int ALTO_FILA = 30;
        private List<Map.Entry<String, Integer>> datos = List.of();

        void setDatos(Map<String, Integer> mapa) {
            if (mapa == null) {
                datos = List.of();
            } else {
                datos = mapa.entrySet().stream()
                    .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                    .limit(MAX_ZONAS).toList();
            }
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(400, Math.max(1, datos.size()) * ALTO_FILA + 4);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            int max = datos.stream().mapToInt(Map.Entry::getValue).max().orElse(1);
            int anchoEtiqueta = 120;
            int anchoValor = 40;
            int x0 = anchoEtiqueta + 8;
            int ancho = Math.max(10, getWidth() - x0 - anchoValor - 8);
            for (int i = 0; i < datos.size(); i++) {
                int y = i * ALTO_FILA + 2;
                int base = y + (ALTO_FILA + fm.getAscent() - fm.getDescent()) / 2 - 2;
                g.setColor(Tema.texto());
                g.drawString(recortarA(datos.get(i).getKey(), fm, anchoEtiqueta), 0, base);
                g.setColor(Tema.fondo());
                g.fill(new RoundRectangle2D.Double(x0, y + 6, ancho, ALTO_FILA - 14, Tema.RADIO, Tema.RADIO));
                int valor = datos.get(i).getValue();
                int largo = Math.max(4, (int) ((double) valor / Math.max(1, max) * ancho));
                g.setColor(Tema.AZUL);
                g.fill(new RoundRectangle2D.Double(x0, y + 6, largo, ALTO_FILA - 14, Tema.RADIO, Tema.RADIO));
                g.setColor(Tema.textoTenue());
                g.drawString(String.valueOf(valor), x0 + ancho + 10, base);
            }
            g.dispose();
        }

        private static String recortarA(String texto, FontMetrics fm, int ancho) {
            String t = texto == null ? "" : texto;
            while (t.length() > 1 && fm.stringWidth(t) > ancho) {
                t = t.substring(0, t.length() - 2) + "…";
            }
            return t;
        }
    }
}
