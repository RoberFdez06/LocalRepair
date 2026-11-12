package com.localrepair.repository;

import java.util.List;
import java.util.Optional;

import com.localrepair.dto.AcreditacionPendienteDTO;
import com.localrepair.enums.EstadoValidacion;
import com.localrepair.models.AcreditacionProfesional;

public interface AcreditacionDAO {

    int insertar(AcreditacionProfesional acreditacion);

    Optional<AcreditacionProfesional> buscarPorId(int idAcreditacion);

    // Acreditaciones en estado PENDIENTE con el nombre del profesional y de la categoría.
    List<AcreditacionPendienteDTO> listarPendientes();

    List<AcreditacionProfesional> listarPorProfesional(int idProfesional);

    Optional<AcreditacionProfesional> buscarPorProfesionalYCategoria(int idProfesional, int idCategoria);

    // Guarda estado, motivo, admin revisor y fecha de revisión (NOW()). Solo cambia la fila si sigue
    // PENDIENTE: devuelve false si ya estaba revisada (o no existe).
    boolean actualizarEstado(int idAcreditacion, EstadoValidacion estado, String motivo, int idAdmin);

    // Igual que la anterior pero dentro de la transacción del servicio.
    boolean actualizarEstado(int idAcreditacion, EstadoValidacion estado, String motivo, int idAdmin,
                             java.sql.Connection conn);

    // Reenvío de una acreditación RECHAZADA: nuevo número y documento, vuelve a PENDIENTE y limpia la revisión.
    boolean actualizarDocumento(int idAcreditacion, String numeroLicencia, String documentoUrl);
}
