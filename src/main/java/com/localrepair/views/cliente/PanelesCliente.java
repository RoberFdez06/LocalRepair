package com.localrepair.views.cliente;

import com.localrepair.enums.RolUsuario;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.PanelMensajes;
import com.localrepair.views.VentanaPrincipal;

/** Crea y registra en la ventana principal todas las pantallas del rol CLIENTE. */
public final class PanelesCliente {
    private PanelesCliente() {
    }

    public static void registrar(VentanaPrincipal v, ContextoApp ctx) {
        RolUsuario rol = RolUsuario.CLIENTE;
        v.registrarPanel("dashboard", "Dashboard", new PanelDashboard(ctx, v), rol, true);
        v.registrarPanel("publicar", "Publicar avería", new PanelNuevaSolicitud(ctx, v), rol, true);
        v.registrarPanel("presupuestos", "Mis solicitudes", new PanelMisSolicitudes(ctx, v), rol, true);
        v.registrarPanel("comparador", "Comparador", new PanelComparador(ctx, v), rol, false);
        v.registrarPanel("agendar", "Agendar", new PanelReservaCita(ctx, v), rol, false);
        v.registrarPanel("mensajes_cliente", "Mensajes", new PanelMensajes(ctx, false, v::refrescarContadores), rol,
            true);
        v.registrarPanel("libro", "Libro técnico", new PanelLibroTecnico(ctx, v), rol, true);
        v.registrarPanel("perfil_cliente", "Mi perfil", new PanelPerfilCliente(ctx, v), rol, true);
    }
}
