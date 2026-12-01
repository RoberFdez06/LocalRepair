package com.localrepair.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.models.Cita;
import com.localrepair.models.Pago;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.repository.HistoricoDemoDAO;

public class HistoricoDemoDAOJdbc implements HistoricoDemoDAO {

    private static final Logger LOG = LoggerConfig.getLogger(HistoricoDemoDAOJdbc.class);

    @Override
    public void insertarTrabajosTerminados(List<TrabajoTerminado> trabajos) {
        try (Connection conn = Database.getConnection()) {
            conn.setAutoCommit(false);
            try {
                for (TrabajoTerminado t : trabajos) {
                    insertarTrabajo(t, conn);
                }
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                // Si el rollback también falla, se guarda su error dentro del original para no perderlo.
                try {
                    conn.rollback();
                } catch (SQLException errorRollback) {
                    e.addSuppressed(errorRollback);
                }
                throw e;
            }
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "No se pudo guardar un trabajo de demostración. SQLState=" + e.getSQLState());
            throw new LocalRepairException("No se pudo guardar un trabajo de demostración.", e);
        }
    }

    private void insertarTrabajo(TrabajoTerminado t, Connection conn) throws SQLException {
        SolicitudAveria s = t.solicitud();
        Presupuesto p = t.presupuesto();
        Cita c = t.cita();
        Pago g = t.pago();
        s.setIdSolicitud(insertarSolicitud(s, conn));
        p.setIdSolicitud(s.getIdSolicitud());
        p.setIdPresupuesto(insertarPresupuesto(p, conn));
        c.setIdPresupuesto(p.getIdPresupuesto());
        c.setIdCita(insertarCita(c, conn));
        g.setIdPresupuesto(p.getIdPresupuesto());
        g.setIdPago(insertarPago(g, conn));
    }

    private int insertarSolicitud(SolicitudAveria s, Connection conn) throws SQLException {
        String sql = "INSERT INTO solicitudes_averia (id_cliente, id_vivienda, id_categoria, titulo, descripcion, "
            + "urgencia, estado_solicitud, fecha_creacion, fecha_actualizacion) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, s.getIdCliente());
            ps.setInt(2, s.getIdVivienda());
            ps.setInt(3, s.getIdCategoria());
            ps.setString(4, s.getTitulo());
            ps.setString(5, s.getDescripcion());
            ps.setString(6, s.getUrgencia().name());
            ps.setString(7, s.getEstado().name());
            ps.setTimestamp(8, Timestamp.valueOf(s.getFechaCreacion()));
            ps.setTimestamp(9, Timestamp.valueOf(s.getFechaActualizacion()));
            ps.executeUpdate();
            return claveGenerada(ps);
        }
    }

    private int insertarPresupuesto(Presupuesto p, Connection conn) throws SQLException {
        String sql = "INSERT INTO presupuestos (id_solicitud, id_profesional, horas_estimadas, tarifa_hora_aplicada, "
            + "coste_materiales, importe_total, comision_plataforma, descripcion, estado_presupuesto, fecha_emision, "
            + "fecha_caducidad) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, p.getIdSolicitud());
            ps.setInt(2, p.getIdProfesional());
            ps.setBigDecimal(3, p.getHorasEstimadas());
            ps.setBigDecimal(4, p.getTarifaHoraAplicada());
            ps.setBigDecimal(5, p.getCosteMateriales());
            ps.setBigDecimal(6, p.getImporteTotal());
            ps.setBigDecimal(7, p.getComisionPlataforma());
            ps.setString(8, p.getDescripcion());
            ps.setString(9, p.getEstado().name());
            ps.setTimestamp(10, Timestamp.valueOf(p.getFechaEmision()));
            ps.setTimestamp(11, Timestamp.valueOf(p.getFechaCaducidad()));
            ps.executeUpdate();
            return claveGenerada(ps);
        }
    }

    private int insertarCita(Cita c, Connection conn) throws SQLException {
        String sql = "INSERT INTO citas (id_presupuesto, id_profesional, id_cliente, fecha_intervencion, hora_inicio, "
            + "hora_fin, estado_cita) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, c.getIdPresupuesto());
            ps.setInt(2, c.getIdProfesional());
            ps.setInt(3, c.getIdCliente());
            ps.setDate(4, java.sql.Date.valueOf(c.getFechaIntervencion()));
            ps.setTime(5, Time.valueOf(c.getHoraInicio()));
            ps.setTime(6, Time.valueOf(c.getHoraFin()));
            ps.setString(7, c.getEstado().name());
            ps.executeUpdate();
            return claveGenerada(ps);
        }
    }

    private int insertarPago(Pago g, Connection conn) throws SQLException {
        String sql = "INSERT INTO pagos (id_presupuesto, importe_bruto, comision_retenida, importe_neto_profesional, "
            + "estado_pago, importe_reembolsado, importe_adelanto, fecha_adelanto, fecha_pago) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, g.getIdPresupuesto());
            ps.setBigDecimal(2, g.getImporteBruto());
            ps.setBigDecimal(3, g.getComisionRetenida());
            ps.setBigDecimal(4, g.getImporteNetoProfesional());
            ps.setString(5, g.getEstado().name());
            ps.setBigDecimal(6, g.getImporteReembolsado());
            ps.setBigDecimal(7, g.getImporteAdelanto());
            ps.setTimestamp(8, g.getFechaAdelanto() == null ? null : Timestamp.valueOf(g.getFechaAdelanto()));
            ps.setTimestamp(9, Timestamp.valueOf(g.getFechaPago()));
            ps.executeUpdate();
            return claveGenerada(ps);
        }
    }

    private static int claveGenerada(PreparedStatement ps) throws SQLException {
        try (ResultSet claves = ps.getGeneratedKeys()) {
            claves.next();
            return claves.getInt(1);
        }
    }
}
