package com.localrepair.views.admin;

import com.localrepair.dto.AcreditacionPendienteDTO;
import com.localrepair.models.AcreditacionProfesional;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.PanelNavegable;
import com.localrepair.views.components.Botones;
import com.localrepair.views.components.CampoValidado;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.InsigniaEstado;
import com.localrepair.views.components.TablaFiltrable;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tarjeta;
import com.localrepair.views.components.Tema;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import javax.imageio.ImageIO;
import javax.swing.Box;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;

/** V-12 Verificacion de credenciales (CU-21). Solo habla con AdminController. */
public class PanelAcreditaciones extends PanelNavegable {
    private static final String CARTA_VACIO = "vacio";
    private static final String CARTA_IMAGEN = "imagen";
    private static final String CARTA_PDF = "pdf";
    private static final String CARTA_ERROR = "error";
    private static final String MSG_NO_SE_VE = "El documento no se puede ver. Pulsa \"Pedir reenvío\" para "
        + "pedir al profesional que lo vuelva a enviar.";

    private final ContextoApp contexto;
    private final Etiqueta subtitulo = Etiqueta.tenue("Cargando solicitudes...");
    private final TablaFiltrable tabla = new TablaFiltrable("ID", "Técnico", "Categoría", "Enviado", "Estado");
    private final Map<String, AcreditacionPendienteDTO> porId = new HashMap<>();

    private final Etiqueta tituloVisor = new Etiqueta("Documento adjunto", Iconos.documento(16, Tema::textoTenue),
        Etiqueta.Estilo.NEGRITA);
    private final JPanel cartas = new JPanel(new CardLayout());
    private final VisorImagen visorImagen = new VisorImagen();
    private final Etiqueta pdfNombre = new Etiqueta("", Etiqueta.Estilo.NEGRITA);
    private final Etiqueta pdfDatos = Etiqueta.tenue("");
    private final JButton btnAbrir = new JButton("Abrir documento");
    private final JButton btnReenvio = new JButton("Pedir reenvío", Iconos.documento(16, Tema::naranja));
    private final JButton btnRechazar = new JButton("Rechazar", Iconos.cerrar(16, Tema::rojoUrgencia));
    private final JButton btnAprobar = new JButton("Aprobar", Iconos.check(16, Iconos.fijo(Tema.BLANCO)));
    private AcreditacionPendienteDTO seleccionada;
    private int cargaImagen;

    public PanelAcreditaciones(ContextoApp contexto) {
        this.contexto = contexto;
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        add(CeldasAdmin.cabecera("Verificación de credenciales",
            subtitulo), BorderLayout.NORTH);

        configurarTabla();
        JPanel centro = new JPanel(new GridBagLayout());
        centro.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.BOTH;
        gc.weighty = 1;
        gc.gridx = 0;
        gc.weightx = 0.55;
        gc.insets = new Insets(0, 0, 0, 12);
        centro.add(tabla, gc);
        gc.gridx = 1;
        gc.weightx = 0.45;
        gc.insets = new Insets(0, 0, 0, 0);
        centro.add(crearVisor(), gc);
        add(centro, BorderLayout.CENTER);
        mostrar(null);
    }

    private void configurarTabla() {
        tabla.setPlaceholderFiltro("Filtrar por técnico o categoría...");
        tabla.setRenderer(4, InsigniaEstado.renderer());
        tabla.setAnchoColumna(0, 70);
        tabla.setAnchoColumna(1, 160);
        tabla.setAlSeleccionar(fila -> mostrar(fila == null ? null : porId.get(fila[0].toString())));
    }

    private JComponent crearVisor() {
        Tarjeta tarjeta = new Tarjeta(new BorderLayout(0, 10));
        tarjeta.add(tituloVisor, BorderLayout.NORTH);

        cartas.setOpaque(false);
        cartas.add(avisoCentrado("Selecciona una solicitud para ver su documento.", false), CARTA_VACIO);
        cartas.add(visorImagen, CARTA_IMAGEN);
        cartas.add(crearFichaPdf(), CARTA_PDF);
        cartas.add(avisoCentrado(MSG_NO_SE_VE, true), CARTA_ERROR);
        tarjeta.add(cartas, BorderLayout.CENTER);

        JPanel acciones = new JPanel(new GridLayout(1, 3, 10, 0));
        acciones.setOpaque(false);
        btnReenvio.addActionListener(e -> pedirReenvio());
        btnReenvio.getAccessibleContext().setAccessibleName("Pedir reenvío del documento");
        btnRechazar.addActionListener(e -> rechazar());
        Botones.secundario(btnReenvio);
        Botones.secundario(btnRechazar);
        Botones.primario(btnAprobar);
        btnAprobar.addActionListener(e -> aprobar());
        btnRechazar.getAccessibleContext().setAccessibleName("Rechazar acreditación");
        btnAprobar.getAccessibleContext().setAccessibleName("Aprobar acreditación");
        acciones.add(btnReenvio);
        acciones.add(btnRechazar);
        acciones.add(btnAprobar);
        tarjeta.add(acciones, BorderLayout.SOUTH);
        return tarjeta;
    }

    private JComponent crearFichaPdf() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(30, 20, 30, 20));
        JLabel icono = new JLabel(Iconos.documento(56, Tema::textoTenue));
        icono.setAlignmentX(CENTER_ALIGNMENT);
        pdfNombre.setAlignmentX(CENTER_ALIGNMENT);
        pdfDatos.setAlignmentX(CENTER_ALIGNMENT);
        btnAbrir.setAlignmentX(CENTER_ALIGNMENT);
        Botones.primario(btnAbrir);
        btnAbrir.addActionListener(e -> abrirDocumento());
        p.add(Box.createVerticalGlue());
        p.add(icono);
        p.add(Box.createVerticalStrut(8));
        p.add(pdfNombre);
        p.add(Box.createVerticalStrut(4));
        p.add(pdfDatos);
        p.add(Box.createVerticalStrut(16));
        p.add(btnAbrir);
        p.add(Box.createVerticalGlue());
        return p;
    }

    private JComponent avisoCentrado(String texto, boolean error) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        String html = "<html><div style='text-align:center;width:240px'>" + texto + "</div></html>";
        Etiqueta l = error
            ? new Etiqueta(html, Iconos.aviso(28, Tema::naranja), Etiqueta.Estilo.NORMAL)
            : new Etiqueta(html, Etiqueta.Estilo.TENUE);
        l.setHorizontalAlignment(SwingConstants.CENTER);
        if (error) {
            l.setVerticalTextPosition(SwingConstants.BOTTOM);
            l.setHorizontalTextPosition(SwingConstants.CENTER);
        }
        p.add(l);
        return p;
    }

    @Override
    public void alMostrarse(Object parametro) {
        cargar();
    }

    private void cargar() {
        TareaAsync.ejecutar(this, "Cargando solicitudes de acreditación...", contexto.admin()::listarPendientes, r -> {
            if (!r.ok()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            List<AcreditacionPendienteDTO> lista = r.valor();
            porId.clear();
            List<Object[]> filas = new ArrayList<>();
            for (AcreditacionPendienteDTO d : lista) {
                AcreditacionProfesional a = d.acreditacion();
                String id = "AC-" + a.getIdAcreditacion();
                porId.put(id, d);
                filas.add(new Object[] {id, d.nombreProfesional(), d.nombreCategoria(),
                    CeldasAdmin.haceCuanto(a.getFechaSolicitud()), a.getEstadoValidacion()});
            }
            tabla.setFilas(filas);
            subtitulo.setText(lista.size() == 1 ? "1 solicitud de acreditación pendiente"
                : lista.size() + " solicitudes de acreditación pendientes");
            mostrar(null);
        });
    }

    // ---- Visor ----

    private void mostrar(AcreditacionPendienteDTO dto) {
        seleccionada = dto;
        cargaImagen++;
        boolean hay = dto != null;
        btnAprobar.setEnabled(hay);
        btnRechazar.setEnabled(hay);
        btnReenvio.setEnabled(hay);
        CardLayout cl = (CardLayout) cartas.getLayout();
        if (!hay) {
            tituloVisor.setText("Documento adjunto");
            cl.show(cartas, CARTA_VACIO);
            return;
        }
        AcreditacionProfesional a = dto.acreditacion();
        String ruta = a.getDocumentoUrl() == null ? "" : a.getDocumentoUrl();
        File archivo = new File(ruta);
        tituloVisor.setText("AC-" + a.getIdAcreditacion() + " · " + archivo.getName());
        if (ruta.isBlank() || !archivo.isFile()) {
            cl.show(cartas, CARTA_ERROR);
            return;
        }
        String minus = ruta.toLowerCase();
        if (minus.endsWith(".png") || minus.endsWith(".jpg") || minus.endsWith(".jpeg")) {
            cargarImagen(archivo);
        } else {
            pdfNombre.setText(archivo.getName());
            pdfDatos.setText("Licencia " + a.getNumeroLicencia() + " · " + dto.nombreCategoria());
            cl.show(cartas, CARTA_PDF);
        }
    }

    private void cargarImagen(File archivo) {
        int ticket = cargaImagen;
        new SwingWorker<BufferedImage, Void>() {
            @Override
            protected BufferedImage doInBackground() throws IOException {
                return ImageIO.read(archivo);
            }

            @Override
            protected void done() {
                if (ticket != cargaImagen) {
                    return;
                }
                CardLayout cl = (CardLayout) cartas.getLayout();
                try {
                    BufferedImage img = get();
                    if (img == null) {
                        cl.show(cartas, CARTA_ERROR);
                    } else {
                        visorImagen.setImagen(img);
                        cl.show(cartas, CARTA_IMAGEN);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    cl.show(cartas, CARTA_ERROR);
                }
            }
        }.execute();
    }

    private void abrirDocumento() {
        if (seleccionada == null) {
            return;
        }
        File archivo = new File(seleccionada.acreditacion().getDocumentoUrl());
        try {
            if (!java.awt.Desktop.isDesktopSupported() || !archivo.isFile()) {
                throw new IOException("sin visor");
            }
            java.awt.Desktop.getDesktop().open(archivo);
        } catch (IOException | UnsupportedOperationException | SecurityException e) {
            ((CardLayout) cartas.getLayout()).show(cartas, CARTA_ERROR);
            Dialogos.aviso(this, MSG_NO_SE_VE);
        }
    }

    private void pedirReenvio() {
        if (seleccionada == null) {
            return;
        }
        int id = seleccionada.acreditacion().getIdAcreditacion();
        String motivo = Dialogos.pedirTexto(this, "Pedir reenvío del documento",
            "Motivo (obligatorio, máximo 200 caracteres, se enviará al profesional):");
        if (motivo == null) {
            return;
        }
        if (motivo.isBlank()) {
            Dialogos.aviso(this, "El motivo es obligatorio.");
            return;
        }
        TareaAsync.ejecutar(this, "Enviando petición de reenvío...", () -> contexto.admin().pedirReenvio(id, motivo),
            r -> {
                if (r.ok()) {
                    Dialogos.exito(this, "Petición enviada. Se ha avisado al profesional. La solicitud sigue "
                        + "pendiente.");
                    cargar();
                } else {
                    Dialogos.error(this, r.mensaje());
                }
            });
    }

    // ---- Acciones ----

    private void aprobar() {
        if (seleccionada == null) {
            return;
        }
        int id = seleccionada.acreditacion().getIdAcreditacion();
        CampoValidado campoMotivo = new CampoValidado("Motivo (opcional)", "Puedes dejarlo vacío", false);
        Object[] contenido = {"¿Aprobar la acreditación de " + seleccionada.nombreProfesional() + " en "
            + seleccionada.nombreCategoria() + "?\nPodrá emitir presupuestos en esta categoría.", campoMotivo};
        String[] opciones = {"Aprobar", "Cancelar"};
        int eleccion = JOptionPane.showOptionDialog(this, contenido, "Aprobar acreditación",
            JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, Iconos.pregunta(32, Tema::acento),
            opciones, opciones[0]);
        if (eleccion != 0) {
            return;
        }
        String motivo = campoMotivo.getTexto().trim();
        TareaAsync.ejecutar(this, "Aprobando acreditación...", () -> contexto.admin().aprobar(id, motivo), r -> {
            if (r.ok()) {
                Dialogos.exito(this, "Acreditación aprobada. El profesional ya puede emitir presupuestos en "
                    + "esta categoría.");
                cargar();
            } else {
                Dialogos.error(this, r.mensaje());
            }
        });
    }

    private void rechazar() {
        if (seleccionada == null) {
            return;
        }
        int id = seleccionada.acreditacion().getIdAcreditacion();
        String motivo = Dialogos.pedirTexto(this, "Rechazar acreditación",
            "Motivo del rechazo (obligatorio, máximo 200 caracteres, se enviará al profesional):");
        if (motivo == null) {
            return;
        }
        if (motivo.isBlank()) {
            Dialogos.aviso(this, "El motivo del rechazo es obligatorio.");
            return;
        }
        TareaAsync.ejecutar(this, "Rechazando acreditación...", () -> contexto.admin().rechazar(id, motivo), r -> {
            if (r.ok()) {
                Dialogos.exito(this, "Acreditación rechazada. Se ha avisado al profesional.");
                cargar();
            } else {
                Dialogos.error(this, r.mensaje());
            }
        });
    }

    /** Dibuja la imagen del documento escalada para que quepa entera. */
    private static final class VisorImagen extends JComponent {
        private BufferedImage imagen;

        void setImagen(BufferedImage imagen) {
            this.imagen = imagen;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(260, 300);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setColor(Tema.fondo());
            g.fillRoundRect(0, 0, getWidth(), getHeight(), Tema.RADIO, Tema.RADIO);
            if (imagen != null) {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                int margen = 10;
                double escala = Math.min((getWidth() - 2.0 * margen) / imagen.getWidth(),
                    (getHeight() - 2.0 * margen) / imagen.getHeight());
                int w = (int) (imagen.getWidth() * escala);
                int h = (int) (imagen.getHeight() * escala);
                g.drawImage(imagen, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, null);
            }
            g.dispose();
        }
    }
}
