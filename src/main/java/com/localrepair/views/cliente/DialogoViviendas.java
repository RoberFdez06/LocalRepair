package com.localrepair.views.cliente;

import com.localrepair.views.components.Scroll;
import com.localrepair.controllers.ClienteController;
import com.localrepair.controllers.Resultado;
import com.localrepair.models.Vivienda;
import com.localrepair.views.components.CampoValidado;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.TablaFiltrable;
import com.localrepair.views.components.TareaAsync;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;

/** Lista de viviendas del cliente con alta, edicion y borrado (CU-04). */
class DialogoViviendas extends JDialog {
    private final ClienteController ctrl;
    private final Runnable alCambiar;
    private final TablaFiltrable tabla = new TablaFiltrable("Alias", "Dirección", "C.P.", "Población", "Vivienda");
    private final JButton btnEditar = new JButton("Editar");
    private final JButton btnEliminar = new JButton("Eliminar");
    private List<Vivienda> viviendas = new ArrayList<>();

    DialogoViviendas(Window padre, ClienteController ctrl, Runnable alCambiar) {
        super(padre, "Mis viviendas", ModalityType.APPLICATION_MODAL);
        this.ctrl = ctrl;
        this.alCambiar = alCambiar;
        construir();
        setSize(new Dimension(760, 440));
        setLocationRelativeTo(padre);
        recargar();
    }

    private void construir() {
        tabla.getTabla().removeColumn(tabla.getTabla().getColumnModel().getColumn(4));
        tabla.ocultarFiltro();
        tabla.setAlSeleccionar(fila -> actualizarBotones());
        tabla.setAlDobleClic(fila -> editar());

        JButton btnNueva = new JButton("Nueva vivienda");
        Formato.primario(btnNueva);
        btnNueva.addActionListener(e -> nueva());
        btnEditar.addActionListener(e -> editar());
        btnEliminar.addActionListener(e -> eliminar());
        JButton btnCerrar = new JButton("Cerrar");
        btnCerrar.addActionListener(e -> dispose());
        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        pie.add(btnNueva);
        pie.add(btnEditar);
        pie.add(btnEliminar);
        pie.add(btnCerrar);

        JPanel cuerpo = new JPanel(new BorderLayout(0, 10));
        cuerpo.setBorder(BorderFactory.createEmptyBorder(16, 18, 14, 18));
        cuerpo.add(Etiqueta.titulo("Mis viviendas"), BorderLayout.NORTH);
        cuerpo.add(tabla, BorderLayout.CENTER);
        cuerpo.add(pie, BorderLayout.SOUTH);
        setContentPane(cuerpo);
        getRootPane().setDefaultButton(btnNueva);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
        actualizarBotones();
    }

    private void recargar() {
        TareaAsync.ejecutar(this, "Cargando viviendas...", ctrl::listarViviendas, r -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            viviendas = new ArrayList<>(r.valor());
            List<Object[]> filas = new ArrayList<>();
            for (Vivienda v : viviendas) {
                filas.add(new Object[] {v.getAlias(), v.getDireccion(), v.getCodigoPostal(), v.getPoblacion(), v});
            }
            tabla.setFilas(filas);
            actualizarBotones();
        });
    }

    private Vivienda seleccionada() {
        Object[] fila = tabla.filaSeleccionada();
        return fila == null ? null : (Vivienda) fila[4];
    }

    private void actualizarBotones() {
        boolean hay = seleccionada() != null;
        btnEditar.setEnabled(hay);
        btnEliminar.setEnabled(hay);
    }

    private void nueva() {
        new Formulario(null).setVisible(true);
    }

    private void editar() {
        Vivienda v = seleccionada();
        if (v != null) {
            new Formulario(v).setVisible(true);
        }
    }

    private void eliminar() {
        Vivienda v = seleccionada();
        if (v == null || !Dialogos.confirmar(this, "Eliminar vivienda",
            "¿Eliminar la vivienda \"" + v.getAlias() + "\"?")) {
            return;
        }
        TareaAsync.ejecutar(this, "Eliminando...", () -> ctrl.eliminarVivienda(v.getIdVivienda()), r -> {
            if (r.ok()) {
                alCambiar.run();
                recargar();
            } else {
                Dialogos.error(this, r.mensaje());
            }
        });
    }

    /** Formulario de alta y edicion de una vivienda. */
    private final class Formulario extends JDialog {
        private final Vivienda original;
        private final CampoValidado alias = new CampoValidado("Alias", "Casa principal", false);
        private final CampoValidado direccion = new CampoValidado("Dirección", "C/ Real 12", false);
        private final CampoValidado codigoPostal = new CampoValidado("Código postal", "41749", false);
        private final CampoValidado poblacion = new CampoValidado("Población", "El Cuervo de Sevilla", false);
        private final JTextArea notas = new JTextArea(3, 30);
        private final JButton btnGuardar = new JButton("Guardar");

        Formulario(Vivienda original) {
            super(DialogoViviendas.this, original == null ? "Nueva vivienda" : "Editar vivienda",
                ModalityType.APPLICATION_MODAL);
            this.original = original;
            JPanel cuerpo = new JPanel();
            cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
            cuerpo.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
            Etiqueta lblNotas = new Etiqueta("Notas de acceso (opcional)", Etiqueta.Estilo.NEGRITA);
            notas.setLineWrap(true);
            notas.setWrapStyleWord(true);
            notas.getAccessibleContext().setAccessibleName("Notas de acceso");
            JScrollPane scrollNotas = new JScrollPane(notas);
            Scroll.configurar(scrollNotas);
            for (JComponent c : new JComponent[] {alias, direccion, codigoPostal, poblacion, lblNotas, scrollNotas}) {
                c.setAlignmentX(LEFT_ALIGNMENT);
                cuerpo.add(c);
                cuerpo.add(javax.swing.Box.createVerticalStrut(8));
            }
            if (original != null) {
                alias.setTexto(original.getAlias());
                direccion.setTexto(original.getDireccion());
                codigoPostal.setTexto(original.getCodigoPostal());
                poblacion.setTexto(original.getPoblacion());
                notas.setText(original.getNotasAcceso());
            }
            JButton btnCancelar = new JButton("Cancelar");
            btnCancelar.addActionListener(e -> dispose());
            Formato.primario(btnGuardar);
            btnGuardar.addActionListener(e -> guardar());
            JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
            pie.add(btnCancelar);
            pie.add(btnGuardar);
            setLayout(new BorderLayout());
            add(cuerpo, BorderLayout.CENTER);
            add(pie, BorderLayout.SOUTH);
            for (CampoValidado c : new CampoValidado[] {alias, direccion, codigoPostal, poblacion}) {
                c.alEnter(this::guardar);
            }
            getRootPane().setDefaultButton(btnGuardar);
            getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
            setMinimumSize(new Dimension(440, 0));
            pack();
            setLocationRelativeTo(DialogoViviendas.this);
        }

        private void guardar() {
            String a = alias.getTexto().trim();
            String d = direccion.getTexto().trim();
            String cp = codigoPostal.getTexto().trim();
            String p = poblacion.getTexto().trim();
            String n = notas.getText().trim();
            Supplier<Resultado<Vivienda>> tarea = original == null
                ? () -> ctrl.crearVivienda(a, d, cp, p, n)
                : () -> ctrl.editarVivienda(original.getIdVivienda(), a, d, cp, p, n);
            btnGuardar.setEnabled(false);
            TareaAsync.ejecutar(this, "Guardando vivienda...", tarea, r -> {
                btnGuardar.setEnabled(true);
                if (r.ok()) {
                    dispose();
                    alCambiar.run();
                    recargar();
                    return;
                }
                marcarCampos(r.camposInvalidos());
                Dialogos.error(this, r.mensaje());
            });
        }

        private void marcarCampos(List<String> campos) {
            for (String campo : campos) {
                String c = Formato.normalizar(campo);
                if (c.contains("alias")) {
                    alias.marcarError("Revisa este campo");
                } else if (c.contains("direccion")) {
                    direccion.marcarError("Revisa este campo");
                } else if (c.contains("postal")) {
                    codigoPostal.marcarError("Revisa este campo");
                } else if (c.contains("poblacion")) {
                    poblacion.marcarError("Revisa este campo");
                }
            }
        }
    }
}
