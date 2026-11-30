package com.localrepair.repository;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.localrepair.dto.FiltroMarketplaceDTO;
import com.localrepair.dto.HistorialViviendaDTO;
import com.localrepair.dto.ResumenMarketplaceDTO;
import com.localrepair.dto.TrabajoProfesionalDTO;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.models.SolicitudAveria;

public interface SolicitudDAO {

    // Devuelve el id generado y lo deja también en el objeto.
    int insertar(SolicitudAveria solicitud);

    // Igual, con la conexión de la transacción del servicio (no hace commit ni cierra).
    int insertar(SolicitudAveria solicitud, Connection conn);

    Optional<SolicitudAveria> buscarPorId(int idSolicitud);

    // Solicitudes en un estado concreto, más recientes primero (por ejemplo, disputas abiertas).
    List<SolicitudAveria> listarPorEstado(EstadoSolicitud estado);

    // Igual que buscarPorId pero bloquea la fila (SELECT ... FOR UPDATE) dentro de la transacción.
    Optional<SolicitudAveria> buscarPorIdParaActualizar(int idSolicitud, Connection conn);

    List<SolicitudAveria> listarPorCliente(int idCliente);

    // Marketplace: SOLICITUD_ABIERTA y PRESUPUESTADA, con los filtros que no sean null. Máximo 200.
    List<ResumenMarketplaceDTO> listarAbiertasParaProfesional(FiltroMarketplaceDTO filtro);

    // Igual, marcando en cada fila si ese profesional está acreditado (VALIDADO) en la categoría
    // o si la categoría no exige licencia.
    List<ResumenMarketplaceDTO> listarAbiertasParaProfesional(FiltroMarketplaceDTO filtro, int idProfesional);

    // RN-05: solicitudes PRESUPUESTADA que ya no tienen ningún presupuesto EMITIDO ni ACEPTADO.
    List<SolicitudAveria> listarPresupuestadasSinPresupuestoVigente();

    // Obras FINALIZADO cuyo último cambio de estado es anterior a la fecha (liberación automática del pago).
    List<SolicitudAveria> listarFinalizadasAntesDe(LocalDateTime limite);

    // Obras del profesional (las que tienen un presupuesto ACEPTADO suyo) en los estados indicados.
    // Si estados es null o vacío usa CITA_CONFIRMADA, EN_CAMINO, EN_PROCESO, PENDIENTE_REPUESTO y FINALIZADO.
    List<SolicitudAveria> listarPorEstadoYProfesional(int idProfesional, List<EstadoSolicitud> estados);

    // Matching: todas las solicitudes con presupuesto ACEPTADO de esos profesionales, en cualquier estado,
    // marcando si hay una cancelación del cliente y si hay una cancelación injustificada del profesional.
    List<TrabajoProfesionalDTO> listarTrabajosDeProfesionales(List<Integer> idsProfesional);

    // Cambia el estado y pone fecha_actualizacion = NOW().
    boolean actualizarEstado(int idSolicitud, EstadoSolicitud estado);

    boolean actualizarEstado(int idSolicitud, EstadoSolicitud estado, Connection conn);

    // Libro técnico: solicitudes FINALIZADO o PAGADO de la vivienda, más recientes primero.
    List<HistorialViviendaDTO> historialPorVivienda(int idVivienda);
}
