package com.localrepair.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.models.AuditoriaAdmin;
import com.localrepair.repository.AuditoriaAdminDAO;

public class AuditoriaAdminDAOJdbc implements AuditoriaAdminDAO {

    private static final Logger LOG = LoggerConfig.getLogger(AuditoriaAdminDAOJdbc.class);

    public AuditoriaAdminDAOJdbc() {
    }

    @Override
    public int insertar(AuditoriaAdmin auditoria) {
        try (Connection conn = Database.getConnection()) {
            return insertar(auditoria, conn);
        } catch (SQLException e) {
            throw error("No se pudo guardar el registro de auditoría.", e);
        }
    }

    @Override
    public int insertar(AuditoriaAdmin auditoria, Connection conn) {
        String sql = "INSERT INTO auditoria_admin (id_admin, id_usuario_afectado, accion, motivo) "
            + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (auditoria.getIdAdmin() == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, auditoria.getIdAdmin());
            }
            if (auditoria.getIdUsuarioAfectado() == null) {
                ps.setNull(2, Types.INTEGER);
            } else {
                ps.setInt(2, auditoria.getIdUsuarioAfectado());
            }
            ps.setString(3, auditoria.getAccion());
            ps.setString(4, auditoria.getMotivo());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                auditoria.setIdAuditoriaAdmin(claves.getInt(1));
                return auditoria.getIdAuditoriaAdmin();
            }
        } catch (SQLException e) {
            throw error("No se pudo guardar el registro de auditoría.", e);
        }
    }

    @Override
    public List<AuditoriaAdmin> listar(int limite) {
        String sql = "SELECT id_auditoria_admin, id_admin, id_usuario_afectado, accion, motivo, fecha_registro "
            + "FROM auditoria_admin ORDER BY fecha_registro DESC, id_auditoria_admin DESC LIMIT ?";
        List<AuditoriaAdmin> registros = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    registros.add(mapear(rs));
                }
            }
            return registros;
        } catch (SQLException e) {
            throw error("No se pudo cargar la auditoría.", e);
        }
    }

    @Override
    public Optional<LocalDateTime> ultimaFechaAccion(int idUsuarioAfectado, String accion) {
        String sql = "SELECT MAX(fecha_registro) AS ultima FROM auditoria_admin "
            + "WHERE id_usuario_afectado = ? AND accion = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuarioAfectado);
            ps.setString(2, accion);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.ofNullable(rs.getObject("ultima", LocalDateTime.class)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo consultar la auditoría.", e);
        }
    }

    private AuditoriaAdmin mapear(ResultSet rs) throws SQLException {
        AuditoriaAdmin a = new AuditoriaAdmin();
        a.setIdAuditoriaAdmin(rs.getInt("id_auditoria_admin"));
        a.setIdAdmin(rs.getObject("id_admin", Integer.class));
        a.setIdUsuarioAfectado(rs.getObject("id_usuario_afectado", Integer.class));
        a.setAccion(rs.getString("accion"));
        a.setMotivo(rs.getString("motivo"));
        a.setFechaRegistro(rs.getObject("fecha_registro", LocalDateTime.class));
        return a;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ya existe un registro de auditoría con esos datos.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
