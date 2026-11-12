package com.localrepair.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.models.Notificacion;
import com.localrepair.repository.NotificacionDAO;

public class NotificacionDAOJdbc implements NotificacionDAO {

    private static final Logger LOG = LoggerConfig.getLogger(NotificacionDAOJdbc.class);

    public NotificacionDAOJdbc() {
    }

    @Override
    public int insertar(Notificacion notificacion) {
        try (Connection conn = Database.getConnection()) {
            return insertar(notificacion, conn);
        } catch (SQLException e) {
            throw error("No se pudo guardar la notificación.", e);
        }
    }

    @Override
    public int insertar(Notificacion notificacion, Connection conn) {
        String sql = "INSERT INTO notificaciones (id_usuario, titulo, mensaje) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, notificacion.getIdUsuario());
            ps.setString(2, notificacion.getTitulo());
            ps.setString(3, notificacion.getMensaje());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                notificacion.setIdNotificacion(claves.getInt(1));
                return notificacion.getIdNotificacion();
            }
        } catch (SQLException e) {
            throw error("No se pudo guardar la notificación.", e);
        }
    }

    @Override
    public List<Notificacion> listarPorUsuario(int idUsuario) {
        String sql = "SELECT id_notificacion, id_usuario, titulo, mensaje, leida, fecha_creacion "
            + "FROM notificaciones WHERE id_usuario = ? ORDER BY fecha_creacion DESC, id_notificacion DESC";
        List<Notificacion> notificaciones = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    notificaciones.add(mapear(rs));
                }
            }
            return notificaciones;
        } catch (SQLException e) {
            throw error("No se pudo cargar las notificaciones.", e);
        }
    }

    @Override
    public int contarNoLeidas(int idUsuario) {
        String sql = "SELECT COUNT(*) FROM notificaciones WHERE id_usuario = ? AND leida = FALSE";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw error("No se pudo contar las notificaciones.", e);
        }
    }

    @Override
    public boolean marcarLeida(int idNotificacion) {
        String sql = "UPDATE notificaciones SET leida = TRUE WHERE id_notificacion = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idNotificacion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo marcar la notificación.", e);
        }
    }

    @Override
    public int marcarTodasLeidas(int idUsuario) {
        String sql = "UPDATE notificaciones SET leida = TRUE WHERE id_usuario = ? AND leida = FALSE";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw error("No se pudo marcar las notificaciones.", e);
        }
    }

    private Notificacion mapear(ResultSet rs) throws SQLException {
        Notificacion n = new Notificacion();
        n.setIdNotificacion(rs.getInt("id_notificacion"));
        n.setIdUsuario(rs.getInt("id_usuario"));
        n.setTitulo(rs.getString("titulo"));
        n.setMensaje(rs.getString("mensaje"));
        n.setLeida(rs.getBoolean("leida"));
        n.setFechaCreacion(rs.getObject("fecha_creacion", LocalDateTime.class));
        return n;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ya existe una notificación con esos datos.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
