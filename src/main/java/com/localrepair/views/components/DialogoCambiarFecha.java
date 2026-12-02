package com.localrepair.views.components;

import com.localrepair.controllers.Resultado;
import com.localrepair.dto.FranjaDTO;
import com.localrepair.models.Cita;
import com.localrepair.util.TextosEnum;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.function.Function;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JTextField;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * Dialogo para cambiar la fecha de una cita (CU-11). Sirve al cliente y al tecnico: quien lo abre le pasa las
 * llamadas al controlador. Aqui solo se elige el dia y la franja; las reglas las aplica el servicio.
 */
public class DialogoCambiarFecha extends JDialog {
    /** Llamada al controlador que guarda la nueva fecha. */
    @FunctionalInterface
    public interface Reprogramador {
        Resultado<Cita> reprogramar(LocalDate fecha, LocalTime inicio, LocalTime fin, String motivo,
                                    boolean justificada);
    }

    private final Cita cita;
    private final Function<LocalDate, Resultado<List<FranjaDTO>>> franjasLibres;
    private final Reprogramador reprogramador;
    private final Runnable alCambiar;
    private final CalendarioMes calendario = new CalendarioMes();
    private final Etiqueta lblFranjas = Etiqueta.seccion("FRANJAS DISPONIBLES");
    private final Etiqueta lblSeleccion = Etiqueta.tenue("Elige un día y una franja.");
    private final JPanel panelFranjas = new JPanel(new GridLayout(0, 4, 8, 8));
    private final JButton btnGuardar = new JButton("Cambiar fecha");
    private final JButton btnCancelar = new JButton("Cancelar");
    private ButtonGroup grupo = new ButtonGroup();
    private final boolean permitirCausa;
    private final JCheckBox chkJustificada = new JCheckBox("Causa justificada: avería del vehículo o fuerza mayor");
    private final JTextField txtMotivo = new JTextField();
    private FranjaDTO franjaElegida;

    private DialogoCambiarFecha(Window padre, Cita cita, Function<LocalDate, Resultado<List<FranjaDTO>>> franjasLibres,
                                Reprogramador reprogramador, boolean permitirCausa, Runnable alCambiar) {
        super(padre, "Cambiar fecha de la cita", ModalityType.APPLICATION_MODAL);
        this.cita = cita;
        this.permitirCausa = permitirCausa;
        this.franjasLibres = franjasLibres;
        this.reprogramador = reprogramador;
        this.alCambiar = alCambiar;
        construir();
        pack();
        setLocationRelativeTo(padre);
    }

    /**
     * Abre el dialogo. cita es la cita actual (para mostrarla). alCambiar se ejecuta si se guarda el cambio.
     * permitirCausa es true para el técnico: puede marcar causa justificada y escribir el motivo.
     */
    public static void abrir(Component padre, Cita cita,
                             Function<LocalDate, Resultado<List<FranjaDTO>>> franjasLibres,
                             Reprogramador reprogramador, boolean permitirCausa, Runnable alCambiar) {
        new DialogoCambiarFecha(SwingUtilities.getWindowAncestor(padre), cita, franjasLibres, reprogramador,
            permitirCausa, alCambiar).setVisible(true);
    }

    private void construir() {
        JPanel raiz = new JPanel(new BorderLayout(0, 12));
        raiz.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));

        JPanel cabecera = new JPanel(new BorderLayout(0, 4));
        cabecera.setOpaque(false);
        cabecera.add(new Etiqueta("Cita actual: " + TextosEnum.fecha(cita.getFechaIntervencion()) + ", de "
            + TextosEnum.hora(cita.getHoraInicio()) + " a " + TextosEnum.hora(cita.getHoraFin()),
            Etiqueta.Estilo.NEGRITA), BorderLayout.NORTH);
        String reglas = "Elige el nuevo día y la franja. La cita mantiene su duración. Una cita se puede cambiar "
            + "como mucho 2 veces. Solo con más de 24 horas de antelación"
            + (permitirCausa ? ", salvo causa justificada." : ". Si falta menos, hay que cancelar la cita.");
        cabecera.add(Etiqueta.tenue("<html><div style='width:460px'>" + reglas + "</div></html>"),
            BorderLayout.SOUTH);
        raiz.add(cabecera, BorderLayout.NORTH);

        JPanel centro = new JPanel(new BorderLayout(0, 12));
        centro.setOpaque(false);
        centro.add(calendario, BorderLayout.NORTH);
        JPanel franjas = new JPanel(new BorderLayout(0, 8));
        franjas.setOpaque(false);
        franjas.add(lblFranjas, BorderLayout.NORTH);
        panelFranjas.setOpaque(false);
        franjas.add(panelFranjas, BorderLayout.CENTER);
        franjas.add(lblSeleccion, BorderLayout.SOUTH);
        centro.add(franjas, BorderLayout.CENTER);
        if (permitirCausa) {
            centro.add(crearCausa(), BorderLayout.SOUTH);
        }
        raiz.add(centro, BorderLayout.CENTER);

        Botones.primario(btnGuardar);
        Botones.secundario(btnCancelar);
        btnGuardar.setEnabled(false);
        btnGuardar.addActionListener(e -> guardar());
        btnCancelar.addActionListener(e -> dispose());
        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pie.setOpaque(false);
        pie.add(btnCancelar);
        pie.add(btnGuardar);
        raiz.add(pie, BorderLayout.SOUTH);
        setContentPane(raiz);
        getRootPane().setDefaultButton(btnGuardar);
        raiz.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "cerrar");
        raiz.getActionMap().put("cerrar", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                dispose();
            }
        });
        setMinimumSize(new Dimension(520, 0));

        calendario.setAlSeleccionar(this::cargarFranjas);
        LocalDate inicio = cita.getFechaIntervencion().isAfter(LocalDate.now())
            ? cita.getFechaIntervencion() : LocalDate.now();
        calendario.seleccionar(inicio);
        cargarFranjas(inicio);
    }

    // Solo para el técnico (RF-18). El motivo se pide cuando se marca la casilla.
    private JPanel crearCausa() {
        JPanel causa = new JPanel(new BorderLayout(0, 6));
        causa.setOpaque(false);
        chkJustificada.setOpaque(false);
        txtMotivo.putClientProperty("JTextField.placeholderText", "Motivo de la causa justificada");
        txtMotivo.getAccessibleContext().setAccessibleName("Motivo de la causa justificada");
        txtMotivo.setEnabled(false);
        chkJustificada.addActionListener(e -> txtMotivo.setEnabled(chkJustificada.isSelected()));
        causa.add(chkJustificada, BorderLayout.NORTH);
        causa.add(txtMotivo, BorderLayout.CENTER);
        causa.add(Etiqueta.tenue("Solo hace falta si quedan menos de 24 horas. El administrador lo verá en tu "
            + "expediente."), BorderLayout.SOUTH);
        return causa;
    }

    private void cargarFranjas(LocalDate fecha) {
        franjaElegida = null;
        btnGuardar.setEnabled(false);
        lblSeleccion.setText("Elige un día y una franja.");
        lblFranjas.setText("FRANJAS DISPONIBLES · " + TextosEnum.fecha(fecha));
        TareaAsync.ejecutar(this, "Consultando la agenda...", () -> franjasLibres.apply(fecha), r -> {
            // Si mientras tanto se pulsó otro día, esta respuesta ya no vale.
            if (!fecha.equals(calendario.getSeleccionado())) {
                return;
            }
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
            String hora = TextosEnum.hora(f.inicio()) + "-" + TextosEnum.hora(f.fin());
            if (f.libre()) {
                JToggleButton b = new JToggleButton(hora);
                b.setPreferredSize(new Dimension(110, 34));
                b.getAccessibleContext().setAccessibleName("Franja " + hora + " disponible");
                b.addActionListener(e -> elegir(f));
                grupo.add(b);
                panelFranjas.add(b);
            } else {
                JButton b = new JButton("<html><strike>" + hora + "</strike></html>");
                b.setEnabled(false);
                b.setPreferredSize(new Dimension(110, 34));
                b.getAccessibleContext().setAccessibleName("Franja " + hora + " ocupada");
                panelFranjas.add(b);
            }
        }
        if (franjas.stream().noneMatch(FranjaDTO::libre)) {
            panelFranjas.add(Etiqueta.tenue("No quedan franjas libres este día. Prueba con otro."));
        }
        panelFranjas.revalidate();
        panelFranjas.repaint();
        pack();
    }

    private void elegir(FranjaDTO f) {
        franjaElegida = f;
        btnGuardar.setEnabled(true);
        lblSeleccion.setText("Nueva cita: " + TextosEnum.fecha(calendario.getSeleccionado()) + ", de "
            + TextosEnum.hora(f.inicio()) + " a " + TextosEnum.hora(finDe(f)));
    }

    // Las franjas ya llegan del servicio con la duración de la cita.
    private LocalTime finDe(FranjaDTO f) {
        return f.fin();
    }

    private void guardar() {
        LocalDate dia = calendario.getSeleccionado();
        FranjaDTO franja = franjaElegida;
        if (dia == null || franja == null) {
            return;
        }
        boolean justificada = permitirCausa && chkJustificada.isSelected();
        String motivo = justificada ? txtMotivo.getText() : null;
        btnGuardar.setEnabled(false);
        TareaAsync.ejecutar(this, "Guardando el cambio...",
            () -> reprogramador.reprogramar(dia, franja.inicio(), finDe(franja), motivo, justificada), r -> {
                if (r.esFallo()) {
                    // Si la franja se ocupó mientras tanto, se avisa y se recargan las franjas del día.
                    Dialogos.error(this, r.mensaje());
                    cargarFranjas(dia);
                    return;
                }
                Dialogos.exito(this, "La cita pasa al " + TextosEnum.fecha(dia) + ", de "
                    + TextosEnum.hora(franja.inicio()) + " a " + TextosEnum.hora(finDe(franja))
                    + ". Se ha avisado a la otra parte.");
                dispose();
                alCambiar.run();
            });
    }
}
