package com.localrepair.views.cliente;

import com.localrepair.controllers.ClienteController;
import com.localrepair.dto.FranjaDTO;
import com.localrepair.models.Presupuesto;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.Navegador;
import com.localrepair.views.components.CalendarioMes;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.Tarjeta;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tema;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;

/** V-06: elegir dia y franja, ver el resumen del pago en garantia y confirmar cita y pago (CU-07, CU-08). */
public class PanelReservaCita extends PanelPagina {
    private final ContextoApp ctx;
    private final Navegador nav;
    private final CalendarioMes calendario = new CalendarioMes();
    private final Etiqueta lblFranjas = Etiqueta.seccion("FRANJAS DISPONIBLES");
    private final JPanel panelFranjas = new JPanel(new GridLayout(0, 5, 8, 8));
    private final Etiqueta lblTecnico = new Etiqueta("", Etiqueta.Estilo.NEGRITA);
    private final Etiqueta lblManoObra = new Etiqueta("", Etiqueta.Estilo.NORMAL);
    private final Etiqueta lblMateriales = new Etiqueta("", Etiqueta.Estilo.NORMAL);
    private final Etiqueta lblComision = new Etiqueta("", Etiqueta.Estilo.PEQUENA);
    private final Etiqueta lblImporte = new Etiqueta("", Etiqueta.Estilo.TITULO);
    private final Etiqueta lblSeleccion = Etiqueta.tenue("Selecciona día y franja");
    private final JButton btnConfirmar = new JButton("Confirmar cita y pago");
    private ParametroAgenda parametro;
    private FranjaDTO franjaElegida;
    private ButtonGroup grupo = new ButtonGroup();

    public PanelReservaCita(ContextoApp ctx, Navegador nav) {
        super("Agendar intervención", "Elige día y hora para la visita del técnico.");
        this.ctx = ctx;
        this.nav = nav;
        construir();
    }

    private void construir() {
        JButton btnVolver = new JButton("Volver a presupuestos");
        btnVolver.addActionListener(e -> volver());
        setAcciones(btnVolver);
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke("ESCAPE"), "volver");
        getActionMap().put("volver", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                volver();
            }
        });

        JPanel fila = new JPanel(new BorderLayout(16, 0));
        fila.setOpaque(false);
        fila.add(crearTarjetaCalendario(), BorderLayout.CENTER);
        JPanel derecha = new JPanel(new BorderLayout());
        derecha.setOpaque(false);
        derecha.add(crearTarjetaResumen(), BorderLayout.NORTH);
        derecha.setPreferredSize(new Dimension(340, 10));
        fila.add(derecha, BorderLayout.EAST);
        agregar(fila);

        calendario.setAlSeleccionar(this::cargarFranjas);
    }

    private JComponent crearTarjetaCalendario() {
        Tarjeta t = new Tarjeta(new BorderLayout(0, 12));
        JPanel cuerpo = new JPanel();
        cuerpo.setOpaque(false);
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
        calendario.setAlignmentX(LEFT_ALIGNMENT);
        cuerpo.add(calendario);
        cuerpo.add(Box.createVerticalStrut(14));

        JPanel cabeceraFranjas = new JPanel(new BorderLayout());
        cabeceraFranjas.setOpaque(false);
        cabeceraFranjas.add(lblFranjas, BorderLayout.WEST);
        cabeceraFranjas.add(new Etiqueta("Franjas ocupadas bloqueadas", Iconos.candado(14, Tema::textoTenue),
            Etiqueta.Estilo.PEQUENA), BorderLayout.EAST);
        cabeceraFranjas.setAlignmentX(LEFT_ALIGNMENT);
        cuerpo.add(cabeceraFranjas);
        panelFranjas.setOpaque(false);
        panelFranjas.setAlignmentX(LEFT_ALIGNMENT);
        cuerpo.add(panelFranjas);
        t.add(cuerpo, BorderLayout.CENTER);
        return t;
    }

    private JComponent crearTarjetaResumen() {
        Tarjeta t = new Tarjeta(new BorderLayout());
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        lblImporte.setHorizontalAlignment(JLabel.RIGHT);

        Caja escrow = Caja.verde(new BorderLayout(8, 0));
        escrow.add(new JLabel(Iconos.escudo(20, Tema::verde)), BorderLayout.WEST);
        escrow.add(new Etiqueta("<html><b>Pago en garantía:</b> el dinero queda guardado. Cuando el técnico "
            + "empieza la obra recibe la mitad de su parte para los materiales. El resto se le paga cuando la "
            + "obra termine y tú la confirmes. Si no dices nada, se le paga solo a los "
            + ClienteController.DIAS_LIBERACION_AUTOMATICA + " días de terminar.</html>", Etiqueta.Estilo.NORMAL),
            BorderLayout.CENTER);

        Formato.primario(btnConfirmar);
        btnConfirmar.setEnabled(false);
        btnConfirmar.setPreferredSize(new Dimension(200, 40));
        btnConfirmar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btnConfirmar.addActionListener(e -> confirmar());

        JPanel total = new JPanel(new BorderLayout());
        total.setOpaque(false);
        total.add(new Etiqueta("Importe a retener", Etiqueta.Estilo.NEGRITA), BorderLayout.WEST);
        total.add(lblImporte, BorderLayout.EAST);

        poner(p, Etiqueta.seccion("RESUMEN"));
        poner(p, Box.createVerticalStrut(6));
        poner(p, lblTecnico);
        poner(p, lblSeleccion);
        poner(p, Box.createVerticalStrut(14));
        poner(p, fila("Mano de obra", lblManoObra));
        poner(p, fila("Materiales", lblMateriales));
        poner(p, fila("de los cuales comisión de plataforma", lblComision));
        poner(p, Box.createVerticalStrut(12));
        poner(p, total);
        poner(p, Box.createVerticalStrut(14));
        poner(p, escrow);
        poner(p, Box.createVerticalStrut(14));
        poner(p, btnConfirmar);
        t.add(p, BorderLayout.CENTER);
        return t;
    }

    private static void poner(JPanel padre, java.awt.Component comp) {
        if (comp instanceof JComponent c) {
            c.setAlignmentX(LEFT_ALIGNMENT);
        }
        padre.add(comp);
    }


    private static JPanel fila(String texto, JLabel valor) {
        JPanel f = new JPanel(new BorderLayout());
        f.setOpaque(false);
        f.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        f.add(Etiqueta.tenue(texto), BorderLayout.WEST);
        f.add(valor, BorderLayout.EAST);
        return f;
    }

    private void volver() {
        nav.irA("presupuestos");
    }

    @Override
    public void alMostrarse(Object p) {
        if (!(p instanceof ParametroAgenda pa)) {
            return;
        }
        this.parametro = pa;
        Presupuesto pre = pa.presupuesto().presupuesto();
        setSubtitulo("Solicitud #" + pa.solicitud().getIdSolicitud() + " · " + pa.presupuesto().nombreProfesional());
        lblTecnico.setText(pa.presupuesto().nombreProfesional());
        BigDecimal manoObra = pre.getHorasEstimadas().multiply(pre.getTarifaHoraAplicada());
        lblManoObra.setText(Formato.euros(manoObra));
        lblMateriales.setText(Formato.euros(pre.getCosteMateriales()));
        lblComision.setText(Formato.euros(pre.getComisionPlataforma()));
        lblImporte.setText(Formato.euros(pre.getImporteTotal()));
        franjaElegida = null;
        btnConfirmar.setEnabled(false);
        panelFranjas.removeAll();
        lblFranjas.setText("FRANJAS DISPONIBLES");
        lblSeleccion.setText("Selecciona día y franja");
        LocalDate hoy = LocalDate.now();
        calendario.seleccionar(hoy);
        cargarFranjas(hoy);
    }

    private void cargarFranjas(LocalDate fecha) {
        if (parametro == null) {
            return;
        }
        int idProfesional = parametro.presupuesto().presupuesto().getIdProfesional();
        franjaElegida = null;
        btnConfirmar.setEnabled(false);
        lblFranjas.setText("FRANJAS DISPONIBLES · " + Formato.fecha(fecha));
        TareaAsync.ejecutar(this, "Consultando la agenda del técnico...",
            () -> ctx.cliente().franjasLibres(idProfesional, fecha), r -> {
                if (r.esFallo()) {
                    Dialogos.error(this, r.mensaje());
                    return;
                }
                pintarFranjas(r.valor());
            });
    }

    private void pintarFranjas(List<FranjaDTO> franjas) {
        panelFranjas.removeAll();
        grupo = new ButtonGroup();
        for (FranjaDTO f : franjas) {
            String hora = f.inicio().toString();
            if (f.libre()) {
                JToggleButton b = new JToggleButton(hora);
                b.setPreferredSize(new Dimension(80, 34));
                b.getAccessibleContext().setAccessibleName("Franja " + hora + " disponible");
                b.addActionListener(e -> elegirFranja(f));
                grupo.add(b);
                panelFranjas.add(b);
            } else {
                JButton b = new JButton("<html><strike>" + hora + "</strike></html>");
                b.setEnabled(false);
                b.setPreferredSize(new Dimension(80, 34));
                b.getAccessibleContext().setAccessibleName("Franja " + hora + " ocupada");
                panelFranjas.add(b);
            }
        }
        if (franjas.stream().noneMatch(FranjaDTO::libre)) {
            panelFranjas.add(Etiqueta.tenue("No quedan franjas libres este día. Prueba con otro."));
        }
        panelFranjas.revalidate();
        panelFranjas.repaint();
    }

    private void elegirFranja(FranjaDTO f) {
        franjaElegida = f;
        btnConfirmar.setEnabled(true);
        LocalDate dia = calendario.getSeleccionado();
        lblSeleccion.setText(Formato.fecha(dia) + " · " + f.inicio() + " - " + f.fin());
    }

    private void confirmar() {
        LocalDate dia = calendario.getSeleccionado();
        if (parametro == null || franjaElegida == null || dia == null) {
            return;
        }
        int idPresupuesto = parametro.presupuesto().presupuesto().getIdPresupuesto();
        FranjaDTO franja = franjaElegida;
        btnConfirmar.setEnabled(false);
        TareaAsync.ejecutar(this, "Reservando la cita...",
            () -> ctx.cliente().reservarCita(idPresupuesto, dia, franja.inicio(), franja.fin()), r -> {
                if (r.esFallo()) {
                    // Si la franja ya no esta libre (RN-02) se avisa y se recarga la agenda.
                    Dialogos.error(this, r.mensaje());
                    cargarFranjas(dia);
                    return;
                }
                pagar(idPresupuesto);
            });
    }

    private void pagar(int idPresupuesto) {
        TareaAsync.ejecutar(this, "Registrando el pago en garantía...",
            () -> ctx.cliente().registrarPago(idPresupuesto), r -> {
                if (r.esFallo()) {
                    // La cita ya está guardada: se lleva al cliente a la lista, donde puede reintentar el pago.
                    Dialogos.aviso(this, "La cita está confirmada, pero el pago no se ha podido registrar: "
                        + r.mensaje() + " Puedes pagar más tarde desde \"Mis solicitudes\" con el botón "
                        + "\"Pagar ahora\".");
                    nav.irA("presupuestos");
                    return;
                }
                Dialogos.exito(this, "Cita confirmada y pago registrado. El importe queda retenido. Al empezar "
                    + "la obra el técnico recibe la mitad de su parte y el resto cuando confirmes el trabajo.");
                nav.irA("dashboard");
            });
    }
}
