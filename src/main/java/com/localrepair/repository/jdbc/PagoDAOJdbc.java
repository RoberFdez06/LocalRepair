package com.localrepair.repository.jdbc;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.EstadoPago;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.models.Pago;
import com.localrepair.repository.PagoDAO;

public class PagoDAOJdbc implements PagoDAO {

    private static final Logger LOG = LoggerConfig.getLogger(PagoDAOJdbc.class);

    private static final String COLUMNAS =
        "id_pago, id_presupuesto, importe_bruto, comision_retenida, importe_neto_profesional, estado_pago, "
        + "importe_reembolsado, importe_adelanto, fecha_adelanto, fecha_pago";

    public PagoDAOJdbc() {
    }

    @Override
    public int insertar(Pago pago) {
        try (Connection conn = Database.getConnection()) {
            return insertar(pago, conn);
        } catch (SQLException e) {
            throw error("No se pudo guardar el pago.", e);
        }
    }

    @Override
    public int insertar(Pago pago, Connection conn) {
        String sql = "INSERT INTO pagos (id_presupuesto, importe_bruto, comision_retenida, "
            + "importe_neto_profesional, estado_pago) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, pago.getIdPresupuesto());
            ps.setBigDecimal(2, pago.getImporteBruto());
            ps.setBigDecimal(3, pago.getComisionRetenida());
            ps.setBigDecimal(4, pago.getImporteNetoProfesional());
            ps.setString(5, pago.getEstado().name());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                pago.setIdPago(claves.getInt(1));
                return pago.getIdPago();
            }
        } catch (SQLException e) {
            throw error("No se pudo guardar el pago.", e);
        }
    }

    @Override
    public boolean actualizarEstado(int idPago, EstadoPago estado) {
        try (Connection conn = Database.getConnection()) {
            return actualizarEstado(idPago, estado, conn);
        } catch (SQLException e) {
            throw error("No se pudo cambiar el estado del pago.", e);
        }
    }

    @Override
    public boolean actualizarEstado(int idPago, EstadoPago estado, Connection conn) {
        String sql = "UPDATE pagos SET estado_pago = ? WHERE id_pago = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, estado.name());
            ps.setInt(2, idPago);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo cambiar el estado del pago.", e);
        }
    }

    @Override
    public boolean reembolsar(int idPago, BigDecimal importeReembolsado, Connection conn) {
        String sql = "UPDATE pagos SET estado_pago = 'REEMBOLSADO', importe_reembolsado = ? WHERE id_pago = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, importeReembolsado);
            ps.setInt(2, idPago);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo registrar el reembolso del pago.", e);
        }
    }

    @Override
    public boolean registrarAdelanto(int idPago, BigDecimal importeAdelanto, Connection conn) {
        String sql = "UPDATE pagos SET importe_adelanto = ?, fecha_adelanto = CURRENT_TIMESTAMP "
            + "WHERE id_pago = ? AND fecha_adelanto IS NULL";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, importeAdelanto);
            ps.setInt(2, idPago);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo registrar el adelanto al técnico.", e);
        }
    }

    @Override
    public Optional<Pago> buscarPorPresupuesto(int idPresupuesto) {
        try (Connection conn = Database.getConnection()) {
            return buscarPorPresupuesto(idPresupuesto, conn);
        } catch (SQLException e) {
            throw error("No se pudo buscar el pago.", e);
        }
    }

    @Override
    public Optional<Pago> buscarPorPresupuesto(int idPresupuesto, Connection conn) {
        String sql = "SELECT " + COLUMNAS + " FROM pagos WHERE id_presupuesto = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPresupuesto);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo buscar el pago.", e);
        }
    }

    @Override
    public List<Pago> listarPorEstado(EstadoPago estado) {
        String sql = "SELECT " + COLUMNAS + " FROM pagos WHERE estado_pago = ? ORDER BY fecha_pago DESC";
        List<Pago> pagos = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, estado.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pagos.add(mapear(rs));
                }
            }
            return pagos;
        } catch (SQLException e) {
            throw error("No se pudo listar los pagos.", e);
        }
    }

    private Pago mapear(ResultSet rs) throws SQLException {
        Pago p = new Pago();
        p.setIdPago(rs.getInt("id_pago"));
        p.setIdPresupuesto(rs.getInt("id_presupuesto"));
        p.setImporteBruto(JdbcUtils.getBigDecimal(rs, "importe_bruto"));
        p.setComisionRetenida(JdbcUtils.getBigDecimal(rs, "comision_retenida"));
        p.setImporteNetoProfesional(JdbcUtils.getBigDecimal(rs, "importe_neto_profesional"));
        p.setEstado(EstadoPago.valueOf(rs.getString("estado_pago")));
        p.setImporteReembolsado(JdbcUtils.getBigDecimal(rs, "importe_reembolsado"));
        p.setImporteAdelanto(JdbcUtils.getBigDecimal(rs, "importe_adelanto"));
        p.setFechaAdelanto(JdbcUtils.getLocalDateTime(rs, "fecha_adelanto"));
        p.setFechaPago(JdbcUtils.getLocalDateTime(rs, "fecha_pago"));
        return p;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ese presupuesto ya tiene un pago registrado.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
