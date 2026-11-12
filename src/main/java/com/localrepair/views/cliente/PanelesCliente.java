package com.localrepair.views.cliente;

import com.localrepair.enums.RolUsuario;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.VentanaPrincipal;

/** Crea y registra en la ventana principal todas las pantallas del rol CLIENTE. */
public final class PanelesCliente {
    private PanelesCliente() {
    }

    public static void registrar(VentanaPrincipal v, ContextoApp ctx) {
        RolUsuario rol = RolUsuario.CLIENTE;
        v.registrarPanel("dashboard", "Dashboard", "V-03", new PanelDashboard(ctx, v), rol, true);
        v.registrarPanel("publicar", "Publicar avería", "V-04", new PanelNuevaSolicitud(ctx, v), rol, true);
        v.registrarPanel("presupuestos", "Presupuestos", "V-05", new PanelMisSolicitudes(ctx, v), rol, true);
        v.registrarPanel("comparador", "Comparador", "V-05", new PanelComparador(ctx, v), rol, false);
        v.registrarPanel("agendar", "Agendar", "V-06", new PanelReservaCita(ctx, v), rol, false);
        v.registrarPanel("libro", "Libro técnico", "V-07", new PanelLibroTecnico(ctx), rol, true);
    }
}
