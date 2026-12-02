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
import com.localrepair.models.CategoriaServicio;
import com.localrepair.repository.CategoriaDAO;

public class CategoriaDAOJdbc implements CategoriaDAO {

    private static final Logger LOG = LoggerConfig.getLogger(CategoriaDAOJdbc.class);

    private static final int ERROR_FK_REFERENCIADA = 1451;

    private static final String COLUMNAS =
        "id_categoria, nombre_categoria, descripcion, porcentaje_comision, requiere_licencia";

    public CategoriaDAOJdbc() {
    }

    @Override
    public int insertar(CategoriaServicio categoria) {
        String sql = "INSERT INTO categorias_servicio (nombre_categoria, descripcion, porcentaje_comision, "
            + "requiere_licencia) VALUES (?, ?, ?, ?)";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, categoria.getNombreCategoria());
            ps.setString(2, categoria.getDescripcion());
            ps.setBigDecimal(3, categoria.getPorcentajeComision());
            ps.setBoolean(4, categoria.isRequiereLicencia());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                categoria.setIdCategoria(claves.getInt(1));
                return categoria.getIdCategoria();
            }
        } catch (SQLException e) {
            throw error("No se pudo guardar la categoría.", e);
        }
    }

    @Override
    public boolean actualizar(CategoriaServicio categoria) {
        String sql = "UPDATE categorias_servicio SET nombre_categoria = ?, descripcion = ?, "
            + "porcentaje_comision = ?, requiere_licencia = ? WHERE id_categoria = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, categoria.getNombreCategoria());
            ps.setString(2, categoria.getDescripcion());
            ps.setBigDecimal(3, categoria.getPorcentajeComision());
            ps.setBoolean(4, categoria.isRequiereLicencia());
            ps.setInt(5, categoria.getIdCategoria());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo actualizar la categoría.", e);
        }
    }

    @Override
    public boolean eliminarSinAcreditaciones(int idCategoria) {
        // Un solo DELETE: comprobar y borrar es atómico y no se pierden licencias por la FK en cascada.
        String sql = "DELETE FROM categorias_servicio WHERE id_categoria = ? AND NOT EXISTS "
            + "(SELECT 1 FROM acreditaciones_profesional a WHERE a.id_categoria = categorias_servicio.id_categoria)";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCategoria);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            // Si tiene solicitudes la FK es RESTRICT y MySQL lo rechaza con el código 1451.
            if (e.getErrorCode() == ERROR_FK_REFERENCIADA) {
                LOG.log(Level.INFO, "Categoría id " + idCategoria + " con solicitudes: no se elimina");
                throw new ReferencedEntityException("La categoría tiene solicitudes asociadas.", e);
            }
            throw error("No se pudo eliminar la categoría.", e);
        }
    }

    @Override
    public Optional<CategoriaServicio> buscarPorId(int idCategoria) {
        String sql = "SELECT " + COLUMNAS + " FROM categorias_servicio WHERE id_categoria = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCategoria);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo buscar la categoría.", e);
        }
    }

    @Override
    public Optional<CategoriaServicio> buscarPorNombre(String nombre) {
        String sql = "SELECT " + COLUMNAS + " FROM categorias_servicio WHERE nombre_categoria = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nombre);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo buscar la categoría.", e);
        }
    }

    @Override
    public List<CategoriaServicio> listar() {
        String sql = "SELECT " + COLUMNAS + " FROM categorias_servicio ORDER BY nombre_categoria";
        List<CategoriaServicio> categorias = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categorias.add(mapear(rs));
            }
            return categorias;
        } catch (SQLException e) {
            throw error("No se pudo listar las categorías.", e);
        }
    }

    private CategoriaServicio mapear(ResultSet rs) throws SQLException {
        CategoriaServicio c = new CategoriaServicio();
        c.setIdCategoria(rs.getInt("id_categoria"));
        c.setNombreCategoria(rs.getString("nombre_categoria"));
        c.setDescripcion(rs.getString("descripcion"));
        c.setPorcentajeComision(JdbcUtils.getBigDecimal(rs, "porcentaje_comision"));
        c.setRequiereLicencia(rs.getBoolean("requiere_licencia"));
        return c;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ya existe una categoría con ese nombre.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
