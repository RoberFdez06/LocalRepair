package com.localrepair.views.admin;

import com.localrepair.dto.DetalleDisputaDTO;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Scroll;
import com.localrepair.views.components.Tarjeta;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.TextosEnum;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;

/** Panel de detalle de la disputa seleccionada en V-13 (CU-24). Se carga en segundo plano. */
class DetalleDisputa extends Tarjeta {
    private final ContextoApp contexto;
    private final JPanel contenido = new Contenido();
    private int pedido;
    private int idMostrado = -1;
    private Consumer<DetalleDisputaDTO> alCargar;

    DetalleDisputa(ContextoApp contexto) {
        super(new BorderLayout());
        this.contexto = contexto;
        contenido.setOpaque(false);
        contenido.setLayout(new BoxLayout(contenido, BoxLayout.Y_AXIS));
        JScrollPane scroll = new JScrollPane(contenido, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
            JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        Scroll.configurar(scroll);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        add(scroll, BorderLayout.CENTER);
        mostrarTexto("Selecciona una disputa para ver su detalle.");
    }

    void limpiar() {
        pedido++;
        idMostrado = -1;
        mostrarTexto("Selecciona una disputa para ver su detalle.");
    }

    void cargar(int idSolicitud) {
        if (idSolicitud == idMostrado) {
            return;
        }
        idMostrado = idSolicitud;
        int mio = ++pedido;
        mostrarTexto("Cargando detalle...");
        TareaAsync.ejecutarSilencioso(() -> contexto.admin().detalleDisputa(idSolicitud), r -> {
            // Si mientras tanto se ha elegido otra fila, este resultado ya no vale.
            if (mio != pedido) {
                return;
            }
            if (!r.ok()) {
                idMostrado = -1;
                mostrarTexto(r.mensaje());
                return;
            }
            pintar(r.valor());
            if (alCargar != null) {
                alCargar.accept(r.valor());
            }
        });
    }

    /** Aviso al panel de disputas cuando llega el detalle, para saber si hay pago registrado. */
    void setAlCargar(Consumer<DetalleDisputaDTO> alCargar) {
        this.alCargar = alCargar;
    }

    private void pintar(DetalleDisputaDTO d) {
        contenido.removeAll();
        campo("MOTIVO DE LA DISPUTA", d.motivo() == null ? "Motivo no registrado" : d.motivo());
        campo("DESCRIPCIÓN DE LA AVERÍA", d.descripcion());
        campo("CLIENTE", d.cliente());
        campo("PROFESIONAL", d.profesional() == null ? "Sin profesional asignado" : d.profesional());
        campo("IMPORTE TOTAL", euros(d.importeTotal()));
        campo("COMISIÓN DE PLATAFORMA", euros(d.comision()));
        campo("ESTADO DEL PAGO", d.estadoPago() == null ? "Sin pago registrado" : TextosEnum.pago(d.estadoPago()));
        if (d.estadoPago() != null) {
            boolean sinAdelanto = d.adelanto() == null || d.adelanto().signum() == 0;
            campo("ADELANTO ENVIADO AL TÉCNICO", sinAdelanto ? "No se le ha enviado adelanto"
                : euros(d.adelanto()) + ". Si se reembolsa al cliente, el técnico tiene que devolverlo.");
        }
        refrescar();
    }

    private void mostrarTexto(String texto) {
        contenido.removeAll();
        contenido.add(izquierda(new Etiqueta(html(texto), Etiqueta.Estilo.TENUE)));
        refrescar();
    }

    private void campo(String nombre, String valor) {
        contenido.add(izquierda(Etiqueta.seccion(nombre)));
        contenido.add(izquierda(new Etiqueta(html(valor), Etiqueta.Estilo.NORMAL)));
        contenido.add(Box.createVerticalStrut(10));
    }

    private void refrescar() {
        contenido.revalidate();
        contenido.repaint();
    }

    private static Etiqueta izquierda(Etiqueta e) {
        e.setAlignmentX(Component.LEFT_ALIGNMENT);
        return e;
    }

    /** Texto con salto de línea automático. Se escapa porque lo han escrito los usuarios. */
    private static String html(String texto) {
        String seguro = texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
        return "<html><div style='width:260px'>" + seguro + "</div></html>";
    }

    private static String euros(BigDecimal importe) {
        return importe == null ? "Sin presupuesto aceptado"
            : NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-ES")).format(importe);
    }

    /** Panel que sigue el ancho del visor para que no aparezca desplazamiento horizontal. */
    private static final class Contenido extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int orientacion, int direccion) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int orientacion, int direccion) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
