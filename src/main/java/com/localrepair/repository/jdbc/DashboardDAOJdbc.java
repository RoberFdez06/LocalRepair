package com.localrepair.repository.jdbc;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.MetricasDashboardDTO;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.repository.DashboardDAO;

public class DashboardDAOJdbc implements DashboardDAO {

    private static final Logger LOG = LoggerConfig.getLogger(DashboardDAOJdbc.class);

    public DashboardDAOJdbc() {
    }

    @Override
    public Map<String, Integer> incidenciasPorZona() {
        String sql = "SELECT v.poblacion, COUNT(*) AS total FROM solicitudes_averia s "
            + "JOIN viviendas v ON v.id_vivienda = s.id_vivienda "
            + "GROUP BY v.poblacion ORDER BY total DESC, v.poblacion";
        Map<String, Integer> zonas = new LinkedHashMap<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                zonas.put(rs.getString("poblacion"), rs.getInt("total"));
            }
            return zonas;
        } catch (SQLException e) {
            throw error("No se pudo calcular las incidencias por zona.", e);
        }
    }

    @Override
    public BigDecimal facturacionTotal() {
        String sql = "SELECT COALESCE(SUM(p.importe_total), 0) FROM presupuestos p "
            + "JOIN pagos g ON g.id_presupuesto = p.id_presupuesto WHERE p.estado_presupuesto = 'ACEPTADO' AND g.estado_pago <> 'REEMBOLSADO'";
        return consultarImporte(sql, "No se pudo calcular la facturación.");
    }

    @Override
    public BigDecimal comisionesTotal() {
        String sql = "SELECT COALESCE(SUM(p.comision_plataforma), 0) FROM presupuestos p "
            + "JOIN pagos g ON g.id_presupuesto = p.id_presupuesto WHERE p.estado_presupuesto = 'ACEPTADO' AND g.estado_pago <> 'REEMBOLSADO'";
        return consultarImporte(sql, "No se pudo calcular las comisiones.");
    }

    @Override
    public double tiempoMedioResolucionHoras() {
        String sql = "SELECT COALESCE(AVG(TIMESTAMPDIFF(MINUTE, fecha_creacion, fecha_actualizacion)) / 60, 0) "
            + "FROM solicitudes_averia WHERE estado_solicitud IN ('PAGADO', 'FINALIZADO') "
            + "AND fecha_actualizacion IS NOT NULL";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getDouble(1);
        } catch (SQLException e) {
            throw error("No se pudo calcular el tiempo medio de resolución.", e);
        }
    }

    @Override
    public MetricasDashboardDTO obtenerMetricas() {
        return new MetricasDashboardDTO(incidenciasPorZona(), facturacionTotal(), comisionesTotal(),
            tiempoMedioResolucionHoras());
    }

    private BigDecimal consultarImporte(String sql, String mensajeError) {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getBigDecimal(1);
        } catch (SQLException e) {
            throw error(mensajeError, e);
        }
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        return new LocalRepairException(mensaje, e);
    }
}
