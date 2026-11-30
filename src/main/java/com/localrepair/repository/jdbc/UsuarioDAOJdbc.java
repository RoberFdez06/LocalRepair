package com.localrepair.repository.jdbc;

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
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.models.Usuario;
import com.localrepair.repository.UsuarioDAO;

public class UsuarioDAOJdbc implements UsuarioDAO {

    private static final Logger LOG = LoggerConfig.getLogger(UsuarioDAOJdbc.class);

    private static final String COLUMNAS =
        "id_usuario, nombre, apellidos, email, nif, password_hash, rol, fecha_registro, activo";

    public UsuarioDAOJdbc() {
    }

    @Override
    public int insertar(Usuario usuario) {
        try (Connection conn = Database.getConnection()) {
            return insertar(usuario, conn);
        } catch (SQLException e) {
            throw error("No se pudo guardar el usuario.", e);
        }
    }

    @Override
    public int insertar(Usuario usuario, Connection conn) {
        String sql = "INSERT INTO usuarios (nombre, apellidos, email, nif, password_hash, rol, activo) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, usuario.getNombre());
            ps.setString(2, usuario.getApellidos());
            ps.setString(3, usuario.getEmail());
            ps.setString(4, usuario.getNif());
            ps.setString(5, usuario.getPasswordHash());
            ps.setString(6, usuario.getRol().name());
            ps.setBoolean(7, usuario.isActivo());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                usuario.setIdUsuario(claves.getInt(1));
                return usuario.getIdUsuario();
            }
        } catch (SQLException e) {
            throw error("No se pudo guardar el usuario.", e);
        }
    }

    @Override
    public Optional<Usuario> buscarPorEmail(String email) {
        String sql = "SELECT " + COLUMNAS + " FROM usuarios WHERE email = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo buscar el usuario.", e);
        }
    }

    @Override
    public Optional<Usuario> buscarPorId(int idUsuario) {
        String sql = "SELECT " + COLUMNAS + " FROM usuarios WHERE id_usuario = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo buscar el usuario.", e);
        }
    }

    @Override
    public boolean existeEmail(String email) {
        String sql = "SELECT 1 FROM usuarios WHERE email = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw error("No se pudo comprobar el email.", e);
        }
    }

    @Override
    public boolean existeNif(String nif) {
        String sql = "SELECT 1 FROM usuarios WHERE nif = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nif);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw error("No se pudo comprobar el NIF.", e);
        }
    }

    @Override
    public List<Usuario> listar() {
        String sql = "SELECT " + COLUMNAS + " FROM usuarios ORDER BY id_usuario";
        List<Usuario> usuarios = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                usuarios.add(mapear(rs));
            }
            return usuarios;
        } catch (SQLException e) {
            throw error("No se pudo listar los usuarios.", e);
        }
    }

    @Override
    public List<Usuario> listarPorRol(RolUsuario rol) {
        String sql = "SELECT " + COLUMNAS + " FROM usuarios WHERE rol = ? ORDER BY id_usuario";
        List<Usuario> usuarios = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rol.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    usuarios.add(mapear(rs));
                }
            }
            return usuarios;
        } catch (SQLException e) {
            throw error("No se pudo listar los usuarios.", e);
        }
    }

    @Override
    public boolean actualizarActivo(int idUsuario, boolean activo) {
        try (Connection conn = Database.getConnection()) {
            return actualizarActivo(idUsuario, activo, conn);
        } catch (SQLException e) {
            throw error("No se pudo cambiar el estado del usuario.", e);
        }
    }

    @Override
    public boolean actualizarActivo(int idUsuario, boolean activo, Connection conn) {
        String sql = "UPDATE usuarios SET activo = ? WHERE id_usuario = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, activo);
            ps.setInt(2, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo cambiar el estado del usuario.", e);
        }
    }

    @Override
    public boolean actualizarPassword(int idUsuario, String passwordHash) {
        String sql = "UPDATE usuarios SET password_hash = ? WHERE id_usuario = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setInt(2, idUsuario);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo cambiar la contraseña.", e);
        }
    }

    @Override
    public boolean actualizarDatos(Usuario usuario) {
        String sql = "UPDATE usuarios SET nombre = ?, apellidos = ?, email = ? WHERE id_usuario = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, usuario.getNombre());
            ps.setString(2, usuario.getApellidos());
            ps.setString(3, usuario.getEmail());
            ps.setInt(4, usuario.getIdUsuario());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo actualizar el usuario.", e);
        }
    }

    private Usuario mapear(ResultSet rs) throws SQLException {
        Usuario u = new Usuario();
        u.setIdUsuario(rs.getInt("id_usuario"));
        u.setNombre(rs.getString("nombre"));
        u.setApellidos(rs.getString("apellidos"));
        u.setEmail(rs.getString("email"));
        u.setNif(rs.getString("nif"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setRol(RolUsuario.valueOf(rs.getString("rol")));
        u.setFechaRegistro(JdbcUtils.getLocalDateTime(rs, "fecha_registro"));
        u.setActivo(rs.getBoolean("activo"));
        return u;
    }

    // En el log solo va el código del error: el mensaje de MySQL puede llevar datos del usuario.
    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ya existe un usuario con ese email o NIF.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
