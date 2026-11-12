package com.localrepair.repository;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

import com.localrepair.enums.EstadoCuenta;
import com.localrepair.models.Profesional;

public interface ProfesionalDAO {

    // El usuario ya debe existir: usa su idUsuario como id_profesional.
    void insertar(Profesional profesional);

    void insertar(Profesional profesional, Connection conn);

    // Devuelve el profesional con los datos de usuario incluidos.
    Optional<Profesional> buscarPorId(int idProfesional);

    // Actualiza tarifa base, radio y código postal.
    boolean actualizar(Profesional profesional);

    // estado null = todos.
    List<Profesional> listar(EstadoCuenta estado);

    // Profesionales ACTIVOS con acreditación VALIDADO en la categoría (para el matching).
    List<Profesional> listarActivosAcreditadosEnCategoria(int idCategoria);

    boolean actualizarEstadoCuenta(int idProfesional, EstadoCuenta estado);

    boolean actualizarEstadoCuenta(int idProfesional, EstadoCuenta estado, Connection conn);

    // RN-04: pasa a CONGELADO_REVISION solo si la cuenta sigue ACTIVO (UPDATE condicionado).
    // Devuelve las filas cambiadas: 0 si otro proceso ya la había congelado o el estado era otro.
    int congelarSiActiva(int idProfesional, Connection conn);

    // Resta 1 al contador sin bajar de 0 (cancelación que el administrador da por justificada).
    boolean decrementarCancelaciones(int idProfesional, Connection conn);

    boolean incrementarCancelaciones(int idProfesional);

    boolean incrementarCancelaciones(int idProfesional, Connection conn);

    boolean reiniciarCancelaciones(int idProfesional);

    boolean reiniciarCancelaciones(int idProfesional, Connection conn);

    boolean actualizarPuntuacionMedia(int idProfesional, BigDecimal puntuacion);

    boolean actualizarPuntuacionMedia(int idProfesional, BigDecimal puntuacion, Connection conn);

    // Solo mira si existe una acreditación VALIDADO. Si la categoría exige licencia lo decide el servicio.
    boolean estaAcreditadoEnCategoria(int idProfesional, int idCategoria);
}
