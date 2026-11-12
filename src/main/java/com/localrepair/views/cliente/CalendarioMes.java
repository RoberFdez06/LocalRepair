package com.localrepair.views.cliente;

import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.Tema;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;

/** Calendario mensual hecho con paneles. Los dias pasados quedan deshabilitados. */
class CalendarioMes extends JPanel {
    private static final Locale ES = new Locale("es", "ES");
    private static final String[] CABECERAS = {"L", "M", "X", "J", "V", "S", "D"};

    private YearMonth mes = YearMonth.now();
    private LocalDate seleccionado;
    private Consumer<LocalDate> alSeleccionar = f -> { };
    private final Etiqueta lblMes = new Etiqueta("", Etiqueta.Estilo.NEGRITA);
    private final JPanel rejilla = new JPanel(new GridLayout(0, 7, 4, 4));
    private final JButton btnAnterior = new JButton(Iconos.flechaIzquierda(16, Tema::texto));
    private final JButton btnSiguiente = new JButton(Iconos.flecha(16, Tema::texto));

    CalendarioMes() {
        super(new BorderLayout(0, 10));
        setOpaque(false);
        lblMes.setFont(lblMes.getFont().deriveFont(Font.BOLD, lblMes.getFont().getSize2D() + 1f));
        btnAnterior.putClientProperty("JButton.buttonType", "borderless");
        btnSiguiente.putClientProperty("JButton.buttonType", "borderless");
        btnAnterior.getAccessibleContext().setAccessibleName("Mes anterior");
        btnSiguiente.getAccessibleContext().setAccessibleName("Mes siguiente");
        btnAnterior.addActionListener(e -> cambiarMes(-1));
        btnSiguiente.addActionListener(e -> cambiarMes(1));
        JPanel flechas = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        flechas.setOpaque(false);
        flechas.add(btnAnterior);
        flechas.add(btnSiguiente);
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);
        cabecera.add(lblMes, BorderLayout.WEST);
        cabecera.add(flechas, BorderLayout.EAST);
        rejilla.setOpaque(false);
        add(cabecera, BorderLayout.NORTH);
        add(rejilla, BorderLayout.CENTER);
        pintarMes();
    }

    void setAlSeleccionar(Consumer<LocalDate> accion) {
        this.alSeleccionar = accion;
    }

    LocalDate getSeleccionado() {
        return seleccionado;
    }

    /** Muestra el mes de la fecha y la marca como elegida (sin avisar al oyente). */
    void seleccionar(LocalDate fecha) {
        seleccionado = fecha;
        if (fecha != null) {
            mes = YearMonth.from(fecha);
        }
        pintarMes();
    }

    private void cambiarMes(int delta) {
        mes = mes.plusMonths(delta);
        pintarMes();
    }

    private void pintarMes() {
        String nombre = mes.getMonth().getDisplayName(TextStyle.FULL, ES);
        lblMes.setText(Character.toUpperCase(nombre.charAt(0)) + nombre.substring(1) + " de " + mes.getYear());
        btnAnterior.setEnabled(mes.isAfter(YearMonth.now()));
        rejilla.removeAll();
        for (String c : CABECERAS) {
            Etiqueta e = new Etiqueta(c, Etiqueta.Estilo.PEQUENA);
            e.setHorizontalAlignment(Etiqueta.CENTER);
            rejilla.add(e);
        }
        LocalDate primero = mes.atDay(1);
        int hueco = primero.getDayOfWeek().getValue() - DayOfWeek.MONDAY.getValue();
        for (int i = 0; i < hueco; i++) {
            rejilla.add(new JPanel() {
                {
                    setOpaque(false);
                }
            });
        }
        LocalDate hoy = LocalDate.now();
        for (int d = 1; d <= mes.lengthOfMonth(); d++) {
            rejilla.add(new Dia(mes.atDay(d), hoy));
        }
        rejilla.revalidate();
        rejilla.repaint();
    }

    /** Un dia del calendario. */
    private final class Dia extends JComponent {
        private final LocalDate fecha;
        private final boolean pasado;
        private final boolean hoy;

        Dia(LocalDate fecha, LocalDate hoy) {
            this.fecha = fecha;
            this.pasado = fecha.isBefore(hoy);
            this.hoy = fecha.equals(hoy);
            setPreferredSize(new Dimension(40, 36));
            setFocusable(!pasado);
            setEnabled(!pasado);
            getAccessibleContext().setAccessibleName("Día " + fecha.getDayOfMonth()
                + (pasado ? " (no disponible)" : ""));
            if (!pasado) {
                setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        elegir();
                    }
                });
                addKeyListener(new KeyAdapter() {
                    @Override
                    public void keyPressed(KeyEvent e) {
                        if (e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_SPACE) {
                            elegir();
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
            }
        }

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

        private void elegir() {
            seleccionado = fecha;
            requestFocusInWindow();
            rejilla.repaint();
            alSeleccionar.accept(fecha);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean elegido = fecha.equals(seleccionado);
            RoundRectangle2D forma = new RoundRectangle2D.Double(1, 1, getWidth() - 3, getHeight() - 3, 8, 8);
            if (elegido) {
                g.setColor(Tema.AZUL);
                g.fill(forma);
            }
            if (hoy && !elegido) {
                g.setColor(Tema.azul());
                g.setStroke(new BasicStroke(1.5f));
                g.draw(forma);
            } else if (isFocusOwner() && !elegido) {
                g.setColor(Tema.borde());
                g.setStroke(new BasicStroke(2f));
                g.draw(forma);
            }
            g.setFont(getFont().deriveFont(elegido ? Font.BOLD : Font.PLAIN));
            g.setColor(elegido ? Tema.BLANCO : pasado ? Tema.conAlfa(Tema.textoTenue(), 120) : Tema.texto());
            FontMetrics fm = g.getFontMetrics();
            String t = String.valueOf(fecha.getDayOfMonth());
            g.drawString(t, (getWidth() - fm.stringWidth(t)) / 2, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }
}
