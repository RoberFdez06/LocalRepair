package com.localrepair.services;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.InvalidStateTransitionException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.AuditoriaAdmin;
import com.localrepair.models.Cancelacion;
import com.localrepair.models.Profesional;
import com.localrepair.models.Usuario;
import com.localrepair.models.Valoracion;
import com.localrepair.repository.AuditoriaAdminDAO;
import com.localrepair.repository.CancelacionDAO;
import com.localrepair.repository.PresupuestoDAO;
import com.localrepair.repository.ProfesionalDAO;
import com.localrepair.repository.UsuarioDAO;
import com.localrepair.repository.ValoracionDAO;
import com.localrepair.repository.jdbc.AuditoriaAdminDAOJdbc;
import com.localrepair.repository.jdbc.CancelacionDAOJdbc;
import com.localrepair.repository.jdbc.PresupuestoDAOJdbc;
import com.localrepair.repository.jdbc.ProfesionalDAOJdbc;
import com.localrepair.repository.jdbc.UsuarioDAOJdbc;
import com.localrepair.repository.jdbc.ValoracionDAOJdbc;
import com.localrepair.security.Rbac;
import com.localrepair.util.Validador;

// Congelación preventiva por penalización (RN-04, RF-25, CU-23) y gestión de cuentas de profesionales (RF-28).
// También arranca la tarea programada del sistema (RN-04, RN-05 y liberación automática de pagos).
public class PenalizacionService {

    private static final Logger LOG = LoggerConfig.getLogger(PenalizacionService.class);

    static final String ACCION_CONGELACION_AUTOMATICA = "CONGELACION_AUTOMATICA";
    static final String ACCION_CONGELACION_MANUAL = "CONGELACION_MANUAL";
    static final String ACCION_REACTIVACION = "REACTIVACION";
    static final String ACCION_BLOQUEO = "BLOQUEO";
    static final String ACCION_REVISION_CANCELACION = "REVISION_CANCELACION";

    private static final int VALORACIONES_SEGUIDAS = 3;
    private static final double PUNTUACION_MINIMA = 2.0;
    private static final int CANCELACIONES_MAXIMAS = 2;
    private static final int DIAS_CANCELACIONES = 7;
    private static final int MAX_MOTIVO = 255;
    private static final int MAX_CANCELACIONES_LISTADAS = 50;
    private static final long MINUTOS_TAREA = 15;

    private final ProfesionalDAO profesionalDAO;
    private final ValoracionDAO valoracionDAO;
    private final CancelacionDAO cancelacionDAO;
    private final AuditoriaAdminDAO auditoriaAdminDAO;
    private final UsuarioDAO usuarioDAO;
    private final NotificacionService notificacionService;
    private final PagoService pagoService;
    private final PresupuestoService presupuestoService;

    private ScheduledExecutorService tarea;

    public PenalizacionService() {
        this(new ProfesionalDAOJdbc(), new ValoracionDAOJdbc(), new CancelacionDAOJdbc(), new AuditoriaAdminDAOJdbc(),
            new UsuarioDAOJdbc(), new PresupuestoDAOJdbc(), new NotificacionService());
    }

    public PenalizacionService(ProfesionalDAO profesionalDAO, ValoracionDAO valoracionDAO,
                               CancelacionDAO cancelacionDAO, AuditoriaAdminDAO auditoriaAdminDAO,
                               UsuarioDAO usuarioDAO, PresupuestoDAO presupuestoDAO,
                               NotificacionService notificacionService) {
        this(profesionalDAO, valoracionDAO, cancelacionDAO, auditoriaAdminDAO, usuarioDAO, presupuestoDAO,
            notificacionService, new PagoService(), new PresupuestoService());
    }

    // PagoService y PresupuestoService los usa la tarea programada (liberación de pagos y RN-05).
    // presupuestoDAO ya no se usa aquí (RN-05 está en PresupuestoService); se mantiene para no cambiar la firma.
    public PenalizacionService(ProfesionalDAO profesionalDAO, ValoracionDAO valoracionDAO,
                               CancelacionDAO cancelacionDAO, AuditoriaAdminDAO auditoriaAdminDAO,
                               UsuarioDAO usuarioDAO, PresupuestoDAO presupuestoDAO,
                               NotificacionService notificacionService, PagoService pagoService,
                               PresupuestoService presupuestoService) {
        this.profesionalDAO = profesionalDAO;
        this.valoracionDAO = valoracionDAO;
        this.cancelacionDAO = cancelacionDAO;
        this.auditoriaAdminDAO = auditoriaAdminDAO;
        this.usuarioDAO = usuarioDAO;
        this.notificacionService = notificacionService;
        this.pagoService = pagoService;
        this.presupuestoService = presupuestoService;
    }

    // Uso interno (package-private, sin Rbac): lo llaman ValoracionService, CancelacionService,
    // revisarCancelacion y la tarea programada.
    // RN-04: 3 valoraciones seguidas por debajo de 2.0 o 2 cancelaciones injustificadas en 7 días.
    // Solo cuenta lo ocurrido después de la última reactivación, para no volver a congelar por lo mismo.
    // Devuelve true si la cuenta queda congelada por esta llamada.
    boolean evaluarPenalizacionAutomatica(int idProfesional) {
        Optional<Profesional> encontrado = profesionalDAO.buscarPorId(idProfesional);
        if (encontrado.isEmpty() || encontrado.get().getEstadoCuenta() != EstadoCuenta.ACTIVO) {
            return false;
        }
        LocalDateTime reactivacion = auditoriaAdminDAO.ultimaFechaAccion(idProfesional, ACCION_REACTIVACION)
            .orElse(null);
        String causa = null;
        if (tieneValoracionesBajasSeguidas(idProfesional, reactivacion)) {
            causa = "3 valoraciones consecutivas inferiores a 2.0 estrellas";
        } else if (tieneCancelacionesExcesivas(idProfesional, reactivacion)) {
            causa = "2 cancelaciones injustificadas en 7 días";
        }
        if (causa == null) {
            return false;
        }
        return congelarAutomaticamente(idProfesional, causa);
    }

    // FA-01 del CU-23: el administrador revisa el expediente y reactiva la cuenta.
    public void reactivar(int idProfesional, String motivo) {
        Usuario admin = Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        Validador.exigirTexto("motivo", motivo, MAX_MOTIVO);
        Profesional pro = buscar(idProfesional);
        if (pro.getEstadoCuenta() == EstadoCuenta.ACTIVO) {
            throw new InvalidStateTransitionException("La cuenta ya está activa.");
        }
        cambiarEstadoPorAdmin(admin, idProfesional, EstadoCuenta.ACTIVO, ACCION_REACTIVACION, motivo,
            "Tu cuenta ha sido reactivada.", true);
    }

    public void congelar(int idProfesional, String motivo) {
        Usuario admin = Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        Validador.exigirTexto("motivo", motivo, MAX_MOTIVO);
        Profesional pro = buscar(idProfesional);
        if (pro.getEstadoCuenta() != EstadoCuenta.ACTIVO) {
            throw new InvalidStateTransitionException("Solo se puede congelar una cuenta activa.");
        }
        cambiarEstadoPorAdmin(admin, idProfesional, EstadoCuenta.CONGELADO_REVISION, ACCION_CONGELACION_MANUAL,
            motivo, "Tu cuenta ha sido congelada para revisión.", false);
    }

    // FA-02 del CU-23: bloqueo definitivo por mala praxis grave.
    public void bloquear(int idProfesional, String motivo) {
        Usuario admin = Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        Validador.exigirTexto("motivo", motivo, MAX_MOTIVO);
        Profesional pro = buscar(idProfesional);
        if (pro.getEstadoCuenta() == EstadoCuenta.BLOQUEADO) {
            throw new InvalidStateTransitionException("La cuenta ya está bloqueada.");
        }
        cambiarEstadoPorAdmin(admin, idProfesional, EstadoCuenta.BLOQUEADO, ACCION_BLOQUEO, motivo,
            "Tu cuenta ha sido bloqueada.", false);
    }

    // filtro null = todas.
    public List<Profesional> listarCuentasProfesionales(EstadoCuenta filtro) {
        Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        return profesionalDAO.listar(filtro);
    }

    // Expedientes de revisión y acciones administrativas, más recientes primero.
    public List<AuditoriaAdmin> listarExpedientes(int limite) {
        Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        return auditoriaAdminDAO.listar(limite <= 0 ? 100 : limite);
    }

    // Para el expediente: cancelaciones del profesional (las 50 más recientes).
    public List<Cancelacion> listarCancelacionesDeProfesional(int idProfesional) {
        Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        return cancelacionDAO.listarPorProfesional(idProfesional, MAX_CANCELACIONES_LISTADAS);
    }

    // RF-18 (decisión de Roberto): el administrador revisa si una cancelación del profesional fue justificada.
    // Si la cancelación es de los últimos 7 días se ajusta también el contador cancelaciones_semana.
    // Si pasa a injustificada se vuelve a evaluar RN-04 tras el commit. Si pasa a justificada no se
    // reactiva la cuenta sola: si estaba congelada, el administrador la reactiva con reactivar().
    public void revisarCancelacion(int idCancelacion, boolean justificada, String motivo) {
        Usuario admin = Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        Validador.exigirTexto("motivo", motivo, MAX_MOTIVO);
        Cancelacion cancelacion = cancelacionDAO.buscarPorId(idCancelacion)
            .orElseThrow(() -> new EntityNotFoundException("La cancelación ya no está disponible."));
        if (cancelacion.getRolCancela() != RolUsuario.PROFESIONAL) {
            throw new ValidationException("Solo se revisan las cancelaciones hechas por un profesional.");
        }
        String nuevoTexto = justificada ? "justificada" : "injustificada";
        if (cancelacion.isJustificada() == justificada) {
            throw new ValidationException("La cancelación ya está marcada como " + nuevoTexto + ".");
        }
        int idProfesional = cancelacion.getIdUsuario();
        boolean enLaSemana = cancelacion.getFechaCancelacion() != null
            && cancelacion.getFechaCancelacion().isAfter(LocalDateTime.now().minusDays(DIAS_CANCELACIONES));

        Connection c = TransaccionUtil.abrir();
        try {
            cancelacionDAO.actualizarJustificada(idCancelacion, justificada, c);
            if (enLaSemana) {
                if (justificada) {
                    profesionalDAO.decrementarCancelaciones(idProfesional, c);
                } else {
                    profesionalDAO.incrementarCancelaciones(idProfesional, c);
                }
            }
            auditoriaAdminDAO.insertar(auditoria(admin.getIdUsuario(), idProfesional, ACCION_REVISION_CANCELACION,
                "Cancelación " + idCancelacion + " pasa a " + nuevoTexto + ": " + motivo.trim()), c);
            notificacionService.notificar(idProfesional, "Revisión de una cancelación",
                "El administrador ha marcado como " + nuevoTexto + " tu cancelación de la solicitud "
                    + cancelacion.getIdSolicitud() + ". Motivo: " + motivo.trim(), c);
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
        LOG.info("Admin id " + admin.getIdUsuario() + ": cancelación id " + idCancelacion + " pasa a " + nuevoTexto);
        if (!justificada) {
            try {
                evaluarPenalizacionAutomatica(idProfesional);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "No se pudo evaluar RN-04 para el profesional id " + idProfesional);
            }
        }
    }

    // Uso interno: la arranca App al iniciar la aplicación (sin sesión, por eso no exige rol).
    // Si ya está en marcha no hace nada. Cada 15 min evalúa RN-04, caduca presupuestos (RN-05) y
    // libera los pagos de obras terminadas hace más de PagoService.DIAS_LIBERACION_AUTOMATICA días.
    public synchronized void iniciarTareaProgramada() {
        if (tarea != null) {
            return;
        }
        tarea = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread hilo = new Thread(r, "tarea-penalizaciones");
            hilo.setDaemon(true);
            return hilo;
        });
        tarea.scheduleAtFixedRate(this::ejecutarRevisionPeriodica, 1, MINUTOS_TAREA, TimeUnit.MINUTES);
        LOG.info("Tarea programada de penalizaciones iniciada");
    }

    // Si no está en marcha no hace nada.
    public synchronized void detenerTareaProgramada() {
        if (tarea != null) {
            tarea.shutdownNow();
            tarea = null;
            LOG.info("Tarea programada de penalizaciones detenida");
        }
    }

    // Cada bloque va por separado: si uno falla, los demás se ejecutan igual.
    // Una excepción no capturada cancelaría las siguientes ejecuciones.
    private void ejecutarRevisionPeriodica() {
        try {
            for (Profesional pro : profesionalDAO.listar(EstadoCuenta.ACTIVO)) {
                evaluarPenalizacionAutomatica(pro.getIdUsuario());
            }
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Fallo al revisar RN-04: " + e.getMessage());
        }
        try {
            int caducados = presupuestoService.caducarVencidos();
            if (caducados > 0) {
                LOG.info("Presupuestos caducados: " + caducados);
            }
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Fallo al caducar presupuestos: " + e.getMessage());
        }
        try {
            int liberados = pagoService.liberarPagosVencidos();
            if (liberados > 0) {
                LOG.info("Pagos liberados automáticamente: " + liberados);
            }
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Fallo al liberar pagos: " + e.getMessage());
        }
    }

    private boolean tieneValoracionesBajasSeguidas(int idProfesional, LocalDateTime desde) {
        List<Valoracion> ultimas = valoracionDAO.ultimasDelProfesional(idProfesional, VALORACIONES_SEGUIDAS);
        if (ultimas.size() < VALORACIONES_SEGUIDAS) {
            return false;
        }
        for (Valoracion v : ultimas) {
            boolean anterior = desde != null && v.getFechaValoracion() != null
                && !v.getFechaValoracion().isAfter(desde);
            if (anterior || v.getPuntuacion() >= PUNTUACION_MINIMA) {
                return false;
            }
        }
        return true;
    }

    private boolean tieneCancelacionesExcesivas(int idProfesional, LocalDateTime reactivacion) {
        LocalDateTime desde = LocalDateTime.now().minusDays(DIAS_CANCELACIONES);
        if (reactivacion != null && reactivacion.isAfter(desde)) {
            desde = reactivacion;
        }
        return cancelacionDAO.contarInjustificadasProfesionalDesde(idProfesional, desde) >= CANCELACIONES_MAXIMAS;
    }

    // Congela, abre el expediente (auditoría sin admin) y avisa al profesional y a los administradores.
    // El UPDATE solo cambia la cuenta si sigue ACTIVO: si dos procesos evalúan a la vez, solo uno
    // escribe el expediente y las notificaciones. Devuelve true si esta llamada la congeló.
    private boolean congelarAutomaticamente(int idProfesional, String causa) {
        boolean congelada = false;
        Connection c = TransaccionUtil.abrir();
        try {
            if (profesionalDAO.congelarSiActiva(idProfesional, c) == 1) {
                auditoriaAdminDAO.insertar(auditoria(null, idProfesional, ACCION_CONGELACION_AUTOMATICA,
                    "Congelación automática: " + causa), c);
                notificacionService.notificar(idProfesional, "Cuenta congelada para revisión",
                    "Tu cuenta queda congelada en revisión por " + causa + ". Puedes terminar las obras ya "
                        + "empezadas, pero no aceptar trabajos nuevos.", c);
                for (Usuario admin : usuarioDAO.listarPorRol(RolUsuario.ADMINISTRADOR)) {
                    notificacionService.notificar(admin.getIdUsuario(), "Nuevo expediente de revisión",
                        "El profesional id " + idProfesional + " ha sido congelado por " + causa + ".", c);
                }
                congelada = true;
            }
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
        if (congelada) {
            LOG.info("RN-04: profesional id " + idProfesional + " congelado (" + causa + ")");
        }
        return congelada;
    }

    private void cambiarEstadoPorAdmin(Usuario admin, int idProfesional, EstadoCuenta nuevo, String accion,
                                       String motivo, String aviso, boolean reiniciarCancelaciones) {
        Connection c = TransaccionUtil.abrir();
        try {
            profesionalDAO.actualizarEstadoCuenta(idProfesional, nuevo, c);
            if (reiniciarCancelaciones) {
                profesionalDAO.reiniciarCancelaciones(idProfesional, c);
            }
            auditoriaAdminDAO.insertar(auditoria(admin.getIdUsuario(), idProfesional, accion, motivo.trim()), c);
            notificacionService.notificar(idProfesional, "Cambio en el estado de tu cuenta",
                aviso + " Motivo: " + motivo.trim(), c);
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
        LOG.info("Admin id " + admin.getIdUsuario() + ": profesional id " + idProfesional + " pasa a " + nuevo);
    }

    private Profesional buscar(int idProfesional) {
        return profesionalDAO.buscarPorId(idProfesional)
            .orElseThrow(() -> new EntityNotFoundException("El profesional ya no está disponible."));
    }

    private AuditoriaAdmin auditoria(Integer idAdmin, int idAfectado, String accion, String motivo) {
        AuditoriaAdmin a = new AuditoriaAdmin();
        a.setIdAdmin(idAdmin);
        a.setIdUsuarioAfectado(idAfectado);
        a.setAccion(accion);
        // La columna admite 255 caracteres.
        a.setMotivo(motivo.length() > MAX_MOTIVO ? motivo.substring(0, MAX_MOTIVO) : motivo);
        return a;
    }
}
