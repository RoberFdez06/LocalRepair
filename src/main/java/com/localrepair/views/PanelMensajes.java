package com.localrepair.views;

import com.localrepair.controllers.GeneralController;
import com.localrepair.dto.ConversacionDTO;
import com.localrepair.util.TextosEnum;
import com.localrepair.views.components.Botones;
import com.localrepair.views.components.DialogoMensajes;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.TablaFiltrable;
import com.localrepair.views.components.TareaAsync;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;

/**
 * Bandeja de mensajes (RF-31) para el cliente y el técnico. Una fila por solicitud y persona con la que se
 * puede hablar, con los mensajes sin leer. El técnico ve aquí también las solicitudes donde su presupuesto
 * aún no está aceptado, así puede leer y contestar antes de tener la obra.
 */
public class PanelMensajes extends PanelNavegable {
    private final GeneralController general;
    private final Runnable alCambiarContador;
    private final TablaFiltrable tabla;
    private final JButton btnAbrir = new JButton("Abrir conversación");
    private final JButton btnActualizar = new JButton("Actualizar");
    private final Etiqueta lblSubtitulo = Etiqueta.tenue(" ");
    private final boolean esTecnico;

    /**
     * @param esTecnico true para el técnico: la otra persona es el cliente
     * @param alCambiarContador se llama al cerrar una conversación para refrescar el contador del menú
     */
    public PanelMensajes(ContextoApp contexto, boolean esTecnico, Runnable alCambiarContador) {
        this.general = contexto.general();
        this.esTecnico = esTecnico;
        this.alCambiarContador = alCambiarContador == null ? () -> { } : alCambiarContador;
        this.tabla = new TablaFiltrable("ID", "Avería", esTecnico ? "Cliente" : "Técnico", "Presupuesto",
            "Estado de la solicitud", "Sin leer", "Conversación");
        construir();
    }

    private void construir() {
        setLayout(new BorderLayout());
        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        Etiqueta titulo = Etiqueta.titulo("Mensajes");
        for (JComponent c : new JComponent[] {titulo, lblSubtitulo}) {
            c.setAlignmentX(LEFT_ALIGNMENT);
            textos.add(c);
        }
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);
        cabecera.setBorder(BorderFactory.createEmptyBorder(22, 28, 12, 28));
        cabecera.add(textos, BorderLayout.CENTER);
        add(cabecera, BorderLayout.NORTH);

        tabla.setPlaceholderFiltro(esTecnico ? "Filtrar por avería o cliente..." : "Filtrar por avería o técnico...");
        tabla.getTabla().removeColumn(tabla.getTabla().getColumnModel().getColumn(6));
        tabla.setAnchoColumna(0, 50);
        tabla.setAnchoColumna(1, 240);
        tabla.setAnchoColumna(2, 170);
        tabla.setAnchoColumna(3, 110);
        tabla.setAnchoColumna(4, 170);
        tabla.setAnchoColumna(5, 80);
        tabla.setAlSeleccionar(fila -> btnAbrir.setEnabled(fila != null));
        tabla.setAlDobleClic(fila -> abrir());

        Botones.primario(btnAbrir);
        Botones.secundario(btnActualizar);
        btnAbrir.addActionListener(e -> abrir());
        btnActualizar.addActionListener(e -> cargar());
        btnAbrir.setEnabled(false);
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        botones.setOpaque(false);
        botones.add(btnAbrir);
        botones.add(btnActualizar);

        JPanel cuerpo = new JPanel(new BorderLayout(0, 12));
        cuerpo.setOpaque(false);
        cuerpo.setBorder(BorderFactory.createEmptyBorder(4, 28, 24, 28));
        cuerpo.add(tabla, BorderLayout.CENTER);
        JPanel pie = new JPanel(new BorderLayout(0, 6));
        pie.setOpaque(false);
        pie.add(botones, BorderLayout.NORTH);
        pie.add(Etiqueta.tenue(esTecnico
            ? "Aparecen todas las averías en las que has enviado presupuesto, aunque aún no te lo hayan aceptado."
            : "Aparece cada técnico que te ha enviado presupuesto. Doble clic o Enter abren la conversación."),
            BorderLayout.SOUTH);
        cuerpo.add(pie, BorderLayout.SOUTH);
        add(cuerpo, BorderLayout.CENTER);
    }

    @Override
    public void alMostrarse(Object parametro) {
        cargar();
    }

    private void cargar() {
        TareaAsync.ejecutar(this, "Cargando mensajes...", general::misConversaciones, r -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            List<Object[]> filas = new ArrayList<>();
            int sinLeer = 0;
            for (ConversacionDTO c : r.valor()) {
                sinLeer += c.noLeidos();
                filas.add(new Object[] {"#" + c.idSolicitud(), c.tituloSolicitud(), c.nombreOtro(),
                    c.estadoPresupuesto() == null ? "-" : TextosEnum.presupuesto(c.estadoPresupuesto()),
                    c.estadoSolicitud() == null ? "-" : TextosEnum.solicitud(c.estadoSolicitud()),
                    c.noLeidos() == 0 ? "" : String.valueOf(c.noLeidos()), c});
            }
            tabla.setFilas(filas);
            lblSubtitulo.setText(filas.isEmpty()
                ? (esTecnico ? "Cuando envíes un presupuesto podrás hablar aquí con el cliente."
                    : "Cuando un técnico te envíe un presupuesto podrás hablar aquí con él.")
                : sinLeer == 0 ? "No tienes mensajes sin leer."
                : sinLeer == 1 ? "Tienes 1 mensaje sin leer." : "Tienes " + sinLeer + " mensajes sin leer.");
            btnAbrir.setEnabled(tabla.filaSeleccionada() != null);
            alCambiarContador.run();
        });
    }

    private void abrir() {
        Object[] fila = tabla.filaSeleccionada();
        if (fila == null) {
            return;
        }
        ConversacionDTO c = (ConversacionDTO) fila[6];
        int idSolicitud = c.idSolicitud();
        int idOtro = c.idOtroUsuario();
        DialogoMensajes.abrir(this, "Mensajes con " + c.nombreOtro() + " · " + c.tituloSolicitud(), idOtro,
            c.nombreOtro(),
            () -> general.listarConversacion(idSolicitud, idOtro),
            texto -> general.enviar(idSolicitud, idOtro, texto),
            () -> general.marcarLeidos(idSolicitud, idOtro));
        // El diálogo es modal: al volver aquí ya está cerrado y los contadores pueden haber cambiado.
        cargar();
    }
}
