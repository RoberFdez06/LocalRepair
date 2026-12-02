package com.localrepair.views.admin;

import com.localrepair.enums.RolUsuario;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.VentanaPrincipal;

/** Crea y registra los paneles del administrador (V-12 a V-14) en la ventana principal. */
public final class PanelesAdmin {
    private PanelesAdmin() {
    }

    public static void registrar(VentanaPrincipal ventana, ContextoApp contexto) {
        ventana.registrarPanel("credenciales", "Credenciales", new PanelAcreditaciones(contexto),
            RolUsuario.ADMINISTRADOR, true);
        ventana.registrarPanel("cuentas", "Cuentas", new PanelCuentas(contexto),
            RolUsuario.ADMINISTRADOR, true);
        ventana.registrarPanel("categorias", "Categorías", new PanelCategorias(contexto),
            RolUsuario.ADMINISTRADOR, true);
        ventana.registrarPanel("analitica", "Analítica e IA", new PanelDashboard(contexto),
            RolUsuario.ADMINISTRADOR, true);
    }
}
