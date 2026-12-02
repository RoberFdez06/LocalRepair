package com.localrepair.views.admin;

import com.localrepair.models.SolicitudAveria;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.GaleriaFotos;
import com.localrepair.views.components.InsigniaUrgencia;
import com.localrepair.views.components.TablaFiltrable;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tema;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;

/** Pestana de disputas de V-13 (CU-24): reembolsar al cliente o liberar el pago al profesional. */
class PanelDisputas extends JPanel {
    private final ContextoApp contexto;
    private final Consumer<Integer> alContar;
    private final TablaFiltrable tabla = new TablaFiltrable("ID", "Avería", "Urgencia", "Creada");
    private final Map<String, SolicitudAveria> porId = new HashMap<>();
    private final Etiqueta aviso = Etiqueta.tenue("Cargando disputas...");
    private final DetalleDisputa detalle;
    private final GaleriaFotos fotos;
    private int fotosMostradas = -1;
    // Por solicitud: true si el cliente registró un pago. Sin entrada = detalle aún sin cargar.
    private final Map<Integer, Boolean> hayPago = new HashMap<>();
    private final JButton btnReembolsar = new JButton("Reembolsar al cliente");
    private final JButton btnLiberar = new JButton("Liberar pago al profesional");

    PanelDisputas(ContextoApp contexto, Consumer<Integer> alContar) {
        super(new BorderLayout(0, 10));
        this.contexto = contexto;
        this.alContar = alContar;
        this.detalle = new DetalleDisputa(contexto);
        // Cuando llega el detalle se sabe si hay pago registrado y se ajustan los botones.
        this.detalle.setAlCargar(d -> {
            hayPago.put(d.idSolicitud(), d.estadoPago() != null);
            actualizarBotones();
        });
        this.fotos = new GaleriaFotos(contexto.admin()::fotosDe);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        tabla.setPlaceholderFiltro("Filtrar disputas...");
        tabla.setRenderer(2, InsigniaUrgencia.renderer());
        tabla.setAnchoColumna(0, 50);
        tabla.setAnchoColumna(1, 180);
        tabla.setAnchoColumna(2, 130);
        tabla.setAnchoColumna(3, 120);
        tabla.setAlSeleccionar(fila -> actualizarBotones());
        add(aviso, BorderLayout.NORTH);
        // Lista a la izquierda y detalle de la disputa elegida a la derecha.
        JPanel centro = new JPanel(new GridLayout(1, 2, 12, 0));
        centro.setOpaque(false);
        centro.add(tabla);
        centro.add(detalle);
        add(centro, BorderLayout.CENTER);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botones.setOpaque(false);
        btnReembolsar.addActionListener(e -> resolver(true));
        btnLiberar.setBackground(Tema.AZUL);
        btnLiberar.setForeground(Tema.BLANCO);
        btnLiberar.addActionListener(e -> resolver(false));
        botones.add(btnReembolsar);
        botones.add(btnLiberar);
        JPanel pie = new JPanel(new BorderLayout(0, 10));
        pie.setOpaque(false);
        JPanel bloqueFotos = new JPanel(new BorderLayout(0, 4));
        bloqueFotos.setOpaque(false);
        bloqueFotos.add(Etiqueta.tenue("Fotos de la avería seleccionada"), BorderLayout.NORTH);
        bloqueFotos.add(fotos, BorderLayout.CENTER);
        pie.add(bloqueFotos, BorderLayout.CENTER);
        pie.add(botones, BorderLayout.SOUTH);
        add(pie, BorderLayout.SOUTH);
        actualizarBotones();
    }

    void cargar() {
        TareaAsync.ejecutar(this, "Cargando disputas...", contexto.admin()::listarDisputas, r -> {
            if (!r.ok()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            porId.clear();
            hayPago.clear();
            List<Object[]> filas = new ArrayList<>();
            for (SolicitudAveria s : r.valor()) {
                String id = "#" + s.getIdSolicitud();
                porId.put(id, s);
                filas.add(new Object[] {id, s.getTitulo(), s.getUrgencia(),
                    CeldasAdmin.fecha(s.getFechaCreacion())});
            }
            tabla.setFilas(filas);
            aviso.setText(filas.isEmpty() ? "No hay disputas abiertas."
                : filas.size() + " disputa(s) pendientes de mediación.");
            alContar.accept(filas.size());
            actualizarBotones();
        });
    }

    private void actualizarBotones() {
        Object[] seleccion = tabla.filaSeleccionada();
        boolean hay = seleccion != null;
        SolicitudAveria elegida = hay ? porId.get(seleccion[0].toString()) : null;
        if (elegida == null) {
            detalle.limpiar();
            fotos.limpiar();
        } else {
            detalle.cargar(elegida.getIdSolicitud());
            if (elegida.getIdSolicitud() != fotosMostradas) {
                fotos.cargar(elegida.getIdSolicitud());
            }
        }
        fotosMostradas = elegida == null ? -1 : elegida.getIdSolicitud();
        Boolean pago = elegida == null ? null : hayPago.get(elegida.getIdSolicitud());
        btnReembolsar.setEnabled(hay);
        btnReembolsar.setText(Boolean.FALSE.equals(pago) ? "Cancelar obra sin reembolso" : "Reembolsar al cliente");
        // Sin pago no hay dinero que liberar: solo se puede cancelar la obra.
        btnLiberar.setEnabled(hay && Boolean.TRUE.equals(pago));
        btnLiberar.setToolTipText(Boolean.FALSE.equals(pago)
            ? "El cliente no ha registrado ningún pago, no hay dinero que liberar. Solo puedes cancelar la obra."
            : null);
    }

    private void resolver(boolean reembolsar) {
        Object[] fila = tabla.filaSeleccionada();
        SolicitudAveria s = fila == null ? null : porId.get(fila[0].toString());
        if (s == null) {
            return;
        }
        String decision;
        if (!reembolsar) {
            decision = "liberar el pago al profesional";
        } else if (Boolean.FALSE.equals(hayPago.get(s.getIdSolicitud()))) {
            decision = "cancelar la obra. El cliente no ha registrado ningún pago y no hay nada que reembolsar";
        } else {
            decision = "reembolsar el pago al cliente";
        }
        int maximo = contexto.admin().maxMotivoDisputa();
        String motivo = Dialogos.pedirTexto(this, "Resolver disputa",
            "Vas a " + decision + " en «" + s.getTitulo() + "».\nMotivo de la resolución (obligatorio, máximo "
                + maximo + " caracteres):");
        if (motivo == null) {
            return;
        }
        if (motivo.isBlank()) {
            Dialogos.aviso(this, "El motivo es obligatorio.");
            return;
        }
        if (motivo.trim().length() > maximo) {
            Dialogos.aviso(this, "El motivo admite como máximo " + maximo + " caracteres. Ahora tiene "
                + motivo.trim().length() + ". Resúmelo un poco.");
            return;
        }
        int id = s.getIdSolicitud();
        // Evita una segunda resolución con doble clic mientras se guarda la primera.
        btnReembolsar.setEnabled(false);
        btnLiberar.setEnabled(false);
        TareaAsync.ejecutar(this, "Resolviendo disputa...", () -> contexto.admin().resolverDisputa(id, reembolsar,
            motivo.trim()), r -> {
                actualizarBotones();
                if (r.ok()) {
                    Dialogos.exito(this, "Disputa resuelta.");
                    cargar();
                } else {
                    Dialogos.error(this, r.mensaje());
                }
            });
    }
}
