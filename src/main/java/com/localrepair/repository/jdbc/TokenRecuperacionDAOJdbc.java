package com.localrepair.repository.jdbc;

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
import com.localrepair.models.TokenRecuperacion;
import com.localrepair.repository.TokenRecuperacionDAO;

public class TokenRecuperacionDAOJdbc implements TokenRecuperacionDAO {

    private static final Logger LOG = LoggerConfig.getLogger(TokenRecuperacionDAOJdbc.class);

    public TokenRecuperacionDAOJdbc() {
    }

    @Override
    public int insertar(TokenRecuperacion token) {
        String sql = "INSERT INTO tokens_recuperacion (id_usuario, token_hash, fecha_expiracion) VALUES (?, ?, ?)";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, token.getIdUsuario());
            ps.setString(2, token.getTokenHash());
            ps.setObject(3, token.getFechaExpiracion());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                token.setIdToken(claves.getInt(1));
                return token.getIdToken();
            }
        } catch (SQLException e) {
            throw error("No se pudo guardar el token de recuperación.", e);
        }
    }

    @Override
    public List<TokenRecuperacion> buscarVigentesPorUsuario(int idUsuario) {
        String sql = "SELECT id_token, id_usuario, token_hash, fecha_expiracion, usado, fecha_creacion "
            + "FROM tokens_recuperacion WHERE id_usuario = ? AND usado = FALSE AND fecha_expiracion > NOW() "
            + "ORDER BY fecha_creacion DESC";
        List<TokenRecuperacion> tokens = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tokens.add(mapear(rs));
                }
            }
            return tokens;
        } catch (SQLException e) {
            throw error("No se pudo buscar el token de recuperación.", e);
        }
    }

    @Override
    public boolean marcarUsado(int idToken) {
        String sql = "UPDATE tokens_recuperacion SET usado = TRUE WHERE id_token = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idToken);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo marcar el token como usado.", e);
        }
    }

    private TokenRecuperacion mapear(ResultSet rs) throws SQLException {
        TokenRecuperacion t = new TokenRecuperacion();
        t.setIdToken(rs.getInt("id_token"));
        t.setIdUsuario(rs.getInt("id_usuario"));
        t.setTokenHash(rs.getString("token_hash"));
        t.setFechaExpiracion(rs.getObject("fecha_expiracion", LocalDateTime.class));
        t.setUsado(rs.getBoolean("usado"));
        t.setFechaCreacion(rs.getObject("fecha_creacion", LocalDateTime.class));
        return t;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ya existe un token con esos datos.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
