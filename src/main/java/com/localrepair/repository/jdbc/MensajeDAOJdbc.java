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
import com.localrepair.models.Mensaje;
import com.localrepair.repository.MensajeDAO;

public class MensajeDAOJdbc implements MensajeDAO {

    private static final Logger LOG = LoggerConfig.getLogger(MensajeDAOJdbc.class);

    public MensajeDAOJdbc() {
    }

    @Override
    public int insertar(Mensaje mensaje) {
        String sql = "INSERT INTO mensajes (id_solicitud, id_emisor, id_receptor, contenido) VALUES (?, ?, ?, ?)";
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, mensaje.getIdSolicitud());
            ps.setInt(2, mensaje.getIdEmisor());
            ps.setInt(3, mensaje.getIdReceptor());
            ps.setString(4, mensaje.getContenido());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                mensaje.setIdMensaje(claves.getInt(1));
                return mensaje.getIdMensaje();
            }
        } catch (SQLException e) {
            throw error("No se pudo enviar el mensaje.", e);
        }
    }

    @Override
    public List<Mensaje> listarPorSolicitud(int idSolicitud) {
        String sql = "SELECT id_mensaje, id_solicitud, id_emisor, id_receptor, contenido, leido, fecha_envio "
            + "FROM mensajes WHERE id_solicitud = ? ORDER BY fecha_envio, id_mensaje";
        List<Mensaje> mensajes = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSolicitud);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    mensajes.add(mapear(rs));
                }
            }
            return mensajes;
        } catch (SQLException e) {
            throw error("No se pudo cargar los mensajes.", e);
        }
    }

    @Override
    public int marcarLeidos(int idSolicitud, int idReceptor) {
        String sql = "UPDATE mensajes SET leido = TRUE WHERE id_solicitud = ? AND id_receptor = ? AND leido = FALSE";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSolicitud);
            ps.setInt(2, idReceptor);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw error("No se pudo marcar los mensajes.", e);
        }
    }

    private Mensaje mapear(ResultSet rs) throws SQLException {
        Mensaje m = new Mensaje();
        m.setIdMensaje(rs.getInt("id_mensaje"));
        m.setIdSolicitud(rs.getInt("id_solicitud"));
        m.setIdEmisor(rs.getInt("id_emisor"));
        m.setIdReceptor(rs.getInt("id_receptor"));
        m.setContenido(rs.getString("contenido"));
        m.setLeido(rs.getBoolean("leido"));
        m.setFechaEnvio(rs.getObject("fecha_envio", LocalDateTime.class));
        return m;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ya existe un mensaje con esos datos.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
