package com.localrepair.views.profesional;

import com.localrepair.views.components.TextosEnum;
import com.localrepair.controllers.ProfesionalController;
import com.localrepair.controllers.Resultado;
import com.localrepair.dto.ContactoObraDTO;
import com.localrepair.enums.EstadoCita;
import com.localrepair.models.Cita;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.Navegador;
import com.localrepair.views.PanelNavegable;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.InsigniaEstado;
import com.localrepair.views.components.Pastilla;
import com.localrepair.views.components.TablaFiltrable;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Tarjeta;
import com.localrepair.views.components.Tema;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import com.localrepair.views.components.CalendarioMes;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.Set;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

/** V-10. Agenda diaria del profesional: linea horaria, tabla de citas y hoja de ruta. */
public class PanelAgenda extends PanelNavegable {
    private static final Locale ES = new Locale("es", "ES");
    private static final DateTimeFormatter FORMATO_TITULO = DateTimeFormatter.ofPattern("EEEE, dd/MM/yyyy", ES);
    private static final DateTimeFormatter FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final LocalTime INICIO_JORNADA = ProfesionalController.INICIO_JORNADA;
    private static final LocalTime FIN_JORNADA = ProfesionalController.FIN_JORNADA;
    private static final int COLUMNA_ACCION = 3;

    /** Una cita con los datos de su solicitud (puede ser null si no se pudo leer). */
    private record CitaDelDia(Cita cita, SolicitudAveria solicitud, ContactoObraDTO contacto) {
        int idSolicitud() {
            return solicitud == null ? 0 : solicitud.getIdSolicitud();
        }

        String nombreCliente() {
            return contacto == null ? "-" : contacto.nombreCompleto();
        }

        String telefono() {
            return contacto == null || vacio(contacto.telefono()) ? "-" : contacto.telefono();
        }

        String direccion() {
            return contacto == null ? "-" : contacto.direccionCompleta();
        }

        String notas() {
            return contacto == null || vacio(contacto.notasAcceso()) ? "-" : contacto.notasAcceso();
        }

        private static boolean vacio(String t) {
            return t == null || t.isBlank();
        }
    }

    /** Celda de cliente y direccion: la segunda linea es el titulo de la avería (la direccion no llega al controlador). */
    private record CeldaCliente(String cliente, String detalle, int idSolicitud) {
        @Override
        public String toString() {
            return cliente + " " + detalle;
        }
    }

    private final ProfesionalController controlador;
    private final Navegador navegador;
    private final Etiqueta lblTitulo = Etiqueta.titulo("Agenda de trabajo");
    private final LineaHoraria lineaHoraria = new LineaHoraria();
    private final TablaFiltrable tabla = new TablaFiltrable("TRAMO HORARIO", "CLIENTE / DIRECCIÓN", "ESTADO CITA", "");
    private final JPanel listaRuta = new JPanel();
    private LocalDate fecha = LocalDate.now();
    private static final String VISTA_MES = "mes";
    private static final String VISTA_DIA = "dia";
    private final CardLayout cartas = new CardLayout();
    private final CalendarioMes calendario = new CalendarioMes();

    public PanelAgenda(ContextoApp contexto, Navegador navegador) {
        this.controlador = contexto.profesional();
        this.navegador = navegador;
        setLayout(cartas);
        add(crearVistaMes(), VISTA_MES);
        add(crearVistaDia(), VISTA_DIA);
        cartas.show(this, VISTA_MES);
    }

    private JPanel crearVistaMes() {
        calendario.setPermitirPasados(true);
        calendario.setAlSeleccionar(this::abrirDia);
        calendario.setAlCambiarMes(this::cargarMes);
        Tarjeta tarjeta = new Tarjeta(new BorderLayout(0, 12));
        tarjeta.add(calendario, BorderLayout.CENTER);
        tarjeta.add(Etiqueta.tenue("Contorno azul: hoy. Punto verde: día con citas. Pulsa un día para ver sus horas."),
            BorderLayout.SOUTH);
        JPanel vista = new JPanel(new BorderLayout(0, 14));
        vista.setBorder(BorderFactory.createEmptyBorder(24, 28, 20, 28));
        vista.add(AyudaVista.cabecera(Etiqueta.titulo("Mi agenda"),
            Etiqueta.tenue("Elige un día del mes para ver tus citas."), null), BorderLayout.NORTH);
        JPanel centro = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        centro.setOpaque(false);
        tarjeta.setPreferredSize(new Dimension(520, 440));
        centro.add(tarjeta);
        vista.add(centro, BorderLayout.CENTER);
        JPanel envoltorio = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        envoltorio.setOpaque(false);
        envoltorio.add(new CajaAviso(Tema::verde, Iconos.checkCirculo(18, Tema::verde),
            "Prevención de solapamientos activa", null));
        vista.add(envoltorio, BorderLayout.SOUTH);
        return vista;
    }

    private JPanel crearVistaDia() {
        JPanel vista = new JPanel(new BorderLayout(0, 14));
        vista.setBorder(BorderFactory.createEmptyBorder(24, 28, 20, 28));
        JButton volver = AyudaVista.boton("Volver al mes", false);
        volver.setIcon(Iconos.flechaIzquierda(14, Tema::texto));
        volver.addActionListener(e -> volverAlMes());
        JPanel arriba = new JPanel(new BorderLayout(0, 14));
        arriba.setOpaque(false);
        arriba.add(AyudaVista.cabecera(lblTitulo, Etiqueta.tenue(" "), volver),
            BorderLayout.NORTH);
        arriba.add(crearNavegacionDias(), BorderLayout.CENTER);
        Tarjeta tarjetaLinea = new Tarjeta(new BorderLayout());
        tarjetaLinea.add(lineaHoraria, BorderLayout.CENTER);
        JPanel bloqueSuperior = new JPanel(new BorderLayout(0, 14));
        bloqueSuperior.setOpaque(false);
        bloqueSuperior.add(arriba, BorderLayout.NORTH);
        bloqueSuperior.add(tarjetaLinea, BorderLayout.CENTER);
        vista.add(bloqueSuperior, BorderLayout.NORTH);

        vista.add(crearCuerpo(), BorderLayout.CENTER);
        JPanel envoltorio = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        envoltorio.setOpaque(false);
        envoltorio.add(new CajaAviso(Tema::verde, Iconos.checkCirculo(18, Tema::verde),
            "Prevención de solapamientos activa", null));
        vista.add(envoltorio, BorderLayout.SOUTH);
        return vista;
    }

    private JPanel crearNavegacionDias() {
        JPanel fila = new JPanel(new BorderLayout());
        fila.setOpaque(false);
        JButton anterior = AyudaVista.boton("Día anterior", false);
        anterior.setIcon(Iconos.flechaIzquierda(14, Tema::texto));
        JButton hoy = AyudaVista.boton("Hoy", true);
        JButton siguiente = AyudaVista.boton("Día siguiente", false);
        siguiente.setIcon(Iconos.flecha(14, Tema::texto));
        siguiente.setHorizontalTextPosition(JButton.LEADING);
        anterior.addActionListener(e -> cambiarDia(fecha.minusDays(1)));
        hoy.addActionListener(e -> cambiarDia(LocalDate.now()));
        siguiente.addActionListener(e -> cambiarDia(fecha.plusDays(1)));
        fila.add(anterior, BorderLayout.WEST);
        fila.add(hoy, BorderLayout.CENTER);
        fila.add(siguiente, BorderLayout.EAST);
        // El boton Hoy no ocupa todo el centro.
        JPanel centro = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        centro.setOpaque(false);
        centro.add(hoy);
        fila.remove(hoy);
        fila.add(centro, BorderLayout.CENTER);
        return fila;
    }

    private JPanel crearCuerpo() {
        tabla.ocultarFiltro();
        tabla.getTabla().setRowHeight(64);
        tabla.setAnchoColumna(0, 130);
        tabla.setAnchoColumna(1, 240);
        tabla.setAnchoColumna(2, 130);
        tabla.setAnchoColumna(3, 130);
        tabla.setRenderer(1, new RendererCliente());
        tabla.setRenderer(2, new RendererEstadoCita());
        tabla.setRenderer(COLUMNA_ACCION, new RendererAccion());
        tabla.setAlDobleClic(fila -> abrirSeguimiento(fila));
        tabla.getTabla().addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                JTable t = tabla.getTabla();
                int fila = t.rowAtPoint(e.getPoint());
                if (fila >= 0 && t.columnAtPoint(e.getPoint()) == COLUMNA_ACCION) {
                    t.setRowSelectionInterval(fila, fila);
                    abrirSeguimiento(tabla.filaSeleccionada());
                }
            }
        });

        Tarjeta ruta = new Tarjeta(new BorderLayout(0, 10));
        ruta.setPreferredSize(new Dimension(340, 10));
        ruta.add(AyudaVista.seccion("Hoja de ruta recomendada"), BorderLayout.NORTH);
        listaRuta.setOpaque(false);
        listaRuta.setLayout(new BoxLayout(listaRuta, BoxLayout.Y_AXIS));
        JPanel envol = new JPanel(new BorderLayout());
        envol.setOpaque(false);
        envol.add(listaRuta, BorderLayout.NORTH);
        ruta.add(envol, BorderLayout.CENTER);

        JPanel cuerpo = new JPanel(new BorderLayout(16, 0));
        cuerpo.setOpaque(false);
        cuerpo.add(tabla, BorderLayout.CENTER);
        cuerpo.add(ruta, BorderLayout.EAST);
        return cuerpo;
    }

    // ---- Datos ----

    @Override
    public void alMostrarse(Object parametro) {
        if (parametro instanceof LocalDate f) {
            abrirDia(f);
            return;
        }
        cartas.show(this, VISTA_MES);
        cargarMes(calendario.getMes());
    }

    private void abrirDia(LocalDate dia) {
        fecha = dia;
        cartas.show(this, VISTA_DIA);
        cargar();
    }

    private void volverAlMes() {
        calendario.seleccionar(fecha);
        cartas.show(this, VISTA_MES);
        cargarMes(YearMonth.from(fecha));
    }

    /** Trae las citas de todo el mes de una vez y marca los dias que tienen alguna. */
    private void cargarMes(YearMonth mes) {
        TareaAsync.ejecutar(this, "Cargando agenda...", () -> controlador.miAgendaMes(mes), r -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            if (!mes.equals(calendario.getMes())) {
                return;
            }
            Set<LocalDate> dias = new HashSet<>();
            for (Cita c : r.valor()) {
                if (c.getEstado() != EstadoCita.CANCELADA) {
                    dias.add(c.getFechaIntervencion());
                }
            }
            calendario.setDiasMarcados(dias);
        });
    }

    private void cambiarDia(LocalDate nueva) {
        fecha = nueva;
        cargar();
    }

    private void cargar() {
        LocalDate dia = fecha;
        lblTitulo.setText("Agenda de trabajo — " + dia.format(FORMATO_TITULO));
        TareaAsync.ejecutar(this, "Cargando agenda...", () -> {
            Resultado<List<Cita>> citas = controlador.miAgenda(dia);
            if (citas.esFallo()) {
                return Resultado.<List<CitaDelDia>>error(citas.mensaje());
            }
            // La cita no trae el id de solicitud: se obtiene por su presupuesto.
            Map<Integer, Integer> solicitudDePresupuesto = new HashMap<>();
            Resultado<List<Presupuesto>> presupuestos = controlador.misPresupuestos();
            if (presupuestos.ok()) {
                for (Presupuesto p : presupuestos.valor()) {
                    solicitudDePresupuesto.put(p.getIdPresupuesto(), p.getIdSolicitud());
                }
            }
            Resultado<Map<Integer, ContactoObraDTO>> contactosRes = controlador.contactosDeCitas(citas.valor());
            Map<Integer, ContactoObraDTO> contactos = contactosRes.ok() ? contactosRes.valor() : Map.of();
            List<CitaDelDia> resultado = new ArrayList<>();
            for (Cita c : citas.valor()) {
                Integer idSolicitud = solicitudDePresupuesto.get(c.getIdPresupuesto());
                SolicitudAveria s = idSolicitud == null ? null : controlador.obtenerSolicitud(idSolicitud).valor();
                resultado.add(new CitaDelDia(c, s, contactos.get(c.getIdCita())));
            }
            resultado.sort(Comparator.comparing(c -> c.cita().getHoraInicio()));
            return Resultado.ok(resultado);
        }, r -> {
            if (!dia.equals(fecha)) {
                return;
            }
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                pintar(List.of());
                return;
            }
            pintar(r.valor());
        });
    }

    private void pintar(List<CitaDelDia> citas) {
        List<CitaDelDia> activas = citas.stream().filter(c -> c.cita().getEstado() != EstadoCita.CANCELADA).toList();
        lineaHoraria.setCitas(activas);

        List<Object[]> filas = new ArrayList<>();
        LocalTime cursor = INICIO_JORNADA;
        for (CitaDelDia c : activas) {
            LocalTime ini = c.cita().getHoraInicio();
            if (ini.isAfter(cursor)) {
                filas.add(filaLibre(cursor, ini));
            }
            String cliente = c.nombreCliente();
            String titulo = c.solicitud() == null ? "Presupuesto #" + c.cita().getIdPresupuesto()
                : c.solicitud().getTitulo();
            String detalle = titulo + " · " + c.direccion() + " · Tel. " + c.telefono();
            Object estado = c.solicitud() != null ? c.solicitud().getEstado() : c.cita().getEstado();
            filas.add(new Object[] {tramo(ini, c.cita().getHoraFin()),
                new CeldaCliente(cliente, detalle, c.idSolicitud()), estado, "Seguimiento"});
            if (c.cita().getHoraFin().isAfter(cursor)) {
                cursor = c.cita().getHoraFin();
            }
        }
        if (cursor.isBefore(FIN_JORNADA)) {
            filas.add(filaLibre(cursor, FIN_JORNADA));
        }
        tabla.setFilas(filas);

        listaRuta.removeAll();
        if (activas.isEmpty()) {
            listaRuta.add(Etiqueta.tenue("No tienes intervenciones este día."));
        }
        int n = 1;
        for (CitaDelDia c : activas) {
            listaRuta.add(filaRuta(n++, c));
            listaRuta.add(AyudaVista.espacio(8));
        }
        listaRuta.revalidate();
        listaRuta.repaint();
    }

    private static Object[] filaLibre(LocalTime desde, LocalTime hasta) {
        return new Object[] {tramo(desde, hasta), new CeldaCliente("Disponible", "", 0), "Libre", ""};
    }

    private static String tramo(LocalTime ini, LocalTime fin) {
        return ini.format(FORMATO_HORA) + " - " + fin.format(FORMATO_HORA);
    }

    private JComponent filaRuta(int numero, CitaDelDia c) {
        JPanel fila = new JPanel(new BorderLayout(10, 0));
        fila.setOpaque(false);
        fila.add(new NumeroRuta(numero), BorderLayout.WEST);
        String titulo = c.solicitud() == null ? "Presupuesto #" + c.cita().getIdPresupuesto()
            : "Intervención #" + c.solicitud().getIdSolicitud() + " · " + c.solicitud().getTitulo();
        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        Etiqueta hora = Etiqueta.codigo(c.cita().getHoraInicio().format(FORMATO_HORA));
        Etiqueta desc = new Etiqueta(AyudaVista.html(titulo, 230), Etiqueta.Estilo.NORMAL);
        Etiqueta cli = Etiqueta.tenue(AyudaVista.html(c.nombreCliente() + " · Tel. " + c.telefono(), 230));
        Etiqueta dir = Etiqueta.tenue(AyudaVista.html(c.direccion(), 230));
        textos.add(hora);
        textos.add(desc);
        textos.add(cli);
        textos.add(dir);
        if (!c.notas().equals("-")) {
            textos.add(Etiqueta.tenue(AyudaVista.html("Acceso: " + c.notas(), 230)));
        }
        fila.add(textos, BorderLayout.CENTER);
        return fila;
    }

    private void abrirSeguimiento(Object[] fila) {
        if (fila == null || !(fila[1] instanceof CeldaCliente c) || c.idSolicitud() == 0) {
            return;
        }
        navegador.irA("obras", c.idSolicitud());
    }

    // ---- Componentes de dibujo ----

    /** Circulo azul con el numero de parada. */
    private static final class NumeroRuta extends JPanel {
        private final int numero;

        NumeroRuta(int numero) {
            this.numero = numero;
            setOpaque(false);
            setPreferredSize(new Dimension(26, 26));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Tema.AZUL);
            g.fillOval(1, 1, 24, 24);
            g.setColor(Color.WHITE);
            g.setFont(getFont().deriveFont(java.awt.Font.BOLD, 12f));
            FontMetrics fm = g.getFontMetrics();
            String t = String.valueOf(numero);
            g.drawString(t, (26 - fm.stringWidth(t)) / 2, (26 + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    private static Supplier<Color> colorCita(CitaDelDia c) {
        if (c.solicitud() != null) {
            return InsigniaEstado.color(c.solicitud().getEstado());
        }
        return switch (c.cita().getEstado()) {
            case PROGRAMADA -> Tema::acento;
            case EN_EJECUCION -> Tema::naranja;
            case COMPLETADA -> Tema::verde;
            case CANCELADA -> Tema::rojoUrgencia;
        };
    }

    /** Linea horaria de la jornada: cada cita es un bloque cuyo ancho es su duracion. */
    private static final class LineaHoraria extends JPanel {
        private static final int MARGEN = 14;
        private List<CitaDelDia> citas = List.of();

        LineaHoraria() {
            setOpaque(false);
            setPreferredSize(new Dimension(400, 74));
            getAccessibleContext().setAccessibleName("Línea horaria del día");
        }

        void setCitas(List<CitaDelDia> citas) {
            this.citas = citas;
            repaint();
        }

        private static int minutos(LocalTime t) {
            return t.getHour() * 60 + t.getMinute();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int ancho = getWidth() - 2 * MARGEN;
            int total = minutos(FIN_JORNADA) - minutos(INICIO_JORNADA);
            FontMetrics fm = g.getFontMetrics();
            int yBarra = 24;
            int altoBarra = 30;
            g.setStroke(new BasicStroke(1f));
            for (int h = INICIO_JORNADA.getHour(); h <= FIN_JORNADA.getHour(); h++) {
                int x = MARGEN + (h - INICIO_JORNADA.getHour()) * 60 * ancho / total;
                g.setColor(Tema.borde());
                g.drawLine(x, yBarra - 4, x, yBarra + altoBarra + 6);
                g.setColor(Tema.textoTenue());
                String t = String.format("%02d", h);
                g.drawString(t, x - fm.stringWidth(t) / 2, 12);
            }
            // Huecos libres entre citas.
            LocalTime cursor = INICIO_JORNADA;
            List<LocalTime[]> libres = new ArrayList<>();
            for (CitaDelDia c : citas) {
                if (c.cita().getHoraInicio().isAfter(cursor)) {
                    libres.add(new LocalTime[] {cursor, c.cita().getHoraInicio()});
                }
                if (c.cita().getHoraFin().isAfter(cursor)) {
                    cursor = c.cita().getHoraFin();
                }
            }
            if (cursor.isBefore(FIN_JORNADA)) {
                libres.add(new LocalTime[] {cursor, FIN_JORNADA});
            }
            for (LocalTime[] l : libres) {
                int x1 = x(l[0], ancho, total);
                int x2 = x(l[1], ancho, total);
                if (x2 - x1 < 30) {
                    continue;
                }
                g.setColor(Tema.borde());
                g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                    new float[] {4f, 3f}, 0f));
                g.draw(new RoundRectangle2D.Double(x1 + 2, yBarra, x2 - x1 - 4, altoBarra, Tema.RADIO, Tema.RADIO));
                g.setColor(Tema.textoTenue());
                g.drawString("Libre", x1 + 8, yBarra + (altoBarra + fm.getAscent() - fm.getDescent()) / 2);
            }
            g.setStroke(new BasicStroke(1f));
            for (CitaDelDia c : citas) {
                int x1 = x(c.cita().getHoraInicio(), ancho, total);
                int x2 = x(c.cita().getHoraFin(), ancho, total);
                Color color = colorCita(c).get();
                g.setColor(color);
                g.fill(new RoundRectangle2D.Double(x1 + 1, yBarra, Math.max(8, x2 - x1 - 2), altoBarra, Tema.RADIO, Tema.RADIO));
                g.setColor(Color.WHITE);
                String t = c.solicitud() == null ? "Cita #" + c.cita().getIdCita()
                    : "#" + c.solicitud().getIdSolicitud() + " · " + c.nombreCliente();
                g.setClip(x1 + 1, yBarra, Math.max(8, x2 - x1 - 2), altoBarra);
                g.drawString(t, x1 + 8, yBarra + (altoBarra + fm.getAscent() - fm.getDescent()) / 2);
                g.setClip(null);
            }
            g.dispose();
        }

        private static int x(LocalTime t, int ancho, int total) {
            int m = Math.max(0, Math.min(total, minutos(t) - minutos(INICIO_JORNADA)));
            return MARGEN + m * ancho / total;
        }
    }

    // ---- Renderers de la tabla ----

    private static final class RendererCliente extends JPanel implements TableCellRenderer {
        private final Etiqueta principal = new Etiqueta("", Etiqueta.Estilo.NEGRITA);
        private final Etiqueta secundaria = new Etiqueta("", Etiqueta.Estilo.PEQUENA);

        RendererCliente() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
            add(javax.swing.Box.createVerticalGlue());
            add(principal);
            add(secundaria);
            add(javax.swing.Box.createVerticalGlue());
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object valor, boolean sel, boolean foco, int f,
                                                       int c) {
            setBackground(sel ? t.getSelectionBackground() : t.getBackground());
            if (valor instanceof CeldaCliente cc) {
                boolean libre = cc.idSolicitud() == 0 && cc.detalle().isEmpty();
                principal.setText(cc.cliente());
                principal.setForeground(libre ? Tema.textoTenue() : Tema.texto());
                secundaria.setText(cc.detalle());
                secundaria.setVisible(!cc.detalle().isEmpty());
            }
            return this;
        }
    }

    private static final class RendererEstadoCita extends JPanel implements TableCellRenderer {
        RendererEstadoCita() {
            super(new FlowLayout(FlowLayout.LEFT, 12, 0));
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object valor, boolean sel, boolean foco, int f,
                                                       int c) {
            removeAll();
            setBackground(sel ? t.getSelectionBackground() : t.getBackground());
            Pastilla p;
            if (valor instanceof EstadoCita ec) {
                p = new InsigniaCita(ec);
            } else if (valor instanceof Enum<?> e) {
                p = new InsigniaEstado(e);
            } else {
                p = new InsigniaCita(null);
            }
            setBorder(BorderFactory.createEmptyBorder(Math.max(0, (t.getRowHeight(f) - p.getPreferredSize().height) / 2),
                0, 0, 0));
            add(p);
            return this;
        }
    }

    /** Pastilla de estado de la cita; con null muestra Libre. */
    private static final class InsigniaCita extends Pastilla {
        InsigniaCita(EstadoCita estado) {
            if (estado == null) {
                configurar("Libre", Tema::gris, false);
            } else {
                configurar(TextosEnum.cita(estado), switch (estado) {
                    case PROGRAMADA -> Tema::acento;
                    case EN_EJECUCION -> Tema::naranja;
                    case COMPLETADA -> Tema::verde;
                    case CANCELADA -> Tema::rojoUrgencia;
                }, true);
            }
        }
    }

    private static final class RendererAccion extends JPanel implements TableCellRenderer {
        private final JButton boton = new JButton("Seguimiento");

        RendererAccion() {
            super(new FlowLayout(FlowLayout.LEFT, 12, 0));
            boton.setFocusable(false);
            boton.setMargin(new java.awt.Insets(3, 12, 3, 12));
            com.localrepair.views.components.Botones.secundario(boton);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object valor, boolean sel, boolean foco, int f,
                                                       int c) {
            removeAll();
            setBackground(sel ? t.getSelectionBackground() : t.getBackground());
            if (valor != null && !valor.toString().isEmpty()) {
                setBorder(BorderFactory.createEmptyBorder(
                    Math.max(0, (t.getRowHeight(f) - boton.getPreferredSize().height) / 2), 0, 0, 0));
                add(boton);
            }
            return this;
        }
    }
}
