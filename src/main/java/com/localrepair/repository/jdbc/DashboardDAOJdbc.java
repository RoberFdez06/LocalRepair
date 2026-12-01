package com.localrepair.repository.jdbc;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.repository.DashboardDAO;

public class DashboardDAOJdbc implements DashboardDAO {

    private static final Logger LOG = LoggerConfig.getLogger(DashboardDAOJdbc.class);

    // Pagos que cuentan como facturación: presupuesto aceptado y pago no reembolsado.
    private static final String PAGOS_VALIDOS = "FROM presupuestos p "
        + "JOIN pagos g ON g.id_presupuesto = p.id_presupuesto "
        + "WHERE p.estado_presupuesto = 'ACEPTADO' AND g.estado_pago <> 'REEMBOLSADO' "
        + "AND g.fecha_pago >= ? AND g.fecha_pago < ?";

    public DashboardDAOJdbc() {
    }

    @Override
    public Map<String, Integer> incidenciasPorZona(LocalDateTime desde, LocalDateTime hasta) {
        String sql = "SELECT v.poblacion, COUNT(*) AS total FROM solicitudes_averia s "
            + "JOIN viviendas v ON v.id_vivienda = s.id_vivienda "
            + "WHERE s.fecha_creacion >= ? AND s.fecha_creacion < ? "
            + "GROUP BY v.poblacion ORDER BY total DESC, v.poblacion";
        Map<String, Integer> zonas = new LinkedHashMap<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ponerTramo(ps, desde, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    zonas.put(rs.getString("poblacion"), rs.getInt("total"));
                }
            }
            return zonas;
        } catch (SQLException e) {
            throw error("No se pudo calcular las incidencias por zona.", e);
        }
    }

    @Override
    public int contarAverias(LocalDateTime desde, LocalDateTime hasta) {
        String sql = "SELECT COUNT(*) FROM solicitudes_averia WHERE fecha_creacion >= ? AND fecha_creacion < ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ponerTramo(ps, desde, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw error("No se pudo contar las averías.", e);
        }
    }

    @Override
    public BigDecimal facturacion(LocalDateTime desde, LocalDateTime hasta) {
        String sql = "SELECT COALESCE(SUM(p.importe_total), 0) " + PAGOS_VALIDOS;
        return consultarImporte(sql, desde, hasta, "No se pudo calcular la facturación.");
    }

    @Override
    public BigDecimal comisiones(LocalDateTime desde, LocalDateTime hasta) {
        String sql = "SELECT COALESCE(SUM(p.comision_plataforma), 0) " + PAGOS_VALIDOS;
        return consultarImporte(sql, desde, hasta, "No se pudo calcular las comisiones.");
    }

    @Override
    public double tiempoMedioResolucionHoras(LocalDateTime desde, LocalDateTime hasta) {
        String sql = "SELECT COALESCE(AVG(TIMESTAMPDIFF(MINUTE, fecha_creacion, fecha_actualizacion)) / 60, 0) "
            + "FROM solicitudes_averia WHERE estado_solicitud IN ('PAGADO', 'FINALIZADO') "
            + "AND fecha_actualizacion >= ? AND fecha_actualizacion < ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ponerTramo(ps, desde, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getDouble(1);
            }
        } catch (SQLException e) {
            throw error("No se pudo calcular el tiempo medio de resolución.", e);
        }
    }

    @Override
    public Map<YearMonth, BigDecimal> facturacionPorMes(LocalDateTime desde, LocalDateTime hasta) {
        String sql = "SELECT YEAR(g.fecha_pago) AS anio, MONTH(g.fecha_pago) AS mes, SUM(p.importe_total) AS total "
            + PAGOS_VALIDOS + " GROUP BY YEAR(g.fecha_pago), MONTH(g.fecha_pago)";
        Map<YearMonth, BigDecimal> meses = new LinkedHashMap<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ponerTramo(ps, desde, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    meses.put(YearMonth.of(rs.getInt("anio"), rs.getInt("mes")), rs.getBigDecimal("total"));
                }
            }
            return meses;
        } catch (SQLException e) {
            throw error("No se pudo calcular la facturación por meses.", e);
        }
    }

    private BigDecimal consultarImporte(String sql, LocalDateTime desde, LocalDateTime hasta, String mensajeError) {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ponerTramo(ps, desde, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        } catch (SQLException e) {
            throw error(mensajeError, e);
        }
    }

    private static void ponerTramo(PreparedStatement ps, LocalDateTime desde, LocalDateTime hasta)
            throws SQLException {
        ps.setTimestamp(1, Timestamp.valueOf(desde));
        ps.setTimestamp(2, Timestamp.valueOf(hasta));
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        return new LocalRepairException(mensaje, e);
    }
}
