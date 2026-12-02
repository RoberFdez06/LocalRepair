package com.localrepair.views;

import com.localrepair.models.Usuario;

/** Lo que las vistas necesitan de la ventana principal para cambiar de pantalla. */
public interface Navegador {
    void irA(String clave);

    /** El parametro llega a PanelNavegable.alMostrarse (por ejemplo el id de una solicitud). */
    void irA(String clave, Object parametro);

    /** Refresca el nombre y las iniciales que se ven en el menú y la barra superior tras editar el perfil. */
    void refrescarUsuario(Usuario usuario);
}
