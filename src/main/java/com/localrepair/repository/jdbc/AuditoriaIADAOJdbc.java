package com.localrepair.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.TipoOperacionIA;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.models.AuditoriaIA;
import com.localrepair.repository.AuditoriaIADAO;

public class AuditoriaIADAOJdbc implements AuditoriaIADAO {

    private static final Logger LOG = LoggerConfig.getLogger(AuditoriaIADAOJdbc.class);

    public AuditoriaIADAOJdbc() {
    }

    @Override
    public int insertar(AuditoriaIA auditoria) {
        String sql = "INSERT INTO auditoria_ia (id_usuario, tipo_operacion, prompt_anonimizado, respuesta_ia, "
            + "aceptado_por_usuario, latencia_ms) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, auditoria.getIdUsuario());
            ps.setString(2, auditoria.getTipoOperacion().name());
            ps.setString(3, auditoria.getPromptAnonimizado());
            ps.setString(4, auditoria.getRespuestaIa());
            ps.setBoolean(5, auditoria.isAceptadoPorUsuario());
            if (auditoria.getLatenciaMs() == null) {
                ps.setNull(6, Types.INTEGER);
            } else {
                ps.setInt(6, auditoria.getLatenciaMs());
            }
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                auditoria.setIdAuditoria(claves.getInt(1));
                return auditoria.getIdAuditoria();
            }
        } catch (SQLException e) {
            throw error("No se pudo guardar el registro de auditoría de IA.", e);
        }
    }

    @Override
    public List<AuditoriaIA> listar(int limite) {
        String sql = "SELECT id_auditoria, id_usuario, tipo_operacion, prompt_anonimizado, respuesta_ia, "
            + "aceptado_por_usuario, latencia_ms, fecha_registro FROM auditoria_ia "
            + "ORDER BY fecha_registro DESC, id_auditoria DESC LIMIT ?";
        List<AuditoriaIA> registros = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    registros.add(mapear(rs));
                }
            }
            return registros;
        } catch (SQLException e) {
            throw error("No se pudo cargar la auditoría de IA.", e);
        }
    }

    @Override
    public double tasaAceptacion() {
        String sql = "SELECT COALESCE(AVG(aceptado_por_usuario) * 100, 0) FROM auditoria_ia";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getDouble(1);
        } catch (SQLException e) {
            throw error("No se pudo calcular la tasa de aceptación.", e);
        }
    }

    @Override
    public boolean actualizarAceptado(int idAuditoria, boolean aceptado) {
        String sql = "UPDATE auditoria_ia SET aceptado_por_usuario = ? WHERE id_auditoria = ?";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, aceptado);
            ps.setInt(2, idAuditoria);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo actualizar la auditoría.", e);
        }
    }

    @Override
    public boolean marcarUltima(int idUsuario, TipoOperacionIA tipo, boolean aceptado) {
        // ORDER BY ... LIMIT 1 en el UPDATE evita la subconsulta sobre la misma tabla, que MySQL no admite.
        String sql = "UPDATE auditoria_ia SET aceptado_por_usuario = ? WHERE id_usuario = ? AND tipo_operacion = ? "
            + "ORDER BY id_auditoria DESC LIMIT 1";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, aceptado);
            ps.setInt(2, idUsuario);
            ps.setString(3, tipo.name());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo guardar la decisión sobre la sugerencia de IA.", e);
        }
    }

    private AuditoriaIA mapear(ResultSet rs) throws SQLException {
        AuditoriaIA a = new AuditoriaIA();
        a.setIdAuditoria(rs.getInt("id_auditoria"));
        a.setIdUsuario(rs.getInt("id_usuario"));
        a.setTipoOperacion(TipoOperacionIA.valueOf(rs.getString("tipo_operacion")));
        a.setPromptAnonimizado(rs.getString("prompt_anonimizado"));
        a.setRespuestaIa(rs.getString("respuesta_ia"));
        a.setAceptadoPorUsuario(rs.getBoolean("aceptado_por_usuario"));
        a.setLatenciaMs(JdbcUtils.getInteger(rs, "latencia_ms"));
        a.setFechaRegistro(JdbcUtils.getLocalDateTime(rs, "fecha_registro"));
        return a;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ya existe un registro de auditoría con esos datos.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
