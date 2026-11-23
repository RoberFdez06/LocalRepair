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
import com.localrepair.dto.ContactoObraDTO;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.repository.ContactoObraDAO;

public class ContactoObraDAOJdbc implements ContactoObraDAO {

    private static final Logger LOG = LoggerConfig.getLogger(ContactoObraDAOJdbc.class);

    private static final String COLUMNAS =
        "s.id_solicitud, s.estado_solicitud, p.id_profesional, ci.id_cita, u.nombre, u.apellidos, cl.telefono, "
        + "v.alias, v.direccion, v.codigo_postal, v.poblacion, v.notas_acceso";

    // Cliente y vivienda salen de la solicitud; el profesional y la cita, del presupuesto aceptado.
    private static final String UNION_CLIENTE_VIVIENDA =
        "JOIN viviendas v ON v.id_vivienda = s.id_vivienda "
        + "JOIN clientes cl ON cl.id_cliente = s.id_cliente "
        + "JOIN usuarios u ON u.id_usuario = s.id_cliente ";

    public ContactoObraDAOJdbc() {
    }

    @Override
    public Optional<ContactoObraDTO> buscarPorSolicitud(int idSolicitud) {
        String sql = "SELECT " + COLUMNAS + " FROM solicitudes_averia s " + UNION_CLIENTE_VIVIENDA
            + "LEFT JOIN presupuestos p ON p.id_solicitud = s.id_solicitud AND p.estado_presupuesto = 'ACEPTADO' "
            + "LEFT JOIN citas ci ON ci.id_presupuesto = p.id_presupuesto "
            + "WHERE s.id_solicitud = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSolicitud);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudieron cargar los datos del cliente.", e);
        }
    }

    @Override
    public List<ContactoObraDTO> listarPorCitas(List<Integer> idsCita) {
        List<ContactoObraDTO> contactos = new ArrayList<>();
        if (idsCita == null || idsCita.isEmpty()) {
            return contactos;
        }
        // Un "?" por cada cita de la lista.
        StringBuilder marcas = new StringBuilder();
        for (int i = 0; i < idsCita.size(); i++) {
            marcas.append(i == 0 ? "?" : ", ?");
        }
        String sql = "SELECT " + COLUMNAS + " FROM citas ci "
            + "JOIN presupuestos p ON p.id_presupuesto = ci.id_presupuesto "
            + "JOIN solicitudes_averia s ON s.id_solicitud = p.id_solicitud " + UNION_CLIENTE_VIVIENDA
            + "WHERE ci.id_cita IN (" + marcas + ")";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < idsCita.size(); i++) {
                ps.setInt(i + 1, idsCita.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    contactos.add(mapear(rs));
                }
            }
            return contactos;
        } catch (SQLException e) {
            throw error("No se pudieron cargar los datos de los clientes.", e);
        }
    }

    private ContactoObraDTO mapear(ResultSet rs) throws SQLException {
        return new ContactoObraDTO(
            rs.getInt("id_solicitud"),
            JdbcUtils.getInteger(rs, "id_cita"),
            JdbcUtils.getInteger(rs, "id_profesional"),
            EstadoSolicitud.valueOf(rs.getString("estado_solicitud")),
            rs.getString("nombre"),
            rs.getString("apellidos"),
            rs.getString("telefono"),
            rs.getString("alias"),
            rs.getString("direccion"),
            rs.getString("codigo_postal"),
            rs.getString("poblacion"),
            rs.getString("notas_acceso"));
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        return new LocalRepairException(mensaje, e);
    }
}
