package com.localrepair.repository.jdbc;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.models.Profesional;
import com.localrepair.repository.ProfesionalDAO;

public class ProfesionalDAOJdbc implements ProfesionalDAO {

    private static final Logger LOG = LoggerConfig.getLogger(ProfesionalDAOJdbc.class);

    private static final String SELECT_PROFESIONAL =
        "SELECT u.id_usuario, u.nombre, u.apellidos, u.email, u.nif, u.password_hash, u.rol, u.fecha_registro, "
        + "u.activo, p.tarifa_hora_base, p.radio_cobertura_km, p.codigo_postal_base, p.telefono, "
        + "p.puntuacion_media, p.estado_cuenta, p.cancelaciones_semana "
        + "FROM profesionales p JOIN usuarios u ON u.id_usuario = p.id_profesional ";

    public ProfesionalDAOJdbc() {
    }

    @Override
    public void insertar(Profesional profesional) {
        try (Connection conn = Database.getConnection()) {
            insertar(profesional, conn);
        } catch (SQLException e) {
            throw error("No se pudo guardar el profesional.", e);
        }
    }

    @Override
    public void insertar(Profesional profesional, Connection conn) {
        String sql = "INSERT INTO profesionales (id_profesional, tarifa_hora_base, radio_cobertura_km, "
            + "codigo_postal_base, telefono) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, profesional.getIdUsuario());
            ps.setBigDecimal(2, profesional.getTarifaHoraBase());
            ps.setInt(3, profesional.getRadioCoberturaKm());
            ps.setString(4, profesional.getCodigoPostalBase());
            ps.setString(5, profesional.getTelefono());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw error("No se pudo guardar el profesional.", e);
        }
    }

    @Override
    public Optional<Profesional> buscarPorId(int idProfesional) {
        String sql = SELECT_PROFESIONAL + "WHERE p.id_profesional = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo buscar el profesional.", e);
        }
    }

    @Override
    public boolean actualizar(Profesional profesional) {
        String sql = "UPDATE profesionales SET tarifa_hora_base = ?, radio_cobertura_km = ?, "
            + "codigo_postal_base = ? WHERE id_profesional = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, profesional.getTarifaHoraBase());
            ps.setInt(2, profesional.getRadioCoberturaKm());
            ps.setString(3, profesional.getCodigoPostalBase());
            ps.setInt(4, profesional.getIdUsuario());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo actualizar el profesional.", e);
        }
    }

    @Override
    public List<Profesional> listar(EstadoCuenta estado) {
        String sql = SELECT_PROFESIONAL + (estado == null ? "" : "WHERE p.estado_cuenta = ? ")
            + "ORDER BY p.id_profesional";
        List<Profesional> profesionales = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            if (estado != null) {
                ps.setString(1, estado.name());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    profesionales.add(mapear(rs));
                }
            }
            return profesionales;
        } catch (SQLException e) {
            throw error("No se pudo listar los profesionales.", e);
        }
    }

    @Override
    public List<Profesional> listarActivosAcreditadosEnCategoria(int idCategoria) {
        String sql = SELECT_PROFESIONAL
            + "WHERE p.estado_cuenta = 'ACTIVO' AND u.activo = TRUE AND EXISTS ("
            + "SELECT 1 FROM acreditaciones_profesional a WHERE a.id_profesional = p.id_profesional "
            + "AND a.id_categoria = ? AND a.estado_validacion = 'VALIDADO') "
            + "ORDER BY p.puntuacion_media DESC";
        List<Profesional> profesionales = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCategoria);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    profesionales.add(mapear(rs));
                }
            }
            return profesionales;
        } catch (SQLException e) {
            throw error("No se pudo listar los profesionales.", e);
        }
    }

    @Override
    public boolean actualizarEstadoCuenta(int idProfesional, EstadoCuenta estado) {
        try (Connection conn = Database.getConnection()) {
            return actualizarEstadoCuenta(idProfesional, estado, conn);
        } catch (SQLException e) {
            throw error("No se pudo cambiar el estado de la cuenta.", e);
        }
    }

    @Override
    public boolean actualizarEstadoCuenta(int idProfesional, EstadoCuenta estado, Connection conn) {
        String sql = "UPDATE profesionales SET estado_cuenta = ? WHERE id_profesional = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, estado.name());
            ps.setInt(2, idProfesional);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo cambiar el estado de la cuenta.", e);
        }
    }

    @Override
    public int congelarSiActiva(int idProfesional, Connection conn) {
        String sql = "UPDATE profesionales SET estado_cuenta = 'CONGELADO_REVISION' "
            + "WHERE id_profesional = ? AND estado_cuenta = 'ACTIVO'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw error("No se pudo congelar la cuenta.", e);
        }
    }

    @Override
    public boolean decrementarCancelaciones(int idProfesional, Connection conn) {
        String sql = "UPDATE profesionales SET cancelaciones_semana = GREATEST(cancelaciones_semana - 1, 0) "
            + "WHERE id_profesional = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo actualizar el contador de cancelaciones.", e);
        }
    }

    @Override
    public boolean incrementarCancelaciones(int idProfesional) {
        try (Connection conn = Database.getConnection()) {
            return incrementarCancelaciones(idProfesional, conn);
        } catch (SQLException e) {
            throw error("No se pudo actualizar el contador de cancelaciones.", e);
        }
    }

    @Override
    public boolean incrementarCancelaciones(int idProfesional, Connection conn) {
        String sql = "UPDATE profesionales SET cancelaciones_semana = cancelaciones_semana + 1 "
            + "WHERE id_profesional = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo actualizar el contador de cancelaciones.", e);
        }
    }

    @Override
    public boolean reiniciarCancelaciones(int idProfesional) {
        try (Connection conn = Database.getConnection()) {
            return reiniciarCancelaciones(idProfesional, conn);
        } catch (SQLException e) {
            throw error("No se pudo reiniciar el contador de cancelaciones.", e);
        }
    }

    @Override
    public boolean reiniciarCancelaciones(int idProfesional, Connection conn) {
        String sql = "UPDATE profesionales SET cancelaciones_semana = 0 WHERE id_profesional = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo reiniciar el contador de cancelaciones.", e);
        }
    }

    @Override
    public boolean actualizarPuntuacionMedia(int idProfesional, BigDecimal puntuacion) {
        try (Connection conn = Database.getConnection()) {
            return actualizarPuntuacionMedia(idProfesional, puntuacion, conn);
        } catch (SQLException e) {
            throw error("No se pudo actualizar la puntuación media.", e);
        }
    }

    @Override
    public boolean actualizarPuntuacionMedia(int idProfesional, BigDecimal puntuacion, Connection conn) {
        String sql = "UPDATE profesionales SET puntuacion_media = ? WHERE id_profesional = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, puntuacion);
            ps.setInt(2, idProfesional);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo actualizar la puntuación media.", e);
        }
    }

    @Override
    public boolean estaAcreditadoEnCategoria(int idProfesional, int idCategoria) {
        String sql = "SELECT 1 FROM acreditaciones_profesional "
            + "WHERE id_profesional = ? AND id_categoria = ? AND estado_validacion = 'VALIDADO'";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            ps.setInt(2, idCategoria);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw error("No se pudo comprobar la acreditación.", e);
        }
    }

    private Profesional mapear(ResultSet rs) throws SQLException {
        Profesional p = new Profesional();
        p.setIdUsuario(rs.getInt("id_usuario"));
        p.setNombre(rs.getString("nombre"));
        p.setApellidos(rs.getString("apellidos"));
        p.setEmail(rs.getString("email"));
        p.setNif(rs.getString("nif"));
        p.setPasswordHash(rs.getString("password_hash"));
        p.setRol(RolUsuario.valueOf(rs.getString("rol")));
        p.setFechaRegistro(JdbcUtils.getLocalDateTime(rs, "fecha_registro"));
        p.setActivo(rs.getBoolean("activo"));
        p.setTarifaHoraBase(JdbcUtils.getBigDecimal(rs, "tarifa_hora_base"));
        p.setRadioCoberturaKm(rs.getInt("radio_cobertura_km"));
        p.setCodigoPostalBase(rs.getString("codigo_postal_base"));
        p.setTelefono(rs.getString("telefono"));
        p.setPuntuacionMedia(JdbcUtils.getBigDecimal(rs, "puntuacion_media"));
        p.setEstadoCuenta(EstadoCuenta.valueOf(rs.getString("estado_cuenta")));
        p.setCancelacionesSemana(rs.getInt("cancelaciones_semana"));
        return p;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ya existe un profesional con esos datos.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
