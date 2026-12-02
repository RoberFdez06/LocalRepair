package com.localrepair.repository.jdbc;

import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.models.Reprogramacion;
import com.localrepair.repository.ReprogramacionDAO;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ReprogramacionDAOJdbc implements ReprogramacionDAO {

    private static final Logger LOG = LoggerConfig.getLogger(ReprogramacionDAOJdbc.class);

    private static final String COLUMNAS = "id_reprogramacion, id_cita, id_solicitud, id_usuario, rol_reprograma, "
        + "justificada, motivo, horas_antelacion, fecha_anterior, hora_inicio_anterior, fecha_reprogramacion";

    public ReprogramacionDAOJdbc() {
    }

    @Override
    public int insertar(Reprogramacion r, Connection conn) {
        String sql = "INSERT INTO reprogramaciones (id_cita, id_solicitud, id_usuario, rol_reprograma, justificada, "
            + "motivo, horas_antelacion, fecha_anterior, hora_inicio_anterior) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getIdCita());
            ps.setInt(2, r.getIdSolicitud());
            ps.setInt(3, r.getIdUsuario());
            ps.setString(4, r.getRolReprograma().name());
            ps.setBoolean(5, r.isJustificada());
            ps.setString(6, r.getMotivo());
            ps.setBigDecimal(7, r.getHorasAntelacion());
            ps.setDate(8, Date.valueOf(r.getFechaAnterior()));
            ps.setTime(9, Time.valueOf(r.getHoraInicioAnterior()));
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                r.setIdReprogramacion(claves.getInt(1));
                return r.getIdReprogramacion();
            }
        } catch (SQLException e) {
            throw error("No se pudo guardar el cambio de fecha.", e);
        }
    }

    @Override
    public int contarPorCita(int idCita, Connection conn) {
        String sql = "SELECT COUNT(*) FROM reprogramaciones WHERE id_cita = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCita);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw error("No se pudo contar los cambios de fecha.", e);
        }
    }

    @Override
    public List<Reprogramacion> listarJustificadasDeProfesional(int idProfesional, int limite) {
        String sql = "SELECT " + COLUMNAS + " FROM reprogramaciones WHERE id_usuario = ? "
            + "AND rol_reprograma = 'PROFESIONAL' AND justificada = TRUE ORDER BY fecha_reprogramacion DESC LIMIT ?";
        List<Reprogramacion> lista = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            ps.setInt(2, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
            return lista;
        } catch (SQLException e) {
            throw error("No se pudo listar los cambios de fecha del profesional.", e);
        }
    }

    private Reprogramacion mapear(ResultSet rs) throws SQLException {
        Reprogramacion r = new Reprogramacion();
        r.setIdReprogramacion(rs.getInt("id_reprogramacion"));
        r.setIdCita(rs.getInt("id_cita"));
        r.setIdSolicitud(rs.getInt("id_solicitud"));
        r.setIdUsuario(rs.getInt("id_usuario"));
        r.setRolReprograma(RolUsuario.valueOf(rs.getString("rol_reprograma")));
        r.setJustificada(rs.getBoolean("justificada"));
        r.setMotivo(rs.getString("motivo"));
        r.setHorasAntelacion(JdbcUtils.getBigDecimal(rs, "horas_antelacion"));
        r.setFechaAnterior(rs.getDate("fecha_anterior").toLocalDate());
        r.setHoraInicioAnterior(rs.getTime("hora_inicio_anterior").toLocalTime());
        r.setFechaReprogramacion(JdbcUtils.getLocalDateTime(rs, "fecha_reprogramacion"));
        return r;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        return new LocalRepairException(mensaje, e);
    }
}
