package com.localrepair.views.profesional;

import com.localrepair.enums.RolUsuario;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.VentanaPrincipal;

/** Crea y registra las pantallas del profesional (V-08 a V-11 y el perfil). */
public final class PanelesProfesional {

    private PanelesProfesional() {
    }

    public static void registrar(VentanaPrincipal ventana, ContextoApp contexto) {
        ventana.registrarPanel("marketplace", "Marketplace", "V-08",
            new PanelMarketplace(contexto, ventana), RolUsuario.PROFESIONAL, true);
        ventana.registrarPanel("emitir", "Emitir presupuesto", "V-09",
            new FormularioPresupuesto(contexto, ventana), RolUsuario.PROFESIONAL, false);
        ventana.registrarPanel("agenda", "Mi agenda", "V-10",
            new PanelAgenda(contexto, ventana), RolUsuario.PROFESIONAL, true);
        ventana.registrarPanel("obras", "Mis obras", "V-11",
            new PanelObraActiva(contexto, ventana), RolUsuario.PROFESIONAL, true);
        ventana.registrarPanel("perfil", "Mi perfil", "RF-12",
            new PanelPerfilProfesional(contexto, ventana), RolUsuario.PROFESIONAL, true);
    }
}
