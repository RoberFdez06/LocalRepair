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
import com.localrepair.models.AdjuntoSolicitud;
import com.localrepair.repository.AdjuntoDAO;

public class AdjuntoDAOJdbc implements AdjuntoDAO {

    private static final Logger LOG = LoggerConfig.getLogger(AdjuntoDAOJdbc.class);

    public AdjuntoDAOJdbc() {
    }

    @Override
    public int insertar(AdjuntoSolicitud adjunto) {
        try (Connection conn = Database.getConnection()) {
            return insertar(adjunto, conn);
        } catch (SQLException e) {
            throw error("No se pudo guardar el adjunto.", e);
        }
    }

    @Override
    public int insertar(AdjuntoSolicitud adjunto, Connection conn) {
        String sql = "INSERT INTO adjuntos_solicitud (id_solicitud, ruta_archivo, nombre_original) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, adjunto.getIdSolicitud());
            ps.setString(2, adjunto.getRutaArchivo());
            ps.setString(3, adjunto.getNombreOriginal());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                adjunto.setIdAdjunto(claves.getInt(1));
                return adjunto.getIdAdjunto();
            }
        } catch (SQLException e) {
            throw error("No se pudo guardar el adjunto.", e);
        }
    }

    @Override
    public List<AdjuntoSolicitud> listarPorSolicitud(int idSolicitud) {
        String sql = "SELECT id_adjunto, id_solicitud, ruta_archivo, nombre_original, fecha_subida "
            + "FROM adjuntos_solicitud WHERE id_solicitud = ? ORDER BY id_adjunto";
        List<AdjuntoSolicitud> adjuntos = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSolicitud);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    adjuntos.add(mapear(rs));
                }
            }
            return adjuntos;
        } catch (SQLException e) {
            throw error("No se pudo listar los adjuntos.", e);
        }
    }

    private AdjuntoSolicitud mapear(ResultSet rs) throws SQLException {
        AdjuntoSolicitud a = new AdjuntoSolicitud();
        a.setIdAdjunto(rs.getInt("id_adjunto"));
        a.setIdSolicitud(rs.getInt("id_solicitud"));
        a.setRutaArchivo(rs.getString("ruta_archivo"));
        a.setNombreOriginal(rs.getString("nombre_original"));
        a.setFechaSubida(rs.getObject("fecha_subida", LocalDateTime.class));
        return a;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ya existe un adjunto con esos datos.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
