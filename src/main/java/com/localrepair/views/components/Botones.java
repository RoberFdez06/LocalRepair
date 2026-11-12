package com.localrepair.views.components;

import com.formdev.flatlaf.FlatClientProperties;
import javax.swing.JButton;

// Estilo de botón de acción principal (azul de acento), igual en modo claro y oscuro.
public final class Botones {
    private Botones() {
    }

    public static void primario(JButton boton) {
        boton.putClientProperty(FlatClientProperties.STYLE,
            "background: #2563EB; foreground: #FFFFFF; borderColor: #2563EB; hoverBackground: #1D4ED8; "
                + "pressedBackground: #1E40AF; focusedBorderColor: #93C5FD");
    }
}
