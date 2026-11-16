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
import com.localrepair.dto.PresupuestoConProfesionalDTO;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.models.Presupuesto;
import com.localrepair.repository.PresupuestoDAO;

public class PresupuestoDAOJdbc implements PresupuestoDAO {

    private static final Logger LOG = LoggerConfig.getLogger(PresupuestoDAOJdbc.class);

    private static final String COLUMNAS =
        "p.id_presupuesto, p.id_solicitud, p.id_profesional, p.horas_estimadas, p.tarifa_hora_aplicada, "
        + "p.coste_materiales, p.importe_total, p.comision_plataforma, p.descripcion, p.estado_presupuesto, "
        + "p.fecha_emision, p.fecha_caducidad";

    public PresupuestoDAOJdbc() {
    }

    @Override
    public int insertar(Presupuesto presupuesto) {
        try (Connection conn = Database.getConnection()) {
            return insertar(presupuesto, conn);
        } catch (SQLException e) {
            throw error("No se pudo guardar el presupuesto.", e);
        }
    }

    @Override
    public int insertar(Presupuesto presupuesto, Connection conn) {
        String sql = "INSERT INTO presupuestos (id_solicitud, id_profesional, horas_estimadas, "
            + "tarifa_hora_aplicada, coste_materiales, importe_total, comision_plataforma, descripcion, "
            + "estado_presupuesto, fecha_caducidad) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, presupuesto.getIdSolicitud());
            ps.setInt(2, presupuesto.getIdProfesional());
            ps.setBigDecimal(3, presupuesto.getHorasEstimadas());
            ps.setBigDecimal(4, presupuesto.getTarifaHoraAplicada());
            ps.setBigDecimal(5, presupuesto.getCosteMateriales());
            ps.setBigDecimal(6, presupuesto.getImporteTotal());
            ps.setBigDecimal(7, presupuesto.getComisionPlataforma());
            ps.setString(8, presupuesto.getDescripcion());
            ps.setString(9, presupuesto.getEstado().name());
            JdbcUtils.setNullableTimestamp(ps, 10, presupuesto.getFechaCaducidad());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                presupuesto.setIdPresupuesto(claves.getInt(1));
                return presupuesto.getIdPresupuesto();
            }
        } catch (SQLException e) {
            throw error("No se pudo guardar el presupuesto.", e);
        }
    }

    @Override
    public Optional<Presupuesto> buscarPorId(int idPresupuesto) {
        String sql = "SELECT " + COLUMNAS + " FROM presupuestos p WHERE p.id_presupuesto = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPresupuesto);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo buscar el presupuesto.", e);
        }
    }

    @Override
    public Optional<Presupuesto> buscarPorIdParaActualizar(int idPresupuesto, Connection conn) {
        String sql = "SELECT " + COLUMNAS + " FROM presupuestos p WHERE p.id_presupuesto = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPresupuesto);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo bloquear el presupuesto.", e);
        }
    }

    @Override
    public List<Presupuesto> listarPorSolicitud(int idSolicitud) {
        String sql = "SELECT " + COLUMNAS + " FROM presupuestos p WHERE p.id_solicitud = ? "
            + "ORDER BY p.fecha_emision";
        List<Presupuesto> presupuestos = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSolicitud);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    presupuestos.add(mapear(rs));
                }
            }
            return presupuestos;
        } catch (SQLException e) {
            throw error("No se pudo listar los presupuestos.", e);
        }
    }

    @Override
    public List<PresupuestoConProfesionalDTO> listarPorSolicitudConProfesional(int idSolicitud) {
        String sql = "SELECT " + COLUMNAS + ", CONCAT(u.nombre, ' ', u.apellidos) AS nombre_profesional, "
            + "pr.puntuacion_media "
            + "FROM presupuestos p "
            + "JOIN profesionales pr ON pr.id_profesional = p.id_profesional "
            + "JOIN usuarios u ON u.id_usuario = pr.id_profesional "
            + "WHERE p.id_solicitud = ? ORDER BY p.importe_total";
        List<PresupuestoConProfesionalDTO> resultado = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSolicitud);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultado.add(new PresupuestoConProfesionalDTO(mapear(rs), rs.getString("nombre_profesional"),
                        rs.getBigDecimal("puntuacion_media")));
                }
            }
            return resultado;
        } catch (SQLException e) {
            throw error("No se pudo cargar el comparador de presupuestos.", e);
        }
    }

    @Override
    public boolean existeActivoDeProfesional(int idSolicitud, int idProfesional) {
        try (Connection conn = Database.getConnection()) {
            return existeActivoDeProfesional(idSolicitud, idProfesional, conn);
        } catch (SQLException e) {
            throw error("No se pudo comprobar el presupuesto.", e);
        }
    }

    @Override
    public boolean existeActivoDeProfesional(int idSolicitud, int idProfesional, Connection conn) {
        String sql = "SELECT 1 FROM presupuestos WHERE id_solicitud = ? AND id_profesional = ? "
            + "AND estado_presupuesto = 'EMITIDO'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSolicitud);
            ps.setInt(2, idProfesional);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw error("No se pudo comprobar el presupuesto.", e);
        }
    }

    @Override
    public int contarVigentesPorSolicitud(int idSolicitud, Connection conn) {
        String sql = "SELECT COUNT(*) FROM presupuestos WHERE id_solicitud = ? "
            + "AND estado_presupuesto IN ('EMITIDO', 'ACEPTADO')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSolicitud);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw error("No se pudo contar los presupuestos de la solicitud.", e);
        }
    }

    @Override
    public List<Presupuesto> listarPorProfesional(int idProfesional) {
        String sql = "SELECT " + COLUMNAS + " FROM presupuestos p WHERE p.id_profesional = ? "
            + "ORDER BY p.fecha_emision DESC";
        List<Presupuesto> presupuestos = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    presupuestos.add(mapear(rs));
                }
            }
            return presupuestos;
        } catch (SQLException e) {
            throw error("No se pudo listar los presupuestos.", e);
        }
    }

    @Override
    public Optional<Presupuesto> buscarAceptadoPorSolicitud(int idSolicitud) {
        try (Connection conn = Database.getConnection()) {
            return buscarAceptadoPorSolicitud(idSolicitud, conn);
        } catch (SQLException e) {
            throw error("No se pudo buscar el presupuesto aceptado.", e);
        }
    }

    @Override
    public Optional<Presupuesto> buscarAceptadoPorSolicitud(int idSolicitud, Connection conn) {
        String sql = "SELECT " + COLUMNAS + " FROM presupuestos p "
            + "WHERE p.id_solicitud = ? AND p.estado_presupuesto = 'ACEPTADO'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSolicitud);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo buscar el presupuesto aceptado.", e);
        }
    }

    @Override
    public boolean actualizarEstado(int idPresupuesto, EstadoPresupuesto estado) {
        try (Connection conn = Database.getConnection()) {
            return actualizarEstado(idPresupuesto, estado, conn);
        } catch (SQLException e) {
            throw error("No se pudo cambiar el estado del presupuesto.", e);
        }
    }

    @Override
    public boolean actualizarEstado(int idPresupuesto, EstadoPresupuesto estado, Connection conn) {
        String sql = "UPDATE presupuestos SET estado_presupuesto = ? WHERE id_presupuesto = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, estado.name());
            ps.setInt(2, idPresupuesto);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo cambiar el estado del presupuesto.", e);
        }
    }

    @Override
    public int rechazarOtros(int idSolicitud, int idAceptado, Connection conn) {
        String sql = "UPDATE presupuestos SET estado_presupuesto = 'RECHAZADO' "
            + "WHERE id_solicitud = ? AND id_presupuesto <> ? AND estado_presupuesto = 'EMITIDO'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSolicitud);
            ps.setInt(2, idAceptado);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw error("No se pudo rechazar los otros presupuestos.", e);
        }
    }

    @Override
    public int marcarCaducados() {
        String sql = "UPDATE presupuestos SET estado_presupuesto = 'CADUCADO' "
            + "WHERE estado_presupuesto = 'EMITIDO' AND fecha_caducidad < NOW()";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw error("No se pudo marcar los presupuestos caducados.", e);
        }
    }

    private Presupuesto mapear(ResultSet rs) throws SQLException {
        Presupuesto p = new Presupuesto();
        p.setIdPresupuesto(rs.getInt("id_presupuesto"));
        p.setIdSolicitud(rs.getInt("id_solicitud"));
        p.setIdProfesional(rs.getInt("id_profesional"));
        p.setHorasEstimadas(JdbcUtils.getBigDecimal(rs, "horas_estimadas"));
        p.setTarifaHoraAplicada(JdbcUtils.getBigDecimal(rs, "tarifa_hora_aplicada"));
        p.setCosteMateriales(JdbcUtils.getBigDecimal(rs, "coste_materiales"));
        p.setImporteTotal(JdbcUtils.getBigDecimal(rs, "importe_total"));
        p.setComisionPlataforma(JdbcUtils.getBigDecimal(rs, "comision_plataforma"));
        p.setDescripcion(rs.getString("descripcion"));
        p.setEstado(EstadoPresupuesto.valueOf(rs.getString("estado_presupuesto")));
        p.setFechaEmision(JdbcUtils.getLocalDateTime(rs, "fecha_emision"));
        p.setFechaCaducidad(JdbcUtils.getLocalDateTime(rs, "fecha_caducidad"));
        return p;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ya existe un presupuesto con esos datos.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
