package com.localrepair.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.models.Cancelacion;
import com.localrepair.repository.CancelacionDAO;

public class CancelacionDAOJdbc implements CancelacionDAO {

    private static final Logger LOG = LoggerConfig.getLogger(CancelacionDAOJdbc.class);

    private static final String COLUMNAS = "id_cancelacion, id_solicitud, id_usuario, rol_cancela, justificada, "
        + "motivo, horas_antelacion, porcentaje_retencion, importe_retenido, fecha_cancelacion";

    public CancelacionDAOJdbc() {
    }

    @Override
    public int insertar(Cancelacion cancelacion, Connection conn) {
        String sql = "INSERT INTO cancelaciones (id_solicitud, id_usuario, rol_cancela, justificada, motivo, "
            + "horas_antelacion, porcentaje_retencion, importe_retenido) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, cancelacion.getIdSolicitud());
            ps.setInt(2, cancelacion.getIdUsuario());
            ps.setString(3, cancelacion.getRolCancela().name());
            ps.setBoolean(4, cancelacion.isJustificada());
            ps.setString(5, cancelacion.getMotivo());
            ps.setBigDecimal(6, cancelacion.getHorasAntelacion());
            ps.setBigDecimal(7, cancelacion.getPorcentajeRetencion());
            ps.setBigDecimal(8, cancelacion.getImporteRetenido());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                cancelacion.setIdCancelacion(claves.getInt(1));
                return cancelacion.getIdCancelacion();
            }
        } catch (SQLException e) {
            throw error("No se pudo guardar la cancelación.", e);
        }
    }

    @Override
    public int contarInjustificadasProfesionalDesde(int idProfesional, LocalDateTime desde) {
        try (Connection conn = Database.getConnection()) {
            return contarInjustificadasProfesionalDesde(idProfesional, desde, conn);
        } catch (SQLException e) {
            throw error("No se pudo contar las cancelaciones.", e);
        }
    }

    @Override
    public int contarInjustificadasProfesionalDesde(int idProfesional, LocalDateTime desde, Connection conn) {
        String sql = "SELECT COUNT(*) FROM cancelaciones WHERE id_usuario = ? AND rol_cancela = 'PROFESIONAL' "
            + "AND justificada = FALSE AND fecha_cancelacion >= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            JdbcUtils.setNullableTimestamp(ps, 2, desde);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw error("No se pudo contar las cancelaciones.", e);
        }
    }

    @Override
    public Optional<Cancelacion> buscarPorId(int idCancelacion) {
        String sql = "SELECT " + COLUMNAS + " FROM cancelaciones WHERE id_cancelacion = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCancelacion);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo buscar la cancelación.", e);
        }
    }

    @Override
    public List<Cancelacion> listarPorProfesional(int idProfesional, int limite) {
        String sql = "SELECT " + COLUMNAS + " FROM cancelaciones WHERE id_usuario = ? "
            + "AND rol_cancela = 'PROFESIONAL' ORDER BY fecha_cancelacion DESC LIMIT ?";
        List<Cancelacion> cancelaciones = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            ps.setInt(2, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    cancelaciones.add(mapear(rs));
                }
            }
            return cancelaciones;
        } catch (SQLException e) {
            throw error("No se pudo listar las cancelaciones del profesional.", e);
        }
    }

    @Override
    public boolean actualizarJustificada(int idCancelacion, boolean justificada, Connection conn) {
        String sql = "UPDATE cancelaciones SET justificada = ? WHERE id_cancelacion = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, justificada);
            ps.setInt(2, idCancelacion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo actualizar la cancelación.", e);
        }
    }

    @Override
    public List<Cancelacion> listarPorSolicitud(int idSolicitud) {
        String sql = "SELECT " + COLUMNAS + " FROM cancelaciones WHERE id_solicitud = ? ORDER BY fecha_cancelacion";
        List<Cancelacion> cancelaciones = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSolicitud);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    cancelaciones.add(mapear(rs));
                }
            }
            return cancelaciones;
        } catch (SQLException e) {
            throw error("No se pudo listar las cancelaciones.", e);
        }
    }

    private Cancelacion mapear(ResultSet rs) throws SQLException {
        Cancelacion c = new Cancelacion();
        c.setIdCancelacion(rs.getInt("id_cancelacion"));
        c.setIdSolicitud(rs.getInt("id_solicitud"));
        c.setIdUsuario(rs.getInt("id_usuario"));
        c.setRolCancela(RolUsuario.valueOf(rs.getString("rol_cancela")));
        c.setJustificada(rs.getBoolean("justificada"));
        c.setMotivo(rs.getString("motivo"));
        c.setHorasAntelacion(JdbcUtils.getBigDecimal(rs, "horas_antelacion"));
        c.setPorcentajeRetencion(JdbcUtils.getBigDecimal(rs, "porcentaje_retencion"));
        c.setImporteRetenido(JdbcUtils.getBigDecimal(rs, "importe_retenido"));
        c.setFechaCancelacion(JdbcUtils.getLocalDateTime(rs, "fecha_cancelacion"));
        return c;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ya existe una cancelación con esos datos.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
