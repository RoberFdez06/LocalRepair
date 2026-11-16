package com.localrepair.repository;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.localrepair.enums.EstadoCita;
import com.localrepair.models.Cita;

public interface CitaDAO {

    // SELECT ... FOR UPDATE sobre las citas del profesional ese día (RN-02). Hay que llamarlo dentro de una
    // transacción abierta por el servicio. Ignora las CANCELADA. Solapa si inicio < hora_fin AND fin > hora_inicio.
    boolean existeSolapamiento(int idProfesional, LocalDate fecha, LocalTime inicio, LocalTime fin, Connection conn);

    // Igual pero ignorando una cita (para reprogramar sin chocar consigo misma).
    boolean existeSolapamientoExcluyendo(int idProfesional, LocalDate fecha, LocalTime inicio, LocalTime fin,
                                         int idCitaExcluida, Connection conn);

    // Inserta la cita con la conexión de la transacción. Devuelve el id generado y lo deja en el objeto.
    int guardarConTransaccion(Cita cita, Connection conn);

    Optional<Cita> buscarPorId(int idCita);

    Optional<Cita> buscarPorPresupuesto(int idPresupuesto);

    Optional<Cita> buscarPorPresupuesto(int idPresupuesto, Connection conn);

    // Citas no canceladas del profesional en un día, ordenadas por hora.
    List<Cita> listarPorProfesional(int idProfesional, LocalDate fecha);

    // Citas no canceladas del profesional entre dos fechas (ambas incluidas).
    List<Cita> listarPorProfesionalEntre(int idProfesional, LocalDate desde, LocalDate hasta);

    // Cuenta en una sola consulta las citas no canceladas de varios profesionales entre dos fechas.
    // Devuelve id_profesional -> número de citas; los que no tienen citas no aparecen en el mapa.
    // La versión por defecto recorre los profesionales uno a uno; CitaDAOJdbc la sustituye por una sola consulta.
    default Map<Integer, Integer> contarCitasPorProfesionalEntre(List<Integer> idsProfesional, LocalDate desde,
                                                                 LocalDate hasta) {
        Map<Integer, Integer> conteo = new HashMap<>();
        for (Integer id : idsProfesional) {
            int total = listarPorProfesionalEntre(id, desde, hasta).size();
            if (total > 0) {
                conteo.put(id, total);
            }
        }
        return conteo;
    }

    List<Cita> listarPorCliente(int idCliente);

    boolean actualizarEstado(int idCita, EstadoCita estado);

    boolean actualizarEstado(int idCita, EstadoCita estado, Connection conn);

    // Reprogramar: cambia fecha y horas.
    boolean actualizarFechaHora(int idCita, LocalDate fecha, LocalTime inicio, LocalTime fin, Connection conn);
}
