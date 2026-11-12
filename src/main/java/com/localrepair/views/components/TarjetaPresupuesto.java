package com.localrepair.views.components;

import com.localrepair.dto.PresupuestoConProfesionalDTO;
import com.localrepair.models.Presupuesto;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** Tarjeta de un presupuesto para el comparador (V-05). Solo muestra datos del DTO y avisa por listeners. */
public class TarjetaPresupuesto extends Tarjeta {
    private static final NumberFormat EUROS = NumberFormat.getCurrencyInstance(new Locale("es", "ES"));

    private final PresupuestoConProfesionalDTO dto;
    private final JPanel cabeceraDerecha = new JPanel();
    private final JButton btnAceptar = new JButton("Aceptar y Agendar");
    private final JButton btnDetalle = new JButton("Ver Detalle");
    private final Box acreditacion = Box.createHorizontalBox();

    /**
     * @param mejorPrecio muestra la insignia "Mejor precio" y resalta la tarjeta
     * @param verDetalle  accion de "Ver Detalle" (puede ser null)
     * @param aceptar     accion de "Aceptar y Agendar" (puede ser null)
     */
    public TarjetaPresupuesto(PresupuestoConProfesionalDTO dto, boolean mejorPrecio, Runnable verDetalle,
                              Runnable aceptar) {
        this.dto = dto;
        Presupuesto p = dto.presupuesto();
        setLayout(new BorderLayout(0, 10));
        setResaltada(mejorPrecio);

        // Cabecera: etiqueta TECNICO, nombre, estrellas y resena.
        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);
        JPanel izquierda = new JPanel();
        izquierda.setOpaque(false);
        izquierda.setLayout(new BoxLayout(izquierda, BoxLayout.Y_AXIS));
        Etiqueta lblTecnico = new Etiqueta("TÉCNICO", Etiqueta.Estilo.MONO);
        Etiqueta lblNombre = new Etiqueta(dto.nombreProfesional(), Etiqueta.Estilo.NEGRITA);
        lblNombre.setFont(lblNombre.getFont().deriveFont(lblNombre.getFont().getSize2D() + 3f));
        double puntuacion = dto.puntuacionMedia() == null ? 0 : dto.puntuacionMedia().doubleValue();
        JPanel filaEstrellas = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 6, 0));
        filaEstrellas.setOpaque(false);
        filaEstrellas.add(new Estrellas(puntuacion));
        filaEstrellas.add(new Etiqueta(puntuacion > 0 ? String.format(new Locale("es"), "%.1f", puntuacion)
            : "Sin valoraciones", Etiqueta.Estilo.TENUE));
        izquierda.add(lblTecnico);
        izquierda.add(lblNombre);
        izquierda.add(filaEstrellas);
        for (var c : izquierda.getComponents()) {
            ((javax.swing.JComponent) c).setAlignmentX(0f);
        }
        cabecera.add(izquierda, BorderLayout.CENTER);

        cabeceraDerecha.setOpaque(false);
        cabeceraDerecha.setLayout(new BoxLayout(cabeceraDerecha, BoxLayout.Y_AXIS));
        if (mejorPrecio) {
            Pastilla mejor = new Pastilla() {
                {
                    configurar("Mejor precio", Tema::verde, false);
                }
            };
            cabeceraDerecha.add(mejor);
        }
        cabecera.add(cabeceraDerecha, BorderLayout.EAST);

        JPanel norte = new JPanel(new BorderLayout(0, 6));
        norte.setOpaque(false);
        norte.add(cabecera, BorderLayout.NORTH);
        String resena = p.getDescripcion();
        if (resena != null && !resena.isBlank()) {
            JLabel lblResena = new Etiqueta("<html><i>" + escapar(recortar(resena, 120)) + "</i></html>",
                Etiqueta.Estilo.TENUE);
            norte.add(lblResena, BorderLayout.CENTER);
        }
        acreditacion.setAlignmentX(0f);
        norte.add(acreditacion, BorderLayout.SOUTH);
        add(norte, BorderLayout.NORTH);

        // Desglose y total.
        JPanel centro = new JPanel();
        centro.setOpaque(false);
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));
        BigDecimal manoObra = p.getHorasEstimadas().multiply(p.getTarifaHoraAplicada());
        centro.add(fila("Mano de obra (" + p.getHorasEstimadas().stripTrailingZeros().toPlainString() + " h × "
            + EUROS.format(p.getTarifaHoraAplicada()) + ")", EUROS.format(manoObra)));
        centro.add(fila("Materiales", EUROS.format(p.getCosteMateriales() == null ? BigDecimal.ZERO
            : p.getCosteMateriales())));
        centro.add(Box.createVerticalStrut(8));
        Etiqueta total = new Etiqueta(EUROS.format(p.getImporteTotal()), Etiqueta.Estilo.TITULO_GRANDE);
        JPanel filaTotal = new JPanel(new BorderLayout());
        filaTotal.setOpaque(false);
        filaTotal.add(new Etiqueta("Importe total", Etiqueta.Estilo.TENUE), BorderLayout.WEST);
        filaTotal.add(total, BorderLayout.EAST);
        centro.add(filaTotal);
        centro.add(fila("Comisión de plataforma incluida", EUROS.format(p.getComisionPlataforma())));
        add(centro, BorderLayout.CENTER);

        // Botones.
        JPanel botones = new JPanel(new GridLayout(1, 2, 8, 0));
        botones.setOpaque(false);
        botones.setBorder(new EmptyBorder(6, 0, 0, 0));
        btnDetalle.addActionListener(e -> {
            if (verDetalle != null) {
                verDetalle.run();
            }
        });
        btnAceptar.putClientProperty("JButton.buttonType", "default");
        btnAceptar.addActionListener(e -> {
            if (aceptar != null) {
                aceptar.run();
            }
        });
        botones.add(btnDetalle);
        botones.add(btnAceptar);
        add(botones, BorderLayout.SOUTH);
        setPreferredSize(new Dimension(300, 340));
    }

    public PresupuestoConProfesionalDTO getDto() {
        return dto;
    }

    /** Muestra "Acreditado en {categoria}" con un check verde. */
    public void mostrarAcreditado(String categoria) {
        acreditacion.removeAll();
        JLabel l = new Etiqueta("Acreditado en " + categoria, Iconos.check(16, Tema::verde), Etiqueta.Estilo.TENUE);
        l.setForeground(Tema.verde());
        acreditacion.add(l);
        acreditacion.revalidate();
    }

    /** Desactiva los botones (por ejemplo si el presupuesto ya no esta EMITIDO). */
    public void setAccionesActivas(boolean activas) {
        btnAceptar.setEnabled(activas);
    }

    private static JPanel fila(String izq, String der) {
        JPanel f = new JPanel(new BorderLayout());
        f.setOpaque(false);
        f.add(new Etiqueta(izq, Etiqueta.Estilo.TENUE), BorderLayout.WEST);
        f.add(new Etiqueta(der, Etiqueta.Estilo.NORMAL), BorderLayout.EAST);
        f.setBorder(new EmptyBorder(2, 0, 2, 0));
        return f;
    }

    private static String recortar(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    private static String escapar(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
