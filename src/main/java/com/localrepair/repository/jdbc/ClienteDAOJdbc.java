package com.localrepair.repository.jdbc;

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
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.models.Cliente;
import com.localrepair.repository.ClienteDAO;

public class ClienteDAOJdbc implements ClienteDAO {

    private static final Logger LOG = LoggerConfig.getLogger(ClienteDAOJdbc.class);

    private static final String SELECT_CLIENTE =
        "SELECT u.id_usuario, u.nombre, u.apellidos, u.email, u.nif, u.password_hash, u.rol, u.fecha_registro, "
        + "u.activo, "
        + "c.telefono, c.direccion_principal "
        + "FROM clientes c JOIN usuarios u ON u.id_usuario = c.id_cliente ";

    public ClienteDAOJdbc() {
    }

    @Override
    public void insertar(Cliente cliente) {
        try (Connection conn = Database.getConnection()) {
            insertar(cliente, conn);
        } catch (SQLException e) {
            throw error("No se pudo guardar el cliente.", e);
        }
    }

    @Override
    public void insertar(Cliente cliente, Connection conn) {
        String sql = "INSERT INTO clientes (id_cliente, telefono, direccion_principal) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, cliente.getIdUsuario());
            ps.setString(2, cliente.getTelefono());
            ps.setString(3, cliente.getDireccionPrincipal());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw error("No se pudo guardar el cliente.", e);
        }
    }

    @Override
    public Optional<Cliente> buscarPorId(int idCliente) {
        String sql = SELECT_CLIENTE + "WHERE c.id_cliente = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCliente);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo buscar el cliente.", e);
        }
    }

    @Override
    public boolean actualizar(Cliente cliente) {
        String sql = "UPDATE clientes SET telefono = ?, direccion_principal = ? WHERE id_cliente = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cliente.getTelefono());
            ps.setString(2, cliente.getDireccionPrincipal());
            ps.setInt(3, cliente.getIdUsuario());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo actualizar el cliente.", e);
        }
    }

    @Override
    public List<Cliente> listar() {
        String sql = SELECT_CLIENTE + "ORDER BY c.id_cliente";
        List<Cliente> clientes = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                clientes.add(mapear(rs));
            }
            return clientes;
        } catch (SQLException e) {
            throw error("No se pudo listar los clientes.", e);
        }
    }

    private Cliente mapear(ResultSet rs) throws SQLException {
        Cliente c = new Cliente();
        c.setIdUsuario(rs.getInt("id_usuario"));
        c.setNombre(rs.getString("nombre"));
        c.setApellidos(rs.getString("apellidos"));
        c.setEmail(rs.getString("email"));
        c.setNif(rs.getString("nif"));
        c.setPasswordHash(rs.getString("password_hash"));
        c.setRol(RolUsuario.valueOf(rs.getString("rol")));
        c.setFechaRegistro(JdbcUtils.getLocalDateTime(rs, "fecha_registro"));
        c.setActivo(rs.getBoolean("activo"));
        c.setTelefono(rs.getString("telefono"));
        c.setDireccionPrincipal(rs.getString("direccion_principal"));
        return c;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ya existe un cliente con esos datos.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
