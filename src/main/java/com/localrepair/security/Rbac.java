package com.localrepair.security;

import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.models.Usuario;
import java.util.Arrays;
import java.util.logging.Logger;

// Control de acceso por roles (RNF-03). Todo método de servicio empieza llamando a exigirRol.
public final class Rbac {
    private static final Logger LOG = LoggerConfig.getLogger(Rbac.class);

    private Rbac() {
    }

    // Devuelve el usuario de la sesión si su rol está permitido; si no, lanza AccessDeniedException.
    public static Usuario exigirRol(RolUsuario... permitidos) {
        SessionManager sesion = SessionManager.getInstance();
        Usuario usuario = sesion.getUsuarioActual();
        if (usuario == null) {
            LOG.warning("Acceso denegado: no hay sesión iniciada");
            throw new AccessDeniedException("Debes iniciar sesión para realizar esta acción.");
        }
        if (sesion.estaSuspendido(usuario.getIdUsuario())) {
            LOG.warning("Acceso denegado: usuario id " + usuario.getIdUsuario() + " suspendido; se cierra la sesión");
            sesion.cerrarSesion();
            throw new AccessDeniedException("Tu cuenta ha sido suspendida.");
        }
        if (!Arrays.asList(permitidos).contains(usuario.getRol())) {
            LOG.warning("Acceso denegado: usuario id " + usuario.getIdUsuario() + " con rol " + usuario.getRol());
            throw new AccessDeniedException("No tienes permisos para realizar esta acción.");
        }
        sesion.registrarActividad();
        return usuario;
    }

    // Para recursos con dueño: el usuario de la sesión debe ser el propietario.
    public static void exigirPropietario(Usuario usuario, int idPropietario) {
        if (usuario.getIdUsuario() != idPropietario) {
            LOG.warning("Acceso denegado: usuario id " + usuario.getIdUsuario() + " intentó usar un recurso ajeno");
            throw new AccessDeniedException("Este recurso no te pertenece.");
        }
    }
}
