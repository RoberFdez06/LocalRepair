package com.localrepair.repository;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

import com.localrepair.dto.PresupuestoConProfesionalDTO;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.models.Presupuesto;

public interface PresupuestoDAO {

    // Devuelve el id generado y lo deja también en el objeto.
    int insertar(Presupuesto presupuesto);

    int insertar(Presupuesto presupuesto, Connection conn);

    Optional<Presupuesto> buscarPorId(int idPresupuesto);

    // SELECT ... FOR UPDATE: bloquea la fila hasta el commit o rollback de la conexión.
    Optional<Presupuesto> buscarPorIdParaActualizar(int idPresupuesto, Connection conn);

    List<Presupuesto> listarPorSolicitud(int idSolicitud);

    // Para el comparador (RF-06): cada presupuesto con nombre y puntuación del profesional.
    List<PresupuestoConProfesionalDTO> listarPorSolicitudConProfesional(int idSolicitud);

    // true si el profesional ya tiene un presupuesto EMITIDO para esa solicitud.
    boolean existeActivoDeProfesional(int idSolicitud, int idProfesional);

    // Igual, con la conexión de la transacción del servicio.
    boolean existeActivoDeProfesional(int idSolicitud, int idProfesional, Connection conn);

    // Presupuestos de la solicitud en EMITIDO o ACEPTADO (los que siguen "vivos").
    int contarVigentesPorSolicitud(int idSolicitud, Connection conn);

    List<Presupuesto> listarPorProfesional(int idProfesional);

    Optional<Presupuesto> buscarAceptadoPorSolicitud(int idSolicitud);

    // Igual, con la conexión de la transacción del servicio.
    Optional<Presupuesto> buscarAceptadoPorSolicitud(int idSolicitud, Connection conn);

    boolean actualizarEstado(int idPresupuesto, EstadoPresupuesto estado);

    boolean actualizarEstado(int idPresupuesto, EstadoPresupuesto estado, Connection conn);

    // Pasa a RECHAZADO los presupuestos EMITIDO de la solicitud salvo el aceptado. Devuelve cuántos cambió.
    int rechazarOtros(int idSolicitud, int idAceptado, Connection conn);

    // Pasa a CADUCADO los EMITIDO con fecha_caducidad anterior a NOW(). Devuelve cuántos cambió.
    int marcarCaducados();
}
