package com.localrepair.repository.jdbc;

import java.math.BigDecimal;
import java.math.RoundingMode;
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
import com.localrepair.models.Valoracion;
import com.localrepair.repository.ValoracionDAO;

public class ValoracionDAOJdbc implements ValoracionDAO {

    private static final Logger LOG = LoggerConfig.getLogger(ValoracionDAOJdbc.class);

    private static final String COLUMNAS =
        "id_valoracion, id_solicitud, id_cliente, id_profesional, puntuacion, comentario, fecha_valoracion";

    public ValoracionDAOJdbc() {
    }

    @Override
    public int insertar(Valoracion valoracion) {
        try (Connection conn = Database.getConnection()) {
            return insertar(valoracion, conn);
        } catch (SQLException e) {
            throw error("No se pudo guardar la valoración.", e);
        }
    }

    @Override
    public int insertar(Valoracion valoracion, Connection conn) {
        String sql = "INSERT INTO valoraciones (id_solicitud, id_cliente, id_profesional, puntuacion, comentario) "
            + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, valoracion.getIdSolicitud());
            ps.setInt(2, valoracion.getIdCliente());
            ps.setInt(3, valoracion.getIdProfesional());
            ps.setInt(4, valoracion.getPuntuacion());
            ps.setString(5, valoracion.getComentario());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                valoracion.setIdValoracion(claves.getInt(1));
                return valoracion.getIdValoracion();
            }
        } catch (SQLException e) {
            throw error("No se pudo guardar la valoración.", e);
        }
    }

    @Override
    public List<Valoracion> ultimasDelProfesional(int idProfesional, int n) {
        String sql = "SELECT " + COLUMNAS + " FROM valoraciones WHERE id_profesional = ? "
            + "ORDER BY fecha_valoracion DESC, id_valoracion DESC LIMIT ?";
        List<Valoracion> valoraciones = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            ps.setInt(2, n);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    valoraciones.add(mapear(rs));
                }
            }
            return valoraciones;
        } catch (SQLException e) {
            throw error("No se pudo cargar las valoraciones.", e);
        }
    }

    @Override
    public List<Valoracion> listarPorProfesional(int idProfesional) {
        String sql = "SELECT " + COLUMNAS + " FROM valoraciones WHERE id_profesional = ? "
            + "ORDER BY fecha_valoracion DESC, id_valoracion DESC";
        List<Valoracion> valoraciones = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    valoraciones.add(mapear(rs));
                }
            }
            return valoraciones;
        } catch (SQLException e) {
            throw error("No se pudo cargar las valoraciones.", e);
        }
    }

    @Override
    public List<Valoracion> listarPorCliente(int idCliente) {
        String sql = "SELECT " + COLUMNAS + " FROM valoraciones WHERE id_cliente = ? "
            + "ORDER BY fecha_valoracion DESC, id_valoracion DESC";
        List<Valoracion> valoraciones = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCliente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    valoraciones.add(mapear(rs));
                }
            }
            return valoraciones;
        } catch (SQLException e) {
            throw error("No se pudo cargar las valoraciones.", e);
        }
    }

    @Override
    public boolean existePorSolicitud(int idSolicitud) {
        String sql = "SELECT 1 FROM valoraciones WHERE id_solicitud = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSolicitud);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw error("No se pudo comprobar la valoración.", e);
        }
    }

    @Override
    public BigDecimal promedioDelProfesional(int idProfesional) {
        try (Connection conn = Database.getConnection()) {
            return promedioDelProfesional(idProfesional, conn);
        } catch (SQLException e) {
            throw error("No se pudo calcular la puntuación media.", e);
        }
    }

    @Override
    public BigDecimal promedioDelProfesional(int idProfesional, Connection conn) {
        String sql = "SELECT COALESCE(AVG(puntuacion), 0) FROM valoraciones WHERE id_profesional = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1).setScale(2, RoundingMode.HALF_UP);
            }
        } catch (SQLException e) {
            throw error("No se pudo calcular la puntuación media.", e);
        }
    }

    private Valoracion mapear(ResultSet rs) throws SQLException {
        Valoracion v = new Valoracion();
        v.setIdValoracion(rs.getInt("id_valoracion"));
        v.setIdSolicitud(rs.getInt("id_solicitud"));
        v.setIdCliente(rs.getInt("id_cliente"));
        v.setIdProfesional(rs.getInt("id_profesional"));
        v.setPuntuacion(rs.getInt("puntuacion"));
        v.setComentario(rs.getString("comentario"));
        v.setFechaValoracion(rs.getObject("fecha_valoracion", LocalDateTime.class));
        return v;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Este servicio ya tiene una valoración.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
