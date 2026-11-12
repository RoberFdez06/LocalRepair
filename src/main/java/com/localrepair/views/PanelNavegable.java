package com.localrepair.views;

import javax.swing.JPanel;

/** Panel que se puede mostrar desde el menu o desde otra vista. */
public class PanelNavegable extends JPanel {

    public PanelNavegable() {
        setOpaque(false);
    }

    /** Se llama cada vez que el panel pasa a verse. Aqui se recargan los datos (con TareaAsync). */
    public void alMostrarse(Object parametro) {
    }
}
