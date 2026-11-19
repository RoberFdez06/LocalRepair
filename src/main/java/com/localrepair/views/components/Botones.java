package com.localrepair.views.components;

import com.formdev.flatlaf.FlatClientProperties;
import javax.swing.JButton;

// Estilos de botón: primario (azul de acento, igual en claro y oscuro) y secundario (contorno con colores del tema).
public final class Botones {
    private Botones() {
    }

    public static void primario(JButton boton) {
        boton.putClientProperty("JButton.buttonType", "roundRect");
        boton.putClientProperty(FlatClientProperties.STYLE,
            "background: #2563EB; foreground: #FFFFFF; borderColor: #2563EB; hoverBackground: #1D4ED8; "
                + "pressedBackground: #1E40AF; focusedBorderColor: #93C5FD");
    }

    /** Botón de acción secundaria: esquinas redondeadas, fondo y borde del tema, sigue al modo claro u oscuro. */
    public static void secundario(JButton boton) {
        boton.putClientProperty("JButton.buttonType", "roundRect");
        boton.putClientProperty(FlatClientProperties.STYLE,
            "background: $Button.background; foreground: $Button.foreground; borderColor: $Button.borderColor; "
                + "hoverBackground: $Button.hoverBackground; pressedBackground: $Button.pressedBackground");
    }
}
