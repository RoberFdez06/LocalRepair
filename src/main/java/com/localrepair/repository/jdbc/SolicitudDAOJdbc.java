package com.localrepair.repository.jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.FiltroMarketplaceDTO;
import com.localrepair.dto.HistorialViviendaDTO;
import com.localrepair.dto.ResumenMarketplaceDTO;
import com.localrepair.dto.TrabajoProfesionalDTO;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.NivelUrgencia;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.repository.SolicitudDAO;

public class SolicitudDAOJdbc implements SolicitudDAO {

    private static final Logger LOG = LoggerConfig.getLogger(SolicitudDAOJdbc.class);

    private static final String COLUMNAS =
        "s.id_solicitud, s.id_cliente, s.id_vivienda, s.id_categoria, s.titulo, s.descripcion, s.urgencia, "
        + "s.estado_solicitud, s.fecha_creacion, s.fecha_actualizacion";

    public SolicitudDAOJdbc() {
    }

    @Override
    public int insertar(SolicitudAveria solicitud) {
        try (Connection conn = Database.getConnection()) {
            return insertar(solicitud, conn);
        } catch (SQLException e) {
            throw error("No se pudo guardar la solicitud.", e);
        }
    }

    @Override
    public int insertar(SolicitudAveria solicitud, Connection conn) {
        String sql = "INSERT INTO solicitudes_averia (id_cliente, id_vivienda, id_categoria, titulo, descripcion, "
            + "urgencia, estado_solicitud) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, solicitud.getIdCliente());
            ps.setInt(2, solicitud.getIdVivienda());
            ps.setInt(3, solicitud.getIdCategoria());
            ps.setString(4, solicitud.getTitulo());
            ps.setString(5, solicitud.getDescripcion());
            ps.setString(6, solicitud.getUrgencia().name());
            ps.setString(7, solicitud.getEstado().name());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                solicitud.setIdSolicitud(claves.getInt(1));
                return solicitud.getIdSolicitud();
            }
        } catch (SQLException e) {
            throw error("No se pudo guardar la solicitud.", e);
        }
    }

    @Override
    public Optional<SolicitudAveria> buscarPorId(int idSolicitud) {
        String sql = "SELECT " + COLUMNAS + " FROM solicitudes_averia s WHERE s.id_solicitud = ?";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSolicitud);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo buscar la solicitud.", e);
        }
    }

    @Override
    public Optional<SolicitudAveria> buscarPorIdParaActualizar(int idSolicitud, Connection conn) {
        String sql = "SELECT " + COLUMNAS + " FROM solicitudes_averia s WHERE s.id_solicitud = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idSolicitud);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapear(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw error("No se pudo bloquear la solicitud.", e);
        }
    }

    @Override
    public List<SolicitudAveria> listarPorCliente(int idCliente) {
        String sql = "SELECT " + COLUMNAS + " FROM solicitudes_averia s WHERE s.id_cliente = ? "
            + "ORDER BY s.fecha_creacion DESC";
        List<SolicitudAveria> solicitudes = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idCliente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    solicitudes.add(mapear(rs));
                }
            }
            return solicitudes;
        } catch (SQLException e) {
            throw error("No se pudo listar las solicitudes.", e);
        }
    }

    @Override
    public List<SolicitudAveria> listarPorEstado(EstadoSolicitud estado) {
        String sql = "SELECT " + COLUMNAS + " FROM solicitudes_averia s WHERE s.estado_solicitud = ? "
            + "ORDER BY COALESCE(s.fecha_actualizacion, s.fecha_creacion) DESC";
        List<SolicitudAveria> solicitudes = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, estado.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    solicitudes.add(mapear(rs));
                }
            }
            return solicitudes;
        } catch (SQLException e) {
            throw error("No se pudo listar las solicitudes por estado.", e);
        }
    }

    @Override
    public List<ResumenMarketplaceDTO> listarAbiertasParaProfesional(FiltroMarketplaceDTO filtro) {
        return listarMarketplace(filtro, null);
    }

    @Override
    public List<ResumenMarketplaceDTO> listarAbiertasParaProfesional(FiltroMarketplaceDTO filtro, int idProfesional) {
        return listarMarketplace(filtro, idProfesional);
    }

    // idProfesional null = no se calcula la acreditación (todas las filas salen con acreditado = true).
    private List<ResumenMarketplaceDTO> listarMarketplace(FiltroMarketplaceDTO filtro, Integer idProfesional) {
        // Un solo JOIN con categoría y vivienda. Los filtros que no son null se añaden al WHERE.
        List<Object> parametros = new ArrayList<>();
        String columnaAcreditado = "TRUE AS acreditado ";
        if (idProfesional != null) {
            columnaAcreditado = "(c.requiere_licencia = FALSE OR EXISTS (SELECT 1 FROM acreditaciones_profesional a "
                + "WHERE a.id_profesional = ? AND a.id_categoria = s.id_categoria "
                + "AND a.estado_validacion = 'VALIDADO')) AS acreditado ";
            parametros.add(idProfesional);
        }
        StringBuilder sql = new StringBuilder(
            "SELECT s.id_solicitud, s.titulo, c.nombre_categoria, s.urgencia, v.poblacion, s.fecha_creacion, "
            + columnaAcreditado
            + "FROM solicitudes_averia s "
            + "JOIN categorias_servicio c ON c.id_categoria = s.id_categoria "
            + "JOIN viviendas v ON v.id_vivienda = s.id_vivienda "
            + "WHERE s.estado_solicitud IN ('SOLICITUD_ABIERTA', 'PRESUPUESTADA') ");
        if (filtro != null) {
            if (filtro.idCategoria() != null) {
                sql.append("AND s.id_categoria = ? ");
                parametros.add(filtro.idCategoria());
            }
            if (filtro.urgencia() != null) {
                sql.append("AND s.urgencia = ? ");
                parametros.add(filtro.urgencia().name());
            }
            if (filtro.codigoPostal() != null && !filtro.codigoPostal().isBlank()) {
                sql.append("AND v.codigo_postal LIKE ? ");
                parametros.add(filtro.codigoPostal().trim() + "%");
            }
            if (filtro.textoLibre() != null && !filtro.textoLibre().isBlank()) {
                sql.append("AND (s.titulo LIKE ? OR s.descripcion LIKE ?) ");
                String patron = "%" + filtro.textoLibre().trim() + "%";
                parametros.add(patron);
                parametros.add(patron);
            }
        }
        sql.append("ORDER BY s.urgencia DESC, s.fecha_creacion DESC LIMIT 200");

        List<ResumenMarketplaceDTO> resultado = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < parametros.size(); i++) {
                ps.setObject(i + 1, parametros.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultado.add(new ResumenMarketplaceDTO(rs.getInt("id_solicitud"), rs.getString("titulo"),
                        rs.getString("nombre_categoria"), NivelUrgencia.valueOf(rs.getString("urgencia")),
                        rs.getString("poblacion"), JdbcUtils.getLocalDateTime(rs, "fecha_creacion"),
                        rs.getBoolean("acreditado")));
                }
            }
            return resultado;
        } catch (SQLException e) {
            throw error("No se pudo cargar el marketplace.", e);
        }
    }

    @Override
    public List<SolicitudAveria> listarPresupuestadasSinPresupuestoVigente() {
        String sql = "SELECT " + COLUMNAS + " FROM solicitudes_averia s "
            + "WHERE s.estado_solicitud = 'PRESUPUESTADA' AND NOT EXISTS (SELECT 1 FROM presupuestos p "
            + "WHERE p.id_solicitud = s.id_solicitud AND p.estado_presupuesto IN ('EMITIDO', 'ACEPTADO'))";
        List<SolicitudAveria> solicitudes = new ArrayList<>();
        try (Connection conn = Database.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                solicitudes.add(mapear(rs));
            }
            return solicitudes;
        } catch (SQLException e) {
            throw error("No se pudo listar las solicitudes sin presupuestos vigentes.", e);
        }
    }

    @Override
    public List<SolicitudAveria> listarFinalizadasAntesDe(LocalDateTime limite) {
        String sql = "SELECT " + COLUMNAS + " FROM solicitudes_averia s WHERE s.estado_solicitud = 'FINALIZADO' "
            + "AND COALESCE(s.fecha_actualizacion, s.fecha_creacion) < ?";
        List<SolicitudAveria> solicitudes = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            JdbcUtils.setNullableTimestamp(ps, 1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    solicitudes.add(mapear(rs));
                }
            }
            return solicitudes;
        } catch (SQLException e) {
            throw error("No se pudo listar las obras finalizadas.", e);
        }
    }

    @Override
    public List<SolicitudAveria> listarPorEstadoYProfesional(int idProfesional, List<EstadoSolicitud> estados) {
        List<EstadoSolicitud> lista = (estados == null || estados.isEmpty())
            ? List.of(EstadoSolicitud.CITA_CONFIRMADA, EstadoSolicitud.EN_CAMINO, EstadoSolicitud.EN_PROCESO,
                EstadoSolicitud.PENDIENTE_REPUESTO, EstadoSolicitud.FINALIZADO)
            : estados;
        // Un "?" por cada estado de la lista.
        StringBuilder marcas = new StringBuilder();
        for (int i = 0; i < lista.size(); i++) {
            marcas.append(i == 0 ? "?" : ", ?");
        }
        String sql = "SELECT " + COLUMNAS + " FROM solicitudes_averia s "
            + "JOIN presupuestos p ON p.id_solicitud = s.id_solicitud "
            + "AND p.estado_presupuesto = 'ACEPTADO' AND p.id_profesional = ? "
            + "WHERE s.estado_solicitud IN (" + marcas + ") ORDER BY s.fecha_creacion DESC";
        List<SolicitudAveria> solicitudes = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idProfesional);
            for (int i = 0; i < lista.size(); i++) {
                ps.setString(i + 2, lista.get(i).name());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    solicitudes.add(mapear(rs));
                }
            }
            return solicitudes;
        } catch (SQLException e) {
            throw error("No se pudo listar las obras del profesional.", e);
        }
    }

    @Override
    public List<TrabajoProfesionalDTO> listarTrabajosDeProfesionales(List<Integer> idsProfesional) {
        List<TrabajoProfesionalDTO> trabajos = new ArrayList<>();
        if (idsProfesional == null || idsProfesional.isEmpty()) {
            return trabajos;
        }
        // Un "?" por cada profesional; los valores van siempre como parámetros.
        StringBuilder marcas = new StringBuilder();
        for (int i = 0; i < idsProfesional.size(); i++) {
            marcas.append(i == 0 ? "?" : ", ?");
        }
        String sql = "SELECT p.id_profesional, s.id_solicitud, s.estado_solicitud, "
            + "EXISTS (SELECT 1 FROM cancelaciones c WHERE c.id_solicitud = s.id_solicitud "
            + "AND c.rol_cancela = 'CLIENTE') AS cancelada_por_cliente, "
            + "EXISTS (SELECT 1 FROM cancelaciones c WHERE c.id_solicitud = s.id_solicitud "
            + "AND c.rol_cancela = 'PROFESIONAL' AND c.id_usuario = p.id_profesional "
            + "AND c.justificada = FALSE) AS cancelacion_pro_injustificada "
            + "FROM solicitudes_averia s "
            + "JOIN presupuestos p ON p.id_solicitud = s.id_solicitud AND p.estado_presupuesto = 'ACEPTADO' "
            + "WHERE p.id_profesional IN (" + marcas + ")";
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < idsProfesional.size(); i++) {
                ps.setInt(i + 1, idsProfesional.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    trabajos.add(new TrabajoProfesionalDTO(rs.getInt("id_profesional"), rs.getInt("id_solicitud"),
                        EstadoSolicitud.valueOf(rs.getString("estado_solicitud")),
                        rs.getBoolean("cancelada_por_cliente"), rs.getBoolean("cancelacion_pro_injustificada")));
                }
            }
            return trabajos;
        } catch (SQLException e) {
            throw error("No se pudo cargar el historial de los profesionales.", e);
        }
    }

    @Override
    public boolean actualizarEstado(int idSolicitud, EstadoSolicitud estado) {
        try (Connection conn = Database.getConnection()) {
            return actualizarEstado(idSolicitud, estado, conn);
        } catch (SQLException e) {
            throw error("No se pudo cambiar el estado de la solicitud.", e);
        }
    }

    @Override
    public boolean actualizarEstado(int idSolicitud, EstadoSolicitud estado, Connection conn) {
        String sql = "UPDATE solicitudes_averia SET estado_solicitud = ?, fecha_actualizacion = NOW() "
            + "WHERE id_solicitud = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, estado.name());
            ps.setInt(2, idSolicitud);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw error("No se pudo cambiar el estado de la solicitud.", e);
        }
    }

    @Override
    public List<HistorialViviendaDTO> historialPorVivienda(int idVivienda) {
        String sql = "SELECT " + COLUMNAS + ", CONCAT(u.nombre, ' ', u.apellidos) AS nombre_profesional, "
            + "p.importe_total, p.coste_materiales, p.descripcion AS descripcion_presupuesto "
            + "FROM solicitudes_averia s "
            + "JOIN presupuestos p ON p.id_solicitud = s.id_solicitud AND p.estado_presupuesto = 'ACEPTADO' "
            + "JOIN usuarios u ON u.id_usuario = p.id_profesional "
            + "WHERE s.id_vivienda = ? AND s.estado_solicitud IN ('FINALIZADO', 'PAGADO') "
            + "ORDER BY COALESCE(s.fecha_actualizacion, s.fecha_creacion) DESC";
        List<HistorialViviendaDTO> historial = new ArrayList<>();
        try (Connection conn = Database.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idVivienda);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    historial.add(new HistorialViviendaDTO(mapear(rs), rs.getString("nombre_profesional"),
                        JdbcUtils.getBigDecimal(rs, "importe_total"), JdbcUtils.getBigDecimal(rs, "coste_materiales"),
                        rs.getString("descripcion_presupuesto")));
                }
            }
            return historial;
        } catch (SQLException e) {
            throw error("No se pudo cargar el libro técnico.", e);
        }
    }

    private SolicitudAveria mapear(ResultSet rs) throws SQLException {
        SolicitudAveria s = new SolicitudAveria();
        s.setIdSolicitud(rs.getInt("id_solicitud"));
        s.setIdCliente(rs.getInt("id_cliente"));
        s.setIdVivienda(rs.getInt("id_vivienda"));
        s.setIdCategoria(rs.getInt("id_categoria"));
        s.setTitulo(rs.getString("titulo"));
        s.setDescripcion(rs.getString("descripcion"));
        s.setUrgencia(NivelUrgencia.valueOf(rs.getString("urgencia")));
        s.setEstado(EstadoSolicitud.valueOf(rs.getString("estado_solicitud")));
        s.setFechaCreacion(JdbcUtils.getLocalDateTime(rs, "fecha_creacion"));
        s.setFechaActualizacion(JdbcUtils.getLocalDateTime(rs, "fecha_actualizacion"));
        return s;
    }

    private LocalRepairException error(String mensaje, SQLException e) {
        LOG.log(Level.SEVERE, mensaje + " SQLState=" + e.getSQLState() + " codigo=" + e.getErrorCode());
        if (e.getErrorCode() == 1062) {
            return new DuplicateKeyException("Ya existe una solicitud con esos datos.", e);
        }
        return new LocalRepairException(mensaje, e);
    }
}
