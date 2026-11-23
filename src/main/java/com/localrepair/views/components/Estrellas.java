package com.localrepair.views.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.util.function.IntConsumer;
import javax.swing.JComponent;

/** Puntuacion de 1 a 5 estrellas. Solo lectura (admite decimales) o editable con raton y teclado. */
public class Estrellas extends JComponent {
    private static final int TAM = 18;
    private static final int SEP = 3;

    private final boolean editable;
    private double valor;
    private int sobre;
    private IntConsumer alCambiar;

    /** Variante de solo lectura. */
    public Estrellas(double valor) {
        this(valor, false);
    }

    private Estrellas(double valor, boolean editable) {
        this.valor = valor;
        this.editable = editable;
        setOpaque(false);
        if (editable) {
            iniciarEdicion();
        }
    }

    /** Variante editable (1 a 5). Valor inicial 0 = sin puntuar. */
    public static Estrellas editable() {
        return new Estrellas(0, true);
    }

    @Override
    public javax.accessibility.AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) {
            accessibleContext = new AccessibleJComponent() {
                @Override
                public javax.accessibility.AccessibleRole getAccessibleRole() {
                    return javax.accessibility.AccessibleRole.SLIDER;
                }
            };
        }
        return accessibleContext;
    }

    public double getValor() {
        return valor;
    }

    public void setValor(double valor) {
        this.valor = Math.max(0, Math.min(5, valor));
        repaint();
    }

    /** Se llama con la puntuacion (1 a 5) cuando el usuario elige una. */
    public void setAlCambiar(IntConsumer alCambiar) {
        this.alCambiar = alCambiar;
    }

    private void iniciarEdicion() {
        setFocusable(true);
        getAccessibleContext().setAccessibleName("Puntuacion de 1 a 5 estrellas");
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                requestFocusInWindow();
                elegir(estrellaEn(e.getX()));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                sobre = 0;
                repaint();
            }
        });
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                sobre = estrellaEn(e.getX());
                repaint();
            }
        });
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int actual = (int) Math.round(valor);
                if (e.getKeyCode() == KeyEvent.VK_RIGHT || e.getKeyCode() == KeyEvent.VK_UP) {
                    elegir(Math.min(5, actual + 1));
                } else if (e.getKeyCode() == KeyEvent.VK_LEFT || e.getKeyCode() == KeyEvent.VK_DOWN) {
                    elegir(Math.max(1, actual - 1));
                } else if (e.getKeyCode() >= KeyEvent.VK_1 && e.getKeyCode() <= KeyEvent.VK_5) {
                    elegir(e.getKeyCode() - KeyEvent.VK_0);
                }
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
        setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
    }

    private int estrellaEn(int x) {
        return Math.max(1, Math.min(5, x / (TAM + SEP) + 1));
    }

    private void elegir(int n) {
        setValor(n);
        if (alCambiar != null) {
            alCambiar.accept(n);
        }
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(5 * TAM + 4 * SEP + 2, TAM + 2);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color dorado = Tema.esOscuro() ? new Color(0xFBBF24) : new Color(0xF59E0B);
        Color vacio = Tema.esOscuro() ? new Color(0x475569) : new Color(0xCBD5E1);
        double mostrado = editable && sobre > 0 ? sobre : valor;
        for (int i = 0; i < 5; i++) {
            double x = i * (TAM + SEP) + 1;
            Area forma = new Area(Iconos.formaEstrella(x + TAM / 2.0, 1 + TAM / 2.0 + 0.5, TAM / 2.0));
            g.setColor(vacio);
            g.fill(forma);
            double parte = Math.max(0, Math.min(1, mostrado - i));
            if (parte > 0) {
                Area relleno = new Area(forma);
                relleno.intersect(new Area(new Rectangle2D.Double(x, 0, TAM * parte, TAM + 2)));
                g.setColor(dorado);
                g.fill(relleno);
            }
        }
        if (editable && isFocusOwner()) {
            g.setColor(Tema.AZUL);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, Tema.RADIO, Tema.RADIO);
        }
        g.dispose();
    }
}
