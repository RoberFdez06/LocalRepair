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
import com.localrepair.dto.AcreditacionPendienteDTO;
import com.localrepair.enums.EstadoValidacion;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.models.AcreditacionProfesional;
import com.localrepair.repository.AcreditacionDAO;

public class AcreditacionDAOJdbc implements AcreditacionDAO {

    private static final Logger LOG = LoggerConfig.getLogger(AcreditacionDAOJdbc.class);

    private static final String COLUMNAS =
        "a.id_acreditacion, a.id_profesional, a.id_categoria, a.numero_licencia, a.documento_url, "
        + "a.estado_validacion, a.fecha_solicitud, a.motivo_revision, a.id_admin_revisor, a.fecha_revision";

    public AcreditacionDAOJdbc() {
    }

    @Override
    public int insertar(AcreditacionProfesional acreditacion) {
        String sql = "INSERT INTO acreditaciones_profesional (id_profesional, id_categoria, numero_licencia, "
            + "documento_url) VALUES (?, ?, ?, ?)";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, acreditacion.getIdProfesional());
            ps.setInt(2, acreditacion.getIdCategoria());
            ps.setString(3, acreditacion.getNumeroLicencia());
            ps.setString(4, acreditacion.getDocumentoUrl());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                acreditacion.setIdAcreditacion(claves.getInt(1));
                return acreditacion.getIdAcreditacion();
            }
        } catch (SQLException e) {
            throw error("No se pudo guardar la acreditación.", e);
        }
    }

    @Override
    public Optional<AcreditacionProfesional> buscarPorId(int idAcreditacion) {
        String sql = "SELECT " + COLUMNAS + " FROM acreditaciones_profesional a WHERE a.id_acreditacion = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idAcreditacion);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo buscar la acreditación.", e);
        }
    }

    @Override
    public List<AcreditacionPendienteDTO> listarPendientes() {
        String sql = "SELECT " + COLUMNAS + ", CONCAT(u.nombre, ' ', u.apellidos) AS nombre_profesional, "
            + "c.nombre_categoria "
            + "FROM acreditaciones_profesional a "
            + "JOIN usuarios u ON u.id_usuario = a.id_profesional "
            + "JOIN categorias_servicio c ON c.id_categoria = a.id_categoria "
            + "WHERE a.estado_validacion = 'PENDIENTE' ORDER BY a.fecha_solicitud";
        List<AcreditacionPendienteDTO> pendientes = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                pendientes.add(new AcreditacionPendienteDTO(mapear(rs), rs.getString("nombre_profesional"),
                    rs.getString("nombre_categoria")));
            }
            return pendientes;
        } catch (SQLException e) {
            throw error("No se pudo listar las acreditaciones pendientes.", e);
        }
    }

    @Override
    public List<AcreditacionProfesional> listarPorProfesional(int idProfesional) {
        String sql = "SELECT " + COLUMNAS + " FROM acreditaciones_profesional a "
            + "WHERE a.id_profesional = ? ORDER BY a.fecha_solicitud DESC";
        List<AcreditacionProfesional> acreditaciones = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    acreditaciones.add(mapear(rs));
                }
            }
            return acreditaciones;
        } catch (SQLException e) {
            throw error("No se pudo listar las acreditaciones.", e);
        }
    }

    @Override
    public Optional<AcreditacionProfesional> buscarPorProfesionalYCategoria(int idProfesional, int idCategoria) {
        String sql = "SELECT " + COLUMNAS + " FROM acreditaciones_profesional a "
            + "WHERE a.id_profesional = ? AND a.id_categoria = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            ps.setInt(2, idCategoria);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo buscar la acreditación.", e);
        }
    }

    @Override
    public boolean actualizarEstado(int idAcreditacion, EstadoValidacion estado, String motivo, int idAdmin) {
        try (Connection conn = Database.getConnection()) {
            return actualizarEstado(idAcreditacion, estado, motivo, idAdmin, conn);
        } catch (SQLException e) {
            throw error("No se pudo actualizar la acreditación.", e);
        }
    }

    @Override
    public boolean actualizarEstado(int idAcreditacion, EstadoValidacion estado, String motivo, int idAdmin,
                                    Connection conn) {
        String sql = "UPDATE acreditaciones_profesional SET estado_validacion = ?, motivo_revision = ?, "
            + "id_admin_revisor = ?, fecha_revision = NOW() "
            + "WHERE id_acreditacion = ? AND estado_validacion = 'PENDIENTE'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, estado.name());
            ps.setString(2, motivo);
            ps.setInt(3, idAdmin);
            ps.setInt(4, idAcreditacion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo actualizar la acreditación.", e);
        }
    }

    @Override
    public boolean actualizarDocumento(int idAcreditacion, String numeroLicencia, String documentoUrl) {
        String sql = "UPDATE acreditaciones_profesional SET numero_licencia = ?, documento_url = ?, "
            + "estado_validacion = 'PENDIENTE', motivo_revision = NULL, id_admin_revisor = NULL, "
            + "fecha_revision = NULL, fecha_solicitud = NOW() WHERE id_acreditacion = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, numeroLicencia);
            ps.setString(2, documentoUrl);
            ps.setInt(3, idAcreditacion);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo reenviar la acreditación.", e);
        }
    }

    private AcreditacionProfesional mapear(ResultSet rs) throws SQLException {
        AcreditacionProfesional a = new AcreditacionProfesional();
        a.setIdAcreditacion(rs.getInt("id_acreditacion"));
        a.setIdProfesional(rs.getInt("id_profesional"));
        a.setIdCategoria(rs.getInt("id_categoria"));
        a.setNumeroLicencia(rs.getString("numero_licencia"));
        a.setDocumentoUrl(rs.getString("documento_url"));
        a.setEstadoValidacion(EstadoValidacion.valueOf(rs.getString("estado_validacion")));
        a.setFechaSolicitud(rs.getObject("fecha_solicitud", LocalDateTime.class));
        a.setMotivoRevision(rs.getString("motivo_revision"));
        a.setIdAdminRevisor(rs.getObject("id_admin_revisor", Integer.class));
        a.setFechaRevision(rs.getObject("fecha_revision", LocalDateTime.class));
        return a;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ya existe una acreditación de ese profesional para esa categoría.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
