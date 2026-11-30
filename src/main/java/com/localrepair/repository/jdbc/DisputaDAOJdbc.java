package com.localrepair.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.DetalleDisputaDTO;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.repository.DisputaDAO;

public class DisputaDAOJdbc implements DisputaDAO {

    private static final Logger LOG = LoggerConfig.getLogger(DisputaDAOJdbc.class);

    // El motivo no tiene columna propia: se guarda en auditoria_admin al abrir la disputa.
    private static final String SQL_DETALLE =
        "SELECT s.id_solicitud, s.estado_solicitud, s.descripcion, "
        + "uc.nombre AS cliente_nombre, uc.apellidos AS cliente_apellidos, "
        + "up.nombre AS pro_nombre, up.apellidos AS pro_apellidos, "
        + "p.importe_total, p.comision_plataforma, pg.estado_pago, pg.importe_adelanto, "
        + "(SELECT a.motivo FROM auditoria_admin a WHERE a.accion = 'APERTURA_DISPUTA' "
        + "AND a.motivo LIKE CONCAT('Solicitud ', s.id_solicitud, ': %') "
        + "ORDER BY a.fecha_registro DESC, a.id_auditoria_admin DESC LIMIT 1) AS motivo_disputa "
        + "FROM solicitudes_averia s "
        + "JOIN usuarios uc ON uc.id_usuario = s.id_cliente "
        + "LEFT JOIN presupuestos p ON p.id_solicitud = s.id_solicitud AND p.estado_presupuesto = 'ACEPTADO' "
        + "LEFT JOIN usuarios up ON up.id_usuario = p.id_profesional "
        + "LEFT JOIN pagos pg ON pg.id_presupuesto = p.id_presupuesto "
        + "WHERE s.id_solicitud = ?";

    public DisputaDAOJdbc() {
    }

    @Override
    public Optional<DetalleDisputaDTO> buscarDetalle(int idSolicitud) {
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_DETALLE)) {
            ps.setInt(1, idSolicitud);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            String mensaje = "No se pudo cargar el detalle de la disputa.";
            LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
            throw new LocalRepairException(mensaje, e);
        }
    }

    private DetalleDisputaDTO mapear(ResultSet rs) throws SQLException {
        String nombrePro = rs.getString("pro_nombre");
        String estadoPago = rs.getString("estado_pago");
        return new DetalleDisputaDTO(
            rs.getInt("id_solicitud"),
            EstadoSolicitud.valueOf(rs.getString("estado_solicitud")),
            rs.getString("descripcion"),
            rs.getString("motivo_disputa"),
            rs.getString("cliente_nombre") + " " + rs.getString("cliente_apellidos"),
            nombrePro == null ? null : nombrePro + " " + rs.getString("pro_apellidos"),
            rs.getBigDecimal("importe_total"),
            rs.getBigDecimal("comision_plataforma"),
            estadoPago == null ? null : EstadoPago.valueOf(estadoPago),
            rs.getBigDecimal("importe_adelanto"));
    }
}
