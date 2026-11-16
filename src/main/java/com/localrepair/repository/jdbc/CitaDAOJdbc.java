package com.localrepair.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.EstadoCita;
import com.localrepair.exceptions.AgendaConflictException;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.models.Cita;
import com.localrepair.repository.CitaDAO;

public class CitaDAOJdbc implements CitaDAO {

    private static final Logger LOG = LoggerConfig.getLogger(CitaDAOJdbc.class);

    private static final String COLUMNAS =
        "id_cita, id_presupuesto, id_profesional, id_cliente, fecha_intervencion, hora_inicio, hora_fin, estado_cita";

    public CitaDAOJdbc() {
    }

    // RN-02. El FOR UPDATE bloquea las citas del profesional ese día hasta el commit o rollback del servicio.
    @Override
    public boolean existeSolapamiento(int idProfesional, LocalDate fecha, LocalTime inicio, LocalTime fin,
                                      Connection conn) {
        String sql = "SELECT id_cita FROM citas WHERE id_profesional = ? AND fecha_intervencion = ? "
            + "AND estado_cita <> 'CANCELADA' AND hora_inicio < ? AND hora_fin > ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            JdbcUtils.setNullableDate(ps, 2, fecha);
            JdbcUtils.setNullableTime(ps, 3, fin);
            JdbcUtils.setNullableTime(ps, 4, inicio);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw error("No se pudo comprobar la agenda.", e);
        }
    }

    @Override
    public boolean existeSolapamientoExcluyendo(int idProfesional, LocalDate fecha, LocalTime inicio,
                                                LocalTime fin, int idCitaExcluida, Connection conn) {
        String sql = "SELECT id_cita FROM citas WHERE id_profesional = ? AND fecha_intervencion = ? "
            + "AND estado_cita <> 'CANCELADA' AND id_cita <> ? AND hora_inicio < ? AND hora_fin > ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            JdbcUtils.setNullableDate(ps, 2, fecha);
            ps.setInt(3, idCitaExcluida);
            JdbcUtils.setNullableTime(ps, 4, fin);
            JdbcUtils.setNullableTime(ps, 5, inicio);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw error("No se pudo comprobar la agenda.", e);
        }
    }

    @Override
    public int guardarConTransaccion(Cita cita, Connection conn) {
        String sql = "INSERT INTO citas (id_presupuesto, id_profesional, id_cliente, fecha_intervencion, "
            + "hora_inicio, hora_fin, estado_cita) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, cita.getIdPresupuesto());
            ps.setInt(2, cita.getIdProfesional());
            ps.setInt(3, cita.getIdCliente());
            JdbcUtils.setNullableDate(ps, 4, cita.getFechaIntervencion());
            JdbcUtils.setNullableTime(ps, 5, cita.getHoraInicio());
            JdbcUtils.setNullableTime(ps, 6, cita.getHoraFin());
            ps.setString(7, cita.getEstado().name());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                cita.setIdCita(claves.getInt(1));
                return cita.getIdCita();
            }
        } catch (SQLException e) {
            throw error("No se pudo guardar la cita.", e);
        }
    }

    @Override
    public Optional<Cita> buscarPorId(int idCita) {
        String sql = "SELECT " + COLUMNAS + " FROM citas WHERE id_cita = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCita);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo buscar la cita.", e);
        }
    }

    @Override
    public Optional<Cita> buscarPorPresupuesto(int idPresupuesto) {
        try (Connection conn = Database.getConnection()) {
            return buscarPorPresupuesto(idPresupuesto, conn);
        } catch (SQLException e) {
            throw error("No se pudo buscar la cita.", e);
        }
    }

    @Override
    public Optional<Cita> buscarPorPresupuesto(int idPresupuesto, Connection conn) {
        String sql = "SELECT " + COLUMNAS + " FROM citas WHERE id_presupuesto = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPresupuesto);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo buscar la cita.", e);
        }
    }

    @Override
    public List<Cita> listarPorProfesional(int idProfesional, LocalDate fecha) {
        return listarPorProfesionalEntre(idProfesional, fecha, fecha);
    }

    @Override
    public List<Cita> listarPorProfesionalEntre(int idProfesional, LocalDate desde, LocalDate hasta) {
        String sql = "SELECT " + COLUMNAS + " FROM citas WHERE id_profesional = ? "
            + "AND fecha_intervencion BETWEEN ? AND ? AND estado_cita <> 'CANCELADA' "
            + "ORDER BY fecha_intervencion, hora_inicio";
        List<Cita> citas = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            JdbcUtils.setNullableDate(ps, 2, desde);
            JdbcUtils.setNullableDate(ps, 3, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    citas.add(mapear(rs));
                }
            }
            return citas;
        } catch (SQLException e) {
            throw error("No se pudo cargar la agenda.", e);
        }
    }

    @Override
    public Map<Integer, Integer> contarCitasPorProfesionalEntre(List<Integer> idsProfesional, LocalDate desde,
                                                               LocalDate hasta) {
        Map<Integer, Integer> conteo = new HashMap<>();
        if (idsProfesional == null || idsProfesional.isEmpty()) {
            return conteo;
        }
        // Un "?" por cada profesional; los valores van siempre como parámetros.
        StringBuilder marcas = new StringBuilder();
        for (int i = 0; i < idsProfesional.size(); i++) {
            marcas.append(i == 0 ? "?" : ", ?");
        }
        String sql = "SELECT id_profesional, COUNT(*) AS total FROM citas WHERE id_profesional IN (" + marcas + ") "
            + "AND fecha_intervencion BETWEEN ? AND ? AND estado_cita <> 'CANCELADA' GROUP BY id_profesional";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            int indice = 1;
            for (Integer id : idsProfesional) {
                ps.setInt(indice++, id);
            }
            JdbcUtils.setNullableDate(ps, indice++, desde);
            JdbcUtils.setNullableDate(ps, indice, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    conteo.put(rs.getInt("id_profesional"), rs.getInt("total"));
                }
            }
            return conteo;
        } catch (SQLException e) {
            throw error("No se pudo cargar la agenda de los profesionales.", e);
        }
    }

    @Override
    public List<Cita> listarPorCliente(int idCliente) {
        String sql = "SELECT " + COLUMNAS + " FROM citas WHERE id_cliente = ? "
            + "ORDER BY fecha_intervencion DESC, hora_inicio";
        List<Cita> citas = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCliente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    citas.add(mapear(rs));
                }
            }
            return citas;
        } catch (SQLException e) {
            throw error("No se pudo listar las citas.", e);
        }
    }

    @Override
    public boolean actualizarEstado(int idCita, EstadoCita estado) {
        try (Connection conn = Database.getConnection()) {
            return actualizarEstado(idCita, estado, conn);
        } catch (SQLException e) {
            throw error("No se pudo cambiar el estado de la cita.", e);
        }
    }

    @Override
    public boolean actualizarEstado(int idCita, EstadoCita estado, Connection conn) {
        String sql = "UPDATE citas SET estado_cita = ? WHERE id_cita = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, estado.name());
            ps.setInt(2, idCita);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo cambiar el estado de la cita.", e);
        }
    }

    @Override
    public boolean actualizarFechaHora(int idCita, LocalDate fecha, LocalTime inicio, LocalTime fin,
                                       Connection conn) {
        String sql = "UPDATE citas SET fecha_intervencion = ?, hora_inicio = ?, hora_fin = ? WHERE id_cita = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            JdbcUtils.setNullableDate(ps, 1, fecha);
            JdbcUtils.setNullableTime(ps, 2, inicio);
            JdbcUtils.setNullableTime(ps, 3, fin);
            ps.setInt(4, idCita);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo reprogramar la cita.", e);
        }
    }

    private Cita mapear(ResultSet rs) throws SQLException {
        Cita c = new Cita();
        c.setIdCita(rs.getInt("id_cita"));
        c.setIdPresupuesto(rs.getInt("id_presupuesto"));
        c.setIdProfesional(rs.getInt("id_profesional"));
        c.setIdCliente(rs.getInt("id_cliente"));
        c.setFechaIntervencion(JdbcUtils.getLocalDate(rs, "fecha_intervencion"));
        c.setHoraInicio(JdbcUtils.getLocalTime(rs, "hora_inicio"));
        c.setHoraFin(JdbcUtils.getLocalTime(rs, "hora_fin"));
        c.setEstado(EstadoCita.valueOf(rs.getString("estado_cita")));
        return c;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ese presupuesto ya tiene una cita.", e);
        }
        // Deadlock (1213) o tiempo de bloqueo agotado (1205): otra reserva ha ganado la franja (RN-02).
        if (e.getErrorCode() == 1213 || e.getErrorCode() == 1205) {
            return new AgendaConflictException("La franja horaria seleccionada ya no está disponible. Por favor, elija otro horario.");
        }
        return new LocalRepairException(mensaje, e);
    }
}
