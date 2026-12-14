package com.localrepair.views.admin;

import com.localrepair.views.components.Tema;
import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.swing.JComponent;
import javax.swing.ToolTipManager;

/** Gráfico de línea de la facturación por meses (RF-26). Dibujado con Java2D y con los colores del tema. */
final class GraficoFacturacion extends JComponent {
    private static final Locale ES = new Locale("es", "ES");
    // A partir de este máximo el eje se escribe en miles de euros.
    private static final double LIMITE_MILES = 10_000;
    private static final int LINEAS_EJE = 4;
    private static final int MARGEN_IZQ = 44;
    private static final int MARGEN_ARRIBA = 22;
    private static final int MARGEN_ABAJO = 24;
    private static final int MARGEN_DER = 12;

    private List<YearMonth> meses = List.of();
    private List<BigDecimal> valores = List.of();
    // Posición x de cada punto, para el tooltip.
    private final List<Double> xPuntos = new ArrayList<>();

    GraficoFacturacion() {
        ToolTipManager.sharedInstance().registerComponent(this);
    }

    void setDatos(Map<YearMonth, BigDecimal> porMes) {
        meses = porMes == null ? List.of() : new ArrayList<>(porMes.keySet());
        valores = porMes == null ? List.of() : new ArrayList<>(porMes.values());
        getAccessibleContext().setAccessibleDescription(resumen());
        repaint();
    }

    // JComponent no trae contexto accesible y getAccessibleContext() devolvería null.
    @Override
    public javax.accessibility.AccessibleContext getAccessibleContext() {
        if (accessibleContext == null) {
            accessibleContext = new AccessibleJComponent() {
                @Override
                public javax.accessibility.AccessibleRole getAccessibleRole() {
                    return javax.accessibility.AccessibleRole.LABEL;
                }
            };
        }
        return accessibleContext;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(320, 200);
    }

    // Al pasar el ratón por un punto se ve el mes y el importe exacto.
    @Override
    public String getToolTipText(MouseEvent e) {
        for (int i = 0; i < xPuntos.size(); i++) {
            if (Math.abs(e.getX() - xPuntos.get(i)) <= 10) {
                return nombreMes(meses.get(i), TextStyle.FULL) + " " + meses.get(i).getYear() + ": "
                    + euros(valores.get(i));
            }
        }
        return null;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(getFont().deriveFont(getFont().getSize2D() - 1.5f));
        FontMetrics fm = g.getFontMetrics();
        xPuntos.clear();
        if (meses.isEmpty()) {
            g.dispose();
            return;
        }

        double maximo = valores.stream().mapToDouble(BigDecimal::doubleValue).max().orElse(0);
        boolean enMiles = maximo >= LIMITE_MILES;
        double divisor = enMiles ? 1000 : 1;
        double paso = pasoRedondo(maximo / divisor / LINEAS_EJE);
        // El tope es el primer múltiplo del paso que llega al máximo. Así la línea no se queda a media altura.
        // Como mucho salen 4 tramos y como poco 1, para cuando todo vale 0.
        int tramos = Math.max(1, (int) Math.ceil(maximo / divisor / paso - 1e-9));
        double tope = paso * tramos;

        int x0 = MARGEN_IZQ;
        int y0 = MARGEN_ARRIBA;
        int ancho = Math.max(10, getWidth() - MARGEN_IZQ - MARGEN_DER);
        int alto = Math.max(10, getHeight() - MARGEN_ARRIBA - MARGEN_ABAJO);

        g.setColor(Tema.textoTenue());
        g.drawString(enMiles ? "Miles de €" : "Euros (€)", 0, fm.getAscent());

        // Líneas horizontales del eje con su valor, repartidas a la misma distancia.
        NumberFormat numero = NumberFormat.getNumberInstance(ES);
        numero.setMaximumFractionDigits(1);
        g.setStroke(new BasicStroke(1f));
        for (int i = 0; i <= tramos; i++) {
            double y = y0 + alto - (double) alto * i / tramos;
            g.setColor(Tema.borde());
            g.draw(new Line2D.Double(x0, y, x0 + ancho, y));
            String etiqueta = numero.format(paso * i);
            g.setColor(Tema.textoTenue());
            g.drawString(etiqueta, x0 - 8 - fm.stringWidth(etiqueta), (int) y + fm.getAscent() / 2 - 1);
        }

        // Puntos de la línea: un mes cada hueco, de izquierda a derecha.
        int n = meses.size();
        double hueco = n > 1 ? (double) (ancho - 16) / (n - 1) : 0;
        double[] xs = new double[n];
        double[] ys = new double[n];
        for (int i = 0; i < n; i++) {
            xs[i] = x0 + 8 + hueco * i;
            ys[i] = y0 + alto - valores.get(i).doubleValue() / divisor / tope * alto;
        }

        Path2D linea = new Path2D.Double();
        Path2D area = new Path2D.Double();
        area.moveTo(xs[0], y0 + alto);
        for (int i = 0; i < n; i++) {
            if (i == 0) {
                linea.moveTo(xs[i], ys[i]);
            } else {
                linea.lineTo(xs[i], ys[i]);
            }
            area.lineTo(xs[i], ys[i]);
        }
        area.lineTo(xs[n - 1], y0 + alto);
        area.closePath();
        g.setColor(Tema.conAlfa(Tema.acento(), Tema.esOscuro() ? 50 : 35));
        g.fill(area);
        g.setColor(Tema.acento());
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(linea);

        for (int i = 0; i < n; i++) {
            Ellipse2D punto = new Ellipse2D.Double(xs[i] - 4, ys[i] - 4, 8, 8);
            xPuntos.add(xs[i]);
            g.setColor(Tema.superficie());
            g.fill(punto);
            g.setColor(Tema.acento());
            g.setStroke(new BasicStroke(2f));
            g.draw(punto);
            String mes = nombreMes(meses.get(i), TextStyle.SHORT);
            g.setColor(Tema.textoTenue());
            g.drawString(mes, (int) xs[i] - fm.stringWidth(mes) / 2, y0 + alto + 8 + fm.getAscent());
        }
        g.dispose();
    }

    // Paso del eje redondo: 1, 2 o 5 por una potencia de 10. Con todo a 0 el paso es 1.
    private static double pasoRedondo(double bruto) {
        if (bruto <= 0) {
            return 1;
        }
        double potencia = Math.pow(10, Math.floor(Math.log10(bruto)));
        double base = bruto / potencia;
        double redondo = base <= 1 ? 1 : base <= 2 ? 2 : base <= 5 ? 5 : 10;
        return redondo * potencia;
    }

    private static String nombreMes(YearMonth mes, TextStyle estilo) {
        String texto = mes.getMonth().getDisplayName(estilo, ES).replace(".", "");
        return texto.substring(0, 1).toUpperCase(ES) + texto.substring(1);
    }

    private static String euros(BigDecimal importe) {
        return NumberFormat.getCurrencyInstance(ES).format(importe);
    }

    // Texto para lectores de pantalla: el gráfico no depende solo de lo que se ve.
    private String resumen() {
        StringBuilder sb = new StringBuilder("Facturación de los últimos 6 meses. ");
        for (int i = 0; i < meses.size(); i++) {
            sb.append(nombreMes(meses.get(i), TextStyle.FULL)).append(": ").append(euros(valores.get(i))).append(". ");
        }
        return sb.toString().trim();
    }
}
