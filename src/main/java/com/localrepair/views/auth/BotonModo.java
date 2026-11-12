package com.localrepair.views.auth;

import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.Tema;
import javax.swing.JButton;

/** Boton "Modo Oscuro" / "Modo Claro" de las pantallas de acceso. */
class BotonModo extends JButton {

    BotonModo() {
        super("Modo Oscuro");
        putClientProperty("JButton.buttonType", "roundRect");
        addActionListener(e -> Tema.alternar());
        Tema.alCambiar(this::actualizar);
        actualizar();
    }

    private void actualizar() {
        setText(Tema.esOscuro() ? "Modo Claro" : "Modo Oscuro");
        setIcon(Tema.esOscuro() ? Iconos.sol(16, Tema::textoTenue) : Iconos.luna(16, Tema::textoTenue));
        getAccessibleContext().setAccessibleName(getText());
    }
}
