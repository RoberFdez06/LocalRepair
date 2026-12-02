package com.localrepair.services;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.InvalidStateTransitionException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.AuditoriaAdmin;
import com.localrepair.models.Pago;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.repository.AuditoriaAdminDAO;
import com.localrepair.repository.PagoDAO;
import com.localrepair.repository.PresupuestoDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.UsuarioDAO;
import com.localrepair.repository.jdbc.AuditoriaAdminDAOJdbc;
import com.localrepair.repository.jdbc.PagoDAOJdbc;
import com.localrepair.repository.jdbc.PresupuestoDAOJdbc;
import com.localrepair.repository.jdbc.SolicitudDAOJdbc;
import com.localrepair.repository.jdbc.UsuarioDAOJdbc;
import com.localrepair.security.Rbac;
import com.localrepair.util.TextosEnum;
import com.localrepair.util.Validador;

// Pagos con retención (CU-08, RF-11) y disputas (CU-24). No hay pasarela real: solo registro y estado.
// Cambio v2: el técnico cobra en dos partes. La mitad de su neto al empezar la obra (EstadoObraService)
// y el resto aquí, al liberar el pago.
public class PagoService {

    private static final Logger LOG = LoggerConfig.getLogger(PagoService.class);
    // Tamaño de la columna motivo de auditoria_admin.
    private static final int MAX_MOTIVO = 255;
    // El motivo de una disputa se guarda como "Solicitud N: motivo". El prefijo ocupa como mucho 22
    // caracteres (12 de texto fijo y 10 del id), así que con 230 el conjunto siempre cabe en 255.
    public static final int MAX_MOTIVO_DISPUTA = 230;
    // Mientras la obra esté en marcha o terminada se puede registrar el pago.
    private static final Set<EstadoSolicitud> ESTADOS_PAGABLES = EnumSet.of(
        EstadoSolicitud.CITA_CONFIRMADA, EstadoSolicitud.EN_CAMINO, EstadoSolicitud.EN_PROCESO,
        EstadoSolicitud.PENDIENTE_REPUESTO, EstadoSolicitud.FINALIZADO);
    // Obra con cita pero sin empezar: al pasar a EN_PROCESO el técnico recibirá el adelanto.
    private static final Set<EstadoSolicitud> OBRA_SIN_EMPEZAR = EnumSet.of(
        EstadoSolicitud.CITA_CONFIRMADA, EstadoSolicitud.EN_CAMINO);
    private static final Set<EstadoSolicitud> ESTADOS_CON_DISPUTA = EnumSet.of(
        EstadoSolicitud.CITA_CONFIRMADA, EstadoSolicitud.EN_CAMINO, EstadoSolicitud.EN_PROCESO,
        EstadoSolicitud.PENDIENTE_REPUESTO, EstadoSolicitud.FINALIZADO);
    // Decisión de Roberto: si el cliente no da la conformidad ni abre disputa, el pago se libera solo.
    // Pública para que las pruebas y el controlador usen el mismo valor.
    public static final int DIAS_LIBERACION_AUTOMATICA = 4;

    private final PagoDAO pagoDAO;
    private final PresupuestoDAO presupuestoDAO;
    private final SolicitudDAO solicitudDAO;
    private final AuditoriaAdminDAO auditoriaAdminDAO;
    private final UsuarioDAO usuarioDAO;
    private final NotificacionService notificacionService;

    public PagoService() {
        this(new PagoDAOJdbc(), new PresupuestoDAOJdbc(), new SolicitudDAOJdbc(), new AuditoriaAdminDAOJdbc(),
            new UsuarioDAOJdbc(), new NotificacionService());
    }

    public PagoService(PagoDAO pagoDAO, PresupuestoDAO presupuestoDAO, SolicitudDAO solicitudDAO,
                       AuditoriaAdminDAO auditoriaAdminDAO, UsuarioDAO usuarioDAO,
                       NotificacionService notificacionService) {
        this.pagoDAO = pagoDAO;
        this.presupuestoDAO = presupuestoDAO;
        this.solicitudDAO = solicitudDAO;
        this.auditoriaAdminDAO = auditoriaAdminDAO;
        this.usuarioDAO = usuarioDAO;
        this.notificacionService = notificacionService;
    }

    // RF-11: el cliente paga el presupuesto aceptado y el dinero queda RETENIDO hasta su conformidad.
    public Pago registrarPago(int idPresupuesto) {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        Presupuesto previo = presupuestoDAO.buscarPorId(idPresupuesto)
            .orElseThrow(() -> new EntityNotFoundException("El presupuesto ya no está disponible."));
        Pago pago = new Pago();
        Connection c = TransaccionUtil.abrir();
        try {
            SolicitudAveria s = bloquearSolicitud(previo.getIdSolicitud(), c);
            Rbac.exigirPropietario(cliente, s.getIdCliente());
            if (!ESTADOS_PAGABLES.contains(s.getEstado())) {
                throw new InvalidStateTransitionException(
                    "No se puede registrar el pago con la obra en estado "
                        + TextosEnum.solicitud(s.getEstado()) + ".");
            }
            Presupuesto p = presupuestoDAO.buscarPorIdParaActualizar(idPresupuesto, c)
                .orElseThrow(() -> new EntityNotFoundException("El presupuesto ya no está disponible."));
            if (p.getEstado() != EstadoPresupuesto.ACEPTADO) {
                throw new ValidationException("Solo se puede pagar un presupuesto aceptado.");
            }
            if (pagoDAO.buscarPorPresupuesto(idPresupuesto, c).isPresent()) {
                throw new DuplicateKeyException("Este presupuesto ya tiene un pago registrado.");
            }
            pago.setIdPresupuesto(idPresupuesto);
            pago.setImporteBruto(p.getImporteTotal());
            pago.setComisionRetenida(p.getComisionPlataforma());
            pago.setImporteNetoProfesional(p.getImporteTotal().subtract(p.getComisionPlataforma()));
            pago.setEstado(EstadoPago.RETENIDO);
            pagoDAO.insertar(pago, c);
            // El adelanto solo se envía al empezar la obra. Si ya empezó, el técnico cobra todo al final.
            String cobro = OBRA_SIN_EMPEZAR.contains(s.getEstado())
                ? " Al empezar la obra recibes un adelanto de " + TextosEnum.euros(pago.calcularAdelanto())
                    + " y el resto cuando el cliente dé su conformidad."
                : " Recibes tu parte, " + TextosEnum.euros(pago.getImporteNetoProfesional())
                    + ", cuando el cliente dé su conformidad.";
            notificacionService.notificar(p.getIdProfesional(), "Pago registrado",
                "El cliente ha pagado " + TextosEnum.euros(pago.getImporteBruto()) + " por \"" + s.getTitulo()
                    + "\". El importe queda retenido." + cobro, c);
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
        LOG.info("Pago registrado: id " + pago.getIdPago() + ", presupuesto " + idPresupuesto);
        return pago;
    }

    // Solicitudes del cliente en sesión que tienen cita confirmada o posterior, presupuesto aceptado y aún
    // ningún pago registrado. Sirve para reintentar el pago si falló al reservar. Clave: id de la solicitud.
    public Map<Integer, Presupuesto> pendientesDePago() {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        Map<Integer, Presupuesto> pendientes = new HashMap<>();
        for (SolicitudAveria s : solicitudDAO.listarPorCliente(cliente.getIdUsuario())) {
            if (s.getIdCliente() != cliente.getIdUsuario() || !ESTADOS_PAGABLES.contains(s.getEstado())) {
                continue;
            }
            Optional<Presupuesto> aceptado = presupuestoDAO.buscarAceptadoPorSolicitud(s.getIdSolicitud());
            if (aceptado.isPresent()
                && pagoDAO.buscarPorPresupuesto(aceptado.get().getIdPresupuesto()).isEmpty()) {
                pendientes.put(s.getIdSolicitud(), aceptado.get());
            }
        }
        return pendientes;
    }

    // El cliente da el visto bueno a la obra terminada: se libera el dinero y la obra pasa a PAGADO.
    public void confirmarConformidad(int idSolicitud) {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        Connection c = TransaccionUtil.abrir();
        try {
            SolicitudAveria s = bloquearSolicitud(idSolicitud, c);
            Rbac.exigirPropietario(cliente, s.getIdCliente());
            if (s.getEstado() != EstadoSolicitud.FINALIZADO) {
                throw new InvalidStateTransitionException(
                    "Solo se puede dar la conformidad a una obra finalizada (estado actual "
                        + TextosEnum.solicitud(s.getEstado()) + ").");
            }
            Presupuesto p = aceptadoDe(idSolicitud, c);
            Pago pago = pagoDAO.buscarPorPresupuesto(p.getIdPresupuesto(), c)
                .orElseThrow(() -> new ValidationException("Primero tienes que registrar el pago del servicio."));
            if (pago.getEstado() != EstadoPago.RETENIDO) {
                throw new ValidationException("El pago no está retenido (estado "
                    + TextosEnum.pago(pago.getEstado()) + ").");
            }
            pagoDAO.actualizarEstado(pago.getIdPago(), EstadoPago.LIBERADO, c);
            s.transicionarEstado(EstadoSolicitud.PAGADO);
            solicitudDAO.actualizarEstado(idSolicitud, EstadoSolicitud.PAGADO, c);
            notificacionService.notificar(p.getIdProfesional(), "Pago liberado",
                "El cliente ha dado su conformidad a \"" + s.getTitulo() + "\". " + textoSegundaParte(pago), c);
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
        LOG.info("Conformidad del cliente: obra id " + idSolicitud + " pasa a PAGADO");
    }

    // CU-24: el cliente abre una disputa; el pago (si lo hay) queda congelado en EN_DISPUTA.
    public void abrirDisputa(int idSolicitud, String motivo) {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        validarMotivoDisputa(motivo);
        Connection c = TransaccionUtil.abrir();
        try {
            SolicitudAveria s = bloquearSolicitud(idSolicitud, c);
            Rbac.exigirPropietario(cliente, s.getIdCliente());
            if (!ESTADOS_CON_DISPUTA.contains(s.getEstado())) {
                throw new InvalidStateTransitionException(
                    "No se puede abrir una disputa con la obra en estado "
                        + TextosEnum.solicitud(s.getEstado()) + ".");
            }
            Presupuesto p = aceptadoDe(idSolicitud, c);
            s.transicionarEstado(EstadoSolicitud.EN_DISPUTA);
            solicitudDAO.actualizarEstado(idSolicitud, EstadoSolicitud.EN_DISPUTA, c);
            Optional<Pago> pago = pagoDAO.buscarPorPresupuesto(p.getIdPresupuesto(), c);
            if (pago.isPresent() && pago.get().getEstado() == EstadoPago.RETENIDO) {
                pagoDAO.actualizarEstado(pago.get().getIdPago(), EstadoPago.EN_DISPUTA, c);
            }
            // El motivo queda en la auditoría para que el administrador lo vea al mediar.
            auditoriaAdminDAO.insertar(auditoria(null, p.getIdProfesional(), "APERTURA_DISPUTA",
                "Solicitud " + idSolicitud + ": " + motivo.trim()), c);
            notificacionService.notificar(p.getIdProfesional(), "Disputa abierta",
                "El cliente ha abierto una disputa sobre \"" + s.getTitulo() + "\".", c);
            for (Usuario admin : usuarioDAO.listarPorRol(RolUsuario.ADMINISTRADOR)) {
                notificacionService.notificar(admin.getIdUsuario(), "Nueva disputa pendiente",
                    "La solicitud " + idSolicitud + " está en disputa y necesita mediación.", c);
            }
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
        LOG.info("Disputa abierta: solicitud id " + idSolicitud);
    }

    public List<SolicitudAveria> listarDisputas() {
        Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        return solicitudDAO.listarPorEstado(EstadoSolicitud.EN_DISPUTA);
    }

    // CU-24: el administrador decide reembolsar al cliente o liberar el pago al profesional.
    // Si el cliente no llegó a pagar, solo cabe el reembolso, que cancela la obra sin mover dinero.
    public void resolverDisputa(int idSolicitud, boolean reembolsar, String motivo) {
        Usuario admin = Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        validarMotivoDisputa(motivo);
        EstadoSolicitud destino = reembolsar ? EstadoSolicitud.CANCELADO_CLIENTE : EstadoSolicitud.PAGADO;
        Connection c = TransaccionUtil.abrir();
        try {
            SolicitudAveria s = bloquearSolicitud(idSolicitud, c);
            if (s.getEstado() != EstadoSolicitud.EN_DISPUTA) {
                throw new InvalidStateTransitionException("La solicitud no está en disputa.");
            }
            Presupuesto p = aceptadoDe(idSolicitud, c);
            Optional<Pago> pago = pagoDAO.buscarPorPresupuesto(p.getIdPresupuesto(), c);
            // Sin pago no hay dinero que liberar: la obra no puede quedar PAGADO.
            if (pago.isEmpty() && !reembolsar) {
                throw new ValidationException("No se puede dar la razón al profesional: el cliente no ha "
                    + "registrado ningún pago y no hay dinero que liberar. Resuelve la disputa con reembolso "
                    + "para cancelar la obra.");
            }
            s.transicionarEstado(destino);
            solicitudDAO.actualizarEstado(idSolicitud, destino, c);
            if (pago.isPresent()) {
                if (reembolsar) {
                    // Al cliente se le devuelve todo. Si el técnico cobró el adelanto, tiene que devolverlo.
                    pagoDAO.reembolsar(pago.get().getIdPago(), pago.get().getImporteBruto(), c);
                } else {
                    pagoDAO.actualizarEstado(pago.get().getIdPago(), EstadoPago.LIBERADO, c);
                }
            }
            String accion;
            if (!reembolsar) {
                accion = "DISPUTA_LIBERACION";
            } else if (pago.isPresent()) {
                accion = "DISPUTA_REEMBOLSO";
            } else {
                accion = "DISPUTA_CANCELACION_SIN_PAGO";
            }
            auditoriaAdminDAO.insertar(auditoria(admin.getIdUsuario(), s.getIdCliente(), accion,
                "Solicitud " + idSolicitud + ": " + motivo.trim()), c);
            String resultado;
            if (!reembolsar) {
                resultado = "se libera el pago al profesional";
            } else if (pago.isPresent()) {
                resultado = "se reembolsa el pago al cliente";
            } else {
                resultado = "la obra se cancela. No había ningún pago registrado, así que no hay nada que devolver";
            }
            String texto = "Disputa resuelta sobre \"" + s.getTitulo() + "\": " + resultado + ".";
            String alCliente = texto;
            String alProfesional = texto;
            if (pago.isPresent() && reembolsar) {
                alCliente += " Se te devuelven " + TextosEnum.euros(pago.get().getImporteBruto()) + ".";
                alProfesional += textoDevolverAdelanto(pago.get());
            } else if (pago.isPresent()) {
                alProfesional += " " + textoSegundaParte(pago.get());
            }
            notificacionService.notificar(s.getIdCliente(), "Disputa resuelta", alCliente, c);
            notificacionService.notificar(p.getIdProfesional(), "Disputa resuelta", alProfesional, c);
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
        LOG.info("Disputa resuelta: solicitud id " + idSolicitud + ", reembolso " + reembolsar);
    }

    // Uso interno (sin Rbac): lo llama la tarea programada de PenalizacionService.
    // Obras FINALIZADO desde hace más de DIAS_LIBERACION_AUTOMATICA días con el pago RETENIDO: el pago se libera y la obra pasa
    // a PAGADO, como si el cliente hubiera dado la conformidad. Si no hay pago registrado no se toca
    // (no se puede marcar como pagado algo que el cliente no ha pagado). Devuelve cuántas obras liberó.
    int liberarPagosVencidos() {
        LocalDateTime limite = LocalDateTime.now().minusDays(DIAS_LIBERACION_AUTOMATICA);
        int liberadas = 0;
        for (SolicitudAveria s : solicitudDAO.listarFinalizadasAntesDe(limite)) {
            try {
                if (liberarAutomaticamente(s.getIdSolicitud(), limite)) {
                    liberadas++;
                }
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "No se pudo liberar el pago de la obra id " + s.getIdSolicitud());
            }
        }
        return liberadas;
    }

    // Misma transacción que confirmarConformidad, pero sin cliente en sesión.
    private boolean liberarAutomaticamente(int idSolicitud, LocalDateTime limite) {
        boolean liberada = false;
        Connection c = TransaccionUtil.abrir();
        try {
            SolicitudAveria s = bloquearSolicitud(idSolicitud, c);
            // Se repite la comprobación con la fila bloqueada: el cliente pudo actuar entre medias.
            LocalDateTime ultimoCambio = s.getFechaActualizacion() != null ? s.getFechaActualizacion()
                : s.getFechaCreacion();
            if (s.getEstado() == EstadoSolicitud.FINALIZADO && ultimoCambio != null && ultimoCambio.isBefore(limite)) {
                Presupuesto p = aceptadoDe(idSolicitud, c);
                Optional<Pago> pago = pagoDAO.buscarPorPresupuesto(p.getIdPresupuesto(), c);
                if (pago.isPresent() && pago.get().getEstado() == EstadoPago.RETENIDO) {
                    pagoDAO.actualizarEstado(pago.get().getIdPago(), EstadoPago.LIBERADO, c);
                    s.transicionarEstado(EstadoSolicitud.PAGADO);
                    solicitudDAO.actualizarEstado(idSolicitud, EstadoSolicitud.PAGADO, c);
                    String texto = "Han pasado " + DIAS_LIBERACION_AUTOMATICA + " días desde que terminó \""
                        + s.getTitulo() + "\" sin conformidad ni disputa: el pago se libera al profesional.";
                    notificacionService.notificar(s.getIdCliente(), "Pago liberado automáticamente", texto, c);
                    notificacionService.notificar(p.getIdProfesional(), "Pago liberado automáticamente",
                        texto + " " + textoSegundaParte(pago.get()), c);
                    liberada = true;
                }
            }
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
        if (liberada) {
            LOG.info("Liberación automática: obra id " + idSolicitud + " pasa a PAGADO");
        }
        return liberada;
    }

    // Lo pueden ver el cliente y el profesional del presupuesto, y el administrador.
    public Optional<Pago> obtenerPago(int idPresupuesto) {
        Usuario u = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL, RolUsuario.ADMINISTRADOR);
        Presupuesto p = presupuestoDAO.buscarPorId(idPresupuesto)
            .orElseThrow(() -> new EntityNotFoundException("El presupuesto ya no está disponible."));
        if (u.getRol() == RolUsuario.PROFESIONAL && p.getIdProfesional() != u.getIdUsuario()) {
            throw new AccessDeniedException("Este pago no te pertenece.");
        }
        if (u.getRol() == RolUsuario.CLIENTE) {
            SolicitudAveria s = solicitudDAO.buscarPorId(p.getIdSolicitud())
                .orElseThrow(() -> new EntityNotFoundException("La solicitud ya no está disponible."));
            Rbac.exigirPropietario(u, s.getIdCliente());
        }
        return pagoDAO.buscarPorPresupuesto(idPresupuesto);
    }

    // Aviso al técnico cuando se libera el pago: la segunda parte, o todo el neto si no tuvo adelanto.
    static String textoSegundaParte(Pago pago) {
        if (!pago.tieneAdelanto()) {
            return "Recibes " + TextosEnum.euros(pago.getImporteNetoProfesional()) + ".";
        }
        return "Recibes la segunda parte, " + TextosEnum.euros(pago.getSegundaParte()) + ". Con el adelanto de "
            + TextosEnum.euros(pago.getImporteAdelanto()) + " ya has cobrado "
            + TextosEnum.euros(pago.getImporteNetoProfesional()) + ".";
    }

    // Aviso al técnico cuando se reembolsa todo al cliente. Vacío si no llegó a cobrar adelanto.
    static String textoDevolverAdelanto(Pago pago) {
        if (!pago.tieneAdelanto() || pago.getImporteAdelanto().signum() == 0) {
            return "";
        }
        return " Tienes que devolver el adelanto de " + TextosEnum.euros(pago.getImporteAdelanto()) + ".";
    }

    // Así el texto "Solicitud N: motivo" cabe entero en la auditoría y no se corta.
    private void validarMotivoDisputa(String motivo) {
        Validador.exigirNoVacio("motivo", motivo);
        if (motivo.trim().length() > MAX_MOTIVO_DISPUTA) {
            throw new ValidationException("El motivo de la disputa admite como máximo " + MAX_MOTIVO_DISPUTA
                + " caracteres. Ahora tiene " + motivo.trim().length() + ". Resúmelo un poco.", List.of("motivo"));
        }
    }

    private SolicitudAveria bloquearSolicitud(int idSolicitud, Connection c) {
        return solicitudDAO.buscarPorIdParaActualizar(idSolicitud, c)
            .orElseThrow(() -> new EntityNotFoundException("La solicitud ya no está disponible."));
    }

    private Presupuesto aceptadoDe(int idSolicitud, Connection c) {
        return presupuestoDAO.buscarAceptadoPorSolicitud(idSolicitud, c)
            .orElseThrow(() -> new EntityNotFoundException("La solicitud no tiene un presupuesto aceptado."));
    }

    private AuditoriaAdmin auditoria(Integer idAdmin, Integer idAfectado, String accion, String motivo) {
        AuditoriaAdmin a = new AuditoriaAdmin();
        a.setIdAdmin(idAdmin);
        a.setIdUsuarioAfectado(idAfectado);
        a.setAccion(accion);
        // La columna admite 255 caracteres.
        a.setMotivo(motivo.length() > MAX_MOTIVO ? motivo.substring(0, MAX_MOTIVO) : motivo);
        return a;
    }
}
