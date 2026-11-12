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
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.exceptions.ReferencedEntityException;
import com.localrepair.models.Vivienda;
import com.localrepair.repository.ViviendaDAO;

public class ViviendaDAOJdbc implements ViviendaDAO {

    private static final Logger LOG = LoggerConfig.getLogger(ViviendaDAOJdbc.class);

    private static final int ERROR_FK_REFERENCIADA = 1451;

    private static final String COLUMNAS =
        "id_vivienda, id_cliente, alias, direccion, codigo_postal, poblacion, notas_acceso";

    public ViviendaDAOJdbc() {
    }

    @Override
    public int insertar(Vivienda vivienda) {
        String sql = "INSERT INTO viviendas (id_cliente, alias, direccion, codigo_postal, poblacion, notas_acceso) "
            + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, vivienda.getIdCliente());
            ps.setString(2, vivienda.getAlias());
            ps.setString(3, vivienda.getDireccion());
            ps.setString(4, vivienda.getCodigoPostal());
            ps.setString(5, vivienda.getPoblacion());
            ps.setString(6, vivienda.getNotasAcceso());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                vivienda.setIdVivienda(claves.getInt(1));
                return vivienda.getIdVivienda();
            }
        } catch (SQLException e) {
            throw error("No se pudo guardar la vivienda.", e);
        }
    }

    @Override
    public boolean actualizar(Vivienda vivienda) {
        String sql = "UPDATE viviendas SET alias = ?, direccion = ?, codigo_postal = ?, poblacion = ?, "
            + "notas_acceso = ? WHERE id_vivienda = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, vivienda.getAlias());
            ps.setString(2, vivienda.getDireccion());
            ps.setString(3, vivienda.getCodigoPostal());
            ps.setString(4, vivienda.getPoblacion());
            ps.setString(5, vivienda.getNotasAcceso());
            ps.setInt(6, vivienda.getIdVivienda());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo actualizar la vivienda.", e);
        }
    }

    @Override
    public boolean eliminar(int idVivienda) {
        String sql = "DELETE FROM viviendas WHERE id_vivienda = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idVivienda);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            // Si tiene solicitudes la FK es RESTRICT y MySQL lo rechaza con el código 1451.
            if (e.getErrorCode() == ERROR_FK_REFERENCIADA) {
                LOG.log(Level.INFO, "Vivienda id " + idVivienda + " con solicitudes: no se elimina");
                throw new ReferencedEntityException("La vivienda tiene solicitudes asociadas.", e);
            }
            throw error("No se pudo eliminar la vivienda.", e);
        }
    }

    @Override
    public Optional<Vivienda> buscarPorId(int idVivienda) {
        String sql = "SELECT " + COLUMNAS + " FROM viviendas WHERE id_vivienda = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idVivienda);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo buscar la vivienda.", e);
        }
    }

    @Override
    public List<Vivienda> listarPorCliente(int idCliente) {
        String sql = "SELECT " + COLUMNAS + " FROM viviendas WHERE id_cliente = ? ORDER BY alias";
        List<Vivienda> viviendas = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCliente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    viviendas.add(mapear(rs));
                }
            }
            return viviendas;
        } catch (SQLException e) {
            throw error("No se pudo listar las viviendas.", e);
        }
    }

    private Vivienda mapear(ResultSet rs) throws SQLException {
        Vivienda v = new Vivienda();
        v.setIdVivienda(rs.getInt("id_vivienda"));
        v.setIdCliente(rs.getInt("id_cliente"));
        v.setAlias(rs.getString("alias"));
        v.setDireccion(rs.getString("direccion"));
        v.setCodigoPostal(rs.getString("codigo_postal"));
        v.setPoblacion(rs.getString("poblacion"));
        v.setNotasAcceso(rs.getString("notas_acceso"));
        return v;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ya existe una vivienda con esos datos.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
