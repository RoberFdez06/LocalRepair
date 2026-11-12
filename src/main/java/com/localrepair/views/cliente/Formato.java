package com.localrepair.views.cliente;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formato de importes y fechas para las vistas del cliente. */
final class Formato {
    private static final Locale ES = new Locale("es", "ES");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DIA_CORTO = DateTimeFormatter.ofPattern("EEE dd/MM", ES);

    private Formato() {
    }

    static String euros(BigDecimal importe) {
        return NumberFormat.getCurrencyInstance(ES).format(importe == null ? BigDecimal.ZERO : importe);
    }

    static String fecha(LocalDateTime f) {
        return f == null ? "-" : f.format(FECHA);
    }

    static String fecha(LocalDate f) {
        return f == null ? "-" : f.format(FECHA);
    }

    static String diaCorto(LocalDate f) {
        String s = f.format(DIA_CORTO);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Minusculas y sin tildes, para comparar nombres de campos y de categorias. */
    static String normalizar(String s) {
        if (s == null) {
            return "";
        }
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(ES).trim();
    }

    /** Boton de accion principal en azul (el estilo no depende del modo). */
    static void primario(javax.swing.JButton boton) {
        boton.putClientProperty(com.formdev.flatlaf.FlatClientProperties.STYLE,
            "background: #2563EB; foreground: #FFFFFF; borderColor: #2563EB; hoverBackground: #1D4ED8; "
                + "pressedBackground: #1E40AF; focusedBorderColor: #93C5FD");
    }

    static String escapar(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
