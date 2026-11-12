package com.localrepair.services;

import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.MetricasDashboardDTO;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.AuditoriaAdmin;
import com.localrepair.models.Usuario;
import com.localrepair.repository.AuditoriaAdminDAO;
import com.localrepair.repository.DashboardDAO;
import com.localrepair.repository.UsuarioDAO;
import com.localrepair.repository.jdbc.AuditoriaAdminDAOJdbc;
import com.localrepair.repository.jdbc.DashboardDAOJdbc;
import com.localrepair.repository.jdbc.UsuarioDAOJdbc;
import com.localrepair.security.Rbac;
import com.localrepair.security.SessionManager;
import com.localrepair.util.Validador;
import java.sql.Connection;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

// Administración de cuentas y cuadro de mando (RF-26, RF-28, CU-23, CU-25).
// Congelar, bloquear y reactivar profesionales lo hace PenalizacionService, no este servicio.
public class AdminService {
    private static final Logger LOG = LoggerConfig.getLogger(AdminService.class);

    private final UsuarioDAO usuarioDAO;
    private final DashboardDAO dashboardDAO;
    private final AuditoriaAdminDAO auditoriaAdminDAO;

    public AdminService() {
        this(new UsuarioDAOJdbc(), new DashboardDAOJdbc(), new AuditoriaAdminDAOJdbc());
    }

    public AdminService(UsuarioDAO usuarioDAO, DashboardDAO dashboardDAO, AuditoriaAdminDAO auditoriaAdminDAO) {
        this.usuarioDAO = usuarioDAO;
        this.dashboardDAO = dashboardDAO;
        this.auditoriaAdminDAO = auditoriaAdminDAO;
    }

    // rol null = todos los usuarios.
    public List<Usuario> listarUsuarios(RolUsuario rol) {
        Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        return rol == null ? usuarioDAO.listar() : usuarioDAO.listarPorRol(rol);
    }

    // Además de desactivar la cuenta en la BD, se marca en memoria para que Rbac corte una sesión abierta.
    public void suspenderUsuario(int idUsuario, String motivo) {
        Usuario admin = Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        Validador.exigirNoVacio("motivo", motivo);
        if (admin.getIdUsuario() == idUsuario) {
            throw new ValidationException("No puedes suspender tu propia cuenta.");
        }
        cambiarActivo(admin, idUsuario, false, motivo.trim(), "SUSPENDER_USUARIO");
        SessionManager.getInstance().marcarSuspendido(idUsuario);
    }

    public void activarUsuario(int idUsuario, String motivo) {
        Usuario admin = Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        String m = (motivo == null || motivo.isBlank()) ? null : motivo.trim();
        cambiarActivo(admin, idUsuario, true, m, "ACTIVAR_USUARIO");
        SessionManager.getInstance().quitarSuspendido(idUsuario);
    }

    public MetricasDashboardDTO obtenerMetricas() {
        Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        return dashboardDAO.obtenerMetricas();
    }

    public List<AuditoriaAdmin> listarAuditoriaAdmin(int limite) {
        Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        if (limite <= 0) {
            throw new ValidationException("El límite debe ser mayor que cero.");
        }
        return auditoriaAdminDAO.listar(limite);
    }

    // El cambio de estado y su registro de auditoría van juntos en una transacción.
    private void cambiarActivo(Usuario admin, int idUsuario, boolean activo, String motivo, String accion) {
        usuarioDAO.buscarPorId(idUsuario)
            .orElseThrow(() -> new EntityNotFoundException("El usuario ya no existe."));
        AuditoriaAdmin auditoria = new AuditoriaAdmin();
        auditoria.setIdAdmin(admin.getIdUsuario());
        auditoria.setIdUsuarioAfectado(idUsuario);
        auditoria.setAccion(accion);
        // auditoria_admin.motivo es NOT NULL y activarUsuario admite motivo vacío.
        auditoria.setMotivo(motivo == null ? "Sin motivo indicado" : motivo);

        Connection conn = TransaccionUtil.abrir();
        try {
            usuarioDAO.actualizarActivo(idUsuario, activo, conn);
            auditoriaAdminDAO.insertar(auditoria, conn);
            TransaccionUtil.commit(conn);
        } catch (LocalRepairException e) {
            TransaccionUtil.rollback(conn);
            throw e;
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(conn);
            LOG.log(Level.SEVERE, "Error en " + accion + ": " + e.getClass().getSimpleName());
            throw new LocalRepairException("No se pudo cambiar el estado de la cuenta.", e);
        } finally {
            TransaccionUtil.cerrar(conn);
        }
        LOG.info(accion + ": usuario id " + idUsuario + " por admin id " + admin.getIdUsuario());
    }
}
