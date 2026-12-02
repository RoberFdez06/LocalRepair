package com.localrepair.services;

import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.AcreditacionPendienteDTO;
import com.localrepair.enums.EstadoValidacion;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.AcreditacionProfesional;
import com.localrepair.models.AuditoriaAdmin;
import com.localrepair.models.Usuario;
import com.localrepair.repository.AcreditacionDAO;
import com.localrepair.repository.AuditoriaAdminDAO;
import com.localrepair.repository.CategoriaDAO;
import com.localrepair.repository.jdbc.AcreditacionDAOJdbc;
import com.localrepair.repository.jdbc.AuditoriaAdminDAOJdbc;
import com.localrepair.repository.jdbc.CategoriaDAOJdbc;
import com.localrepair.security.Rbac;
import com.localrepair.util.FileManager;
import com.localrepair.util.Validador;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

// Acreditaciones por categoría (RF-23, CU-21, RN-01). El profesional las pide y el administrador las revisa.
public class AcreditacionService {
    private static final Logger LOG = LoggerConfig.getLogger(AcreditacionService.class);
    private static final int MAX_MOTIVO = 200;
    private static final String MSG_YA_REVISADA = "Esta acreditación ya fue revisada.";

    private final AcreditacionDAO acreditacionDAO;
    private final CategoriaDAO categoriaDAO;
    private final AuditoriaAdminDAO auditoriaAdminDAO;
    private final NotificacionService notificacionService;

    public AcreditacionService() {
        this(new AcreditacionDAOJdbc(), new CategoriaDAOJdbc(), new AuditoriaAdminDAOJdbc(),
            new NotificacionService());
    }

    public AcreditacionService(AcreditacionDAO acreditacionDAO, CategoriaDAO categoriaDAO,
                               AuditoriaAdminDAO auditoriaAdminDAO, NotificacionService notificacionService) {
        this.acreditacionDAO = acreditacionDAO;
        this.categoriaDAO = categoriaDAO;
        this.auditoriaAdminDAO = auditoriaAdminDAO;
        this.notificacionService = notificacionService;
    }

    // Si ya hay una RECHAZADA para esa categoría se reenvía; si está PENDIENTE o VALIDADA no se puede repetir.
    public AcreditacionProfesional solicitarAcreditacion(int idCategoria, String numeroLicencia, Path documento) {
        Usuario pro = Rbac.exigirRol(RolUsuario.PROFESIONAL);
        Validador.exigirNoVacio("número de licencia", numeroLicencia);
        if (documento == null) {
            throw new ValidationException("Debes adjuntar el documento de la licencia.");
        }
        categoriaDAO.buscarPorId(idCategoria)
            .orElseThrow(() -> new EntityNotFoundException("La categoría ya no existe."));

        AcreditacionProfesional existente = acreditacionDAO
            .buscarPorProfesionalYCategoria(pro.getIdUsuario(), idCategoria).orElse(null);
        if (existente != null && existente.getEstadoValidacion() != EstadoValidacion.RECHAZADO) {
            throw new ValidationException(existente.getEstadoValidacion() == EstadoValidacion.VALIDADO
                ? "Ya tienes validada la acreditación de esta categoría."
                : "Ya tienes una acreditación pendiente de revisión en esta categoría.");
        }

        String ruta = FileManager.guardar(documento, "licencias");
        AcreditacionProfesional a;
        try {
            if (existente != null) {
                acreditacionDAO.actualizarDocumento(existente.getIdAcreditacion(), numeroLicencia.trim(), ruta);
                a = acreditacionDAO.buscarPorId(existente.getIdAcreditacion()).orElse(existente);
            } else {
                a = new AcreditacionProfesional();
                a.setIdProfesional(pro.getIdUsuario());
                a.setIdCategoria(idCategoria);
                a.setNumeroLicencia(numeroLicencia.trim());
                a.setDocumentoUrl(ruta);
                a.setEstadoValidacion(EstadoValidacion.PENDIENTE);
                acreditacionDAO.insertar(a);
            }
        } catch (RuntimeException e) {
            // Sin registro en la BD el documento copiado quedaría huérfano en uploads/.
            borrarArchivo(ruta);
            throw e;
        }
        LOG.info("Acreditación solicitada: id " + a.getIdAcreditacion() + ", profesional id " + pro.getIdUsuario());
        return a;
    }

    public List<AcreditacionProfesional> misAcreditaciones() {
        Usuario pro = Rbac.exigirRol(RolUsuario.PROFESIONAL);
        return acreditacionDAO.listarPorProfesional(pro.getIdUsuario());
    }

    public List<AcreditacionPendienteDTO> listarPendientes() {
        Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        return acreditacionDAO.listarPendientes();
    }

    public void aprobar(int idAcreditacion, String motivoOpcional) {
        Usuario admin = Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        String motivo = (motivoOpcional == null || motivoOpcional.isBlank()) ? null : motivoOpcional.trim();
        if (motivo != null) {
            exigirMotivoCorto(motivo);
        }
        revisar(idAcreditacion, EstadoValidacion.VALIDADO, motivo, admin, "APROBAR_ACREDITACION",
            "Acreditación aprobada", "Tu acreditación para la categoría %s ha sido aprobada. Ya puedes emitir presupuestos en ella.");
    }

    public void rechazar(int idAcreditacion, String motivo) {
        Usuario admin = Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        Validador.exigirNoVacio("motivo del rechazo", motivo);
        exigirMotivoCorto(motivo.trim());
        revisar(idAcreditacion, EstadoValidacion.RECHAZADO, motivo.trim(), admin, "RECHAZAR_ACREDITACION",
            "Acreditación rechazada", "Tu acreditación para la categoría %s ha sido rechazada. Revisa el motivo y vuelve a enviar la documentación.");
    }

    // CU-21 E-01: el documento no se puede ver. La acreditación sigue PENDIENTE y solo se avisa al
    // profesional con el motivo y se deja constancia en la auditoría administrativa.
    public void pedirReenvio(int idAcreditacion, String motivo) {
        Usuario admin = Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        Validador.exigirNoVacio("motivo de la petición de reenvío", motivo);
        exigirMotivoCorto(motivo.trim());
        AcreditacionProfesional a = acreditacionDAO.buscarPorId(idAcreditacion)
            .orElseThrow(() -> new EntityNotFoundException("La acreditación ya no está disponible."));
        if (a.getEstadoValidacion() != EstadoValidacion.PENDIENTE) {
            throw new ValidationException(MSG_YA_REVISADA);
        }
        String nombreCategoria = categoriaDAO.buscarPorId(a.getIdCategoria())
            .map(c -> c.getNombreCategoria()).orElse("solicitada");

        AuditoriaAdmin auditoria = new AuditoriaAdmin();
        auditoria.setIdAdmin(admin.getIdUsuario());
        auditoria.setIdUsuarioAfectado(a.getIdProfesional());
        auditoria.setAccion("PEDIR_REENVIO_ACREDITACION");
        auditoria.setMotivo(motivo.trim());

        Connection conn = TransaccionUtil.abrir();
        try {
            auditoriaAdminDAO.insertar(auditoria, conn);
            notificacionService.notificar(a.getIdProfesional(), "Vuelve a enviar tu documento",
                "No hemos podido ver el documento de tu acreditación para la categoría " + nombreCategoria
                    + ". Tu solicitud sigue pendiente de revisión. Motivo: " + motivo.trim(), conn);
            TransaccionUtil.commit(conn);
        } catch (LocalRepairException e) {
            TransaccionUtil.rollback(conn);
            throw e;
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(conn);
            LOG.log(Level.SEVERE, "Error al pedir reenvío de la acreditación id " + idAcreditacion + ": "
                + e.getClass().getSimpleName());
            throw new LocalRepairException("No se pudo enviar la petición de reenvío.", e);
        } finally {
            TransaccionUtil.cerrar(conn);
        }
        LOG.info("PEDIR_REENVIO_ACREDITACION: acreditación id " + idAcreditacion + " por admin id "
            + admin.getIdUsuario());
    }

    // Acreditación, auditoría y notificación van en la misma transacción.
    private void revisar(int idAcreditacion, EstadoValidacion nuevoEstado, String motivo, Usuario admin,
                         String accion, String titulo, String plantillaMensaje) {
        AcreditacionProfesional a = acreditacionDAO.buscarPorId(idAcreditacion)
            .orElseThrow(() -> new EntityNotFoundException("La acreditación ya no está disponible."));
        if (a.getEstadoValidacion() != EstadoValidacion.PENDIENTE) {
            throw new ValidationException(MSG_YA_REVISADA);
        }
        String nombreCategoria = categoriaDAO.buscarPorId(a.getIdCategoria())
            .map(c -> c.getNombreCategoria()).orElse("solicitada");

        AuditoriaAdmin auditoria = new AuditoriaAdmin();
        auditoria.setIdAdmin(admin.getIdUsuario());
        auditoria.setIdUsuarioAfectado(a.getIdProfesional());
        auditoria.setAccion(accion);
        // auditoria_admin.motivo es NOT NULL y aprobar admite motivo vacío.
        auditoria.setMotivo(motivo == null ? "Sin motivo indicado" : motivo);

        Connection conn = TransaccionUtil.abrir();
        try {
            // El UPDATE solo cambia la fila si sigue PENDIENTE: si otro administrador la revisó
            // a la vez, no se pisa su decisión.
            if (!acreditacionDAO.actualizarEstado(idAcreditacion, nuevoEstado, motivo, admin.getIdUsuario(), conn)) {
                throw new ValidationException(MSG_YA_REVISADA);
            }
            auditoriaAdminDAO.insertar(auditoria, conn);
            String mensaje = String.format(plantillaMensaje, nombreCategoria)
                + (nuevoEstado == EstadoValidacion.RECHAZADO ? " Motivo: " + motivo : "");
            notificacionService.notificar(a.getIdProfesional(), titulo, mensaje, conn);
            TransaccionUtil.commit(conn);
        } catch (LocalRepairException e) {
            TransaccionUtil.rollback(conn);
            throw e;
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(conn);
            LOG.log(Level.SEVERE, "Error al revisar acreditación id " + idAcreditacion + ": "
                + e.getClass().getSimpleName());
            throw new LocalRepairException("No se pudo guardar la revisión de la acreditación.", e);
        } finally {
            TransaccionUtil.cerrar(conn);
        }
        LOG.info(accion + ": acreditación id " + idAcreditacion + " por admin id " + admin.getIdUsuario());
    }

    // El motivo va a auditoria_admin (255) y dentro de un mensaje de notificación (500).
    private void exigirMotivoCorto(String motivo) {
        if (motivo.length() > MAX_MOTIVO) {
            throw new ValidationException("El motivo es demasiado largo. Máximo " + MAX_MOTIVO + " caracteres.");
        }
    }

    private void borrarArchivo(String ruta) {
        try {
            Files.deleteIfExists(Path.of(ruta));
        } catch (IOException e) {
            LOG.log(Level.WARNING, "No se pudo borrar el documento de una acreditación no guardada");
        }
    }
}
