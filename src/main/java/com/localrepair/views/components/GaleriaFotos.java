package com.localrepair.views.components;

import com.localrepair.controllers.Resultado;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/** Fila de miniaturas de las fotos de una avería. Se cargan en segundo plano y al pulsar una se amplía. */
public class GaleriaFotos extends JPanel {
    private static final int LADO_NORMAL = 96;
    private static final int ANCHO_AMPLIADA = 760;
    private static final int ALTO_AMPLIADA = 540;

    private final Function<Integer, Resultado<List<String>>> origen;
    private final JPanel fila = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final int lado;
    private int pedido = 0;

    /** origen: llamada al método fotosDe del controlador que corresponda. */
    public GaleriaFotos(Function<Integer, Resultado<List<String>>> origen) {
        this(origen, LADO_NORMAL);
    }

    /** lado: tamaño en píxeles de cada miniatura cuadrada. */
    public GaleriaFotos(Function<Integer, Resultado<List<String>>> origen, int lado) {
        super(new BorderLayout());
        this.origen = origen;
        this.lado = lado;
        setOpaque(false);
        fila.setOpaque(false);
        add(fila, BorderLayout.CENTER);
        mostrarTexto("Sin fotos.");
    }

    /** Vacía la galería (por ejemplo al cambiar de solicitud). */
    public void limpiar() {
        pedido++;
        mostrarTexto("Sin fotos.");
    }

    public void cargar(int idSolicitud) {
        int mio = ++pedido;
        mostrarTexto("Cargando fotos...");
        new SwingWorker<Object, Void>() {
            @Override
            protected Object doInBackground() {
                Resultado<List<String>> r = origen.apply(idSolicitud);
                if (r.esFallo()) {
                    return r.mensaje();
                }
                List<BufferedImage[]> imagenes = new ArrayList<>();
                for (String ruta : r.valor()) {
                    try {
                        BufferedImage original = ImageIO.read(new File(ruta));
                        if (original != null) {
                            // Solo se guardan copias reducidas: el original se libera aquí.
                            imagenes.add(new BufferedImage[] {reducida(original), miniatura(original)});
                        }
                    } catch (java.io.IOException | RuntimeException e) {
                        // Archivo ilegible: se omite.
                    }
                }
                return imagenes;
            }

            @Override
            @SuppressWarnings("unchecked")
            protected void done() {
                if (mio != pedido) {
                    return;
                }
                try {
                    Object res = get();
                    if (res instanceof String mensaje) {
                        mostrarTexto(mensaje);
                        return;
                    }
                    List<BufferedImage[]> imagenes = (List<BufferedImage[]>) res;
                    fila.removeAll();
                    if (imagenes.isEmpty()) {
                        mostrarTexto("Sin fotos.");
                        return;
                    }
                    for (BufferedImage[] par : imagenes) {
                        fila.add(new Miniatura(par[0], par[1]));
                    }
                    refrescar();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException e) {
                    mostrarTexto("No se pudieron cargar las fotos.");
                }
            }
        }.execute();
    }

    // El texto salta de línea para que un aviso largo no se corte en una tarjeta estrecha.
    private void mostrarTexto(String texto) {
        fila.removeAll();
        String seguro = texto == null ? "" : texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        fila.add(Etiqueta.tenue("<html><div style='width:220px'>" + seguro + "</div></html>"));
        refrescar();
    }

    private void refrescar() {
        revalidate();
        repaint();
    }

    private BufferedImage miniatura(BufferedImage origen) {
        double escala = Math.max((double) lado / origen.getWidth(), (double) lado / origen.getHeight());
        int w = (int) Math.ceil(origen.getWidth() * escala);
        int h = (int) Math.ceil(origen.getHeight() * escala);
        BufferedImage salida = new BufferedImage(lado, lado, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = salida.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(origen, (lado - w) / 2, (lado - h) / 2, w, h, null);
        g.dispose();
        return salida;
    }

    /** Copia que cabe en el visor ampliado, para no guardar en memoria la foto original entera. */
    private static BufferedImage reducida(BufferedImage origen) {
        double escala = Math.min(1.0, Math.min((double) ANCHO_AMPLIADA / origen.getWidth(),
            (double) ALTO_AMPLIADA / origen.getHeight()));
        if (escala >= 1.0) {
            return origen;
        }
        int w = Math.max(1, (int) (origen.getWidth() * escala));
        int h = Math.max(1, (int) (origen.getHeight() * escala));
        BufferedImage salida = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = salida.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(origen, 0, 0, w, h, null);
        g.dispose();
        return salida;
    }

    private void ampliar(BufferedImage grande) {
        Window ventana = SwingUtilities.getWindowAncestor(this);
        JDialog dialogo = new JDialog(ventana, "Foto de la avería", JDialog.ModalityType.APPLICATION_MODAL);
        double escala = Math.min(1.0, Math.min((double) ANCHO_AMPLIADA / grande.getWidth(),
            (double) ALTO_AMPLIADA / grande.getHeight()));
        int w = Math.max(1, (int) (grande.getWidth() * escala));
        int h = Math.max(1, (int) (grande.getHeight() * escala));
        JComponent lienzo = new JComponent() {
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setClip(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), Tema.RADIO, Tema.RADIO));
                g.drawImage(grande, 0, 0, getWidth(), getHeight(), null);
                g.dispose();
            }
        };
        lienzo.setPreferredSize(new Dimension(w, h));
        JButton cerrar = new JButton("Cerrar");
        Botones.secundario(cerrar);
        cerrar.addActionListener(e -> dialogo.dispose());
        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pie.setOpaque(false);
        pie.add(cerrar);
        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        contenido.add(lienzo, BorderLayout.CENTER);
        contenido.add(pie, BorderLayout.SOUTH);
        dialogo.setContentPane(contenido);
        dialogo.getRootPane().registerKeyboardAction(e -> dialogo.dispose(),
            javax.swing.KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialogo.getRootPane().setDefaultButton(cerrar);
        dialogo.pack();
        dialogo.setLocationRelativeTo(ventana);
        dialogo.setVisible(true);
    }

    /** Miniatura con esquinas redondeadas; con el clic o con Enter abre la foto grande. */
    private final class Miniatura extends JComponent {
        private final BufferedImage grande;
        private final BufferedImage pequena;

        Miniatura(BufferedImage grande, BufferedImage pequena) {
            this.grande = grande;
            this.pequena = pequena;
            setPreferredSize(new Dimension(lado, lado));
            setFocusable(true);
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            setToolTipText("Pulsa para ampliar la foto");
            getAccessibleContext().setAccessibleName("Foto de la avería, pulsa para ampliar");
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    ampliar(Miniatura.this.grande);
                }
            });
            addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusGained(java.awt.event.FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(java.awt.event.FocusEvent e) {
                    repaint();
                }
            });
            addKeyListener(new java.awt.event.KeyAdapter() {
                @Override
                public void keyPressed(java.awt.event.KeyEvent e) {
                    if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ENTER
                        || e.getKeyCode() == java.awt.event.KeyEvent.VK_SPACE) {
                        ampliar(Miniatura.this.grande);
                    }
                }
            });
        }

        // JComponent no trae contexto accesible: sin esto getAccessibleContext() es null y la galería no pintaba
        // ninguna foto.
        @Override
        public javax.accessibility.AccessibleContext getAccessibleContext() {
            if (accessibleContext == null) {
                accessibleContext = new AccessibleJComponent() {
                    @Override
                    public javax.accessibility.AccessibleRole getAccessibleRole() {
                        return javax.accessibility.AccessibleRole.PUSH_BUTTON;
                    }
                };
            }
            return accessibleContext;
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            RoundRectangle2D forma = new RoundRectangle2D.Double(0, 0, lado - 1, lado - 1, Tema.RADIO, Tema.RADIO);
            g.setClip(forma);
            g.drawImage(pequena, 0, 0, null);
            g.setClip(null);
            g.setColor(isFocusOwner() ? Tema.acento() : Tema.borde());
            g.draw(forma);
            g.dispose();
        }
    }
}
