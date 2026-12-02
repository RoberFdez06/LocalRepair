package com.localrepair.views.profesional;

import com.localrepair.enums.RolUsuario;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.PanelMensajes;
import com.localrepair.views.VentanaPrincipal;

/** Crea y registra las pantallas del profesional (V-08 a V-11 y el perfil). */
public final class PanelesProfesional {

    private PanelesProfesional() {
    }

    public static void registrar(VentanaPrincipal ventana, ContextoApp contexto) {
        ventana.registrarPanel("marketplace", "Marketplace",
            new PanelMarketplace(contexto, ventana), RolUsuario.PROFESIONAL, true);
        ventana.registrarPanel("emitir", "Emitir presupuesto",
            new FormularioPresupuesto(contexto, ventana), RolUsuario.PROFESIONAL, false);
        ventana.registrarPanel("agenda", "Mi agenda",
            new PanelAgenda(contexto, ventana), RolUsuario.PROFESIONAL, true);
        ventana.registrarPanel("obras", "Mis obras",
            new PanelObraActiva(contexto, ventana), RolUsuario.PROFESIONAL, true);
        ventana.registrarPanel("mensajes", "Mensajes",
            new PanelMensajes(contexto, true, ventana::refrescarContadores), RolUsuario.PROFESIONAL, true);
        ventana.registrarPanel("perfil", "Mi perfil",
            new PanelPerfilProfesional(contexto, ventana), RolUsuario.PROFESIONAL, true);
    }
}
