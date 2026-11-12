package com.localrepair.views;

/** Lo que las vistas necesitan de la ventana principal para cambiar de pantalla. */
public interface Navegador {
    void irA(String clave);

    /** El parametro llega a PanelNavegable.alMostrarse (por ejemplo el id de una solicitud). */
    void irA(String clave, Object parametro);
}
