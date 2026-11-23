package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.localrepair.enums.EstadoCita;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.AgendaConflictException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.InvalidStateTransitionException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.Cancelacion;
import com.localrepair.models.Cita;
import com.localrepair.models.Pago;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.security.SessionManager;

// RF-10, RF-18, CU-11 y la política RN-07 (retención 0 / 10 / 30 %) con sus límites.
class CancelacionServiceTest {

    private static final int ID_CLIENTE = 10;
    private static final int ID_PRO = 20;
    private static final int ID_SOLICITUD = 5;
    private static final int ID_PRESUPUESTO = 7;

    private ConexionFalsa conexion;
    private SolicitudAveria obra;
    private Cita cita;
    private DaosFalsos.Solicitudes solicitudDAO;
    private DaosFalsos.Citas citaDAO;
    private DaosFalsos.Pagos pagoDAO;
    private DaosFalsos.Cancelaciones cancelacionDAO;
    private DaosFalsos.Profesionales profesionalDAO;
    private DaosFalsos.Presupuestos presupuestoDAO;
    private DaosFalsos.PenalizacionEspia penalizacion;
    private DaosFalsos.Notificaciones notificacionDAO;
    private CancelacionService service;

    @BeforeEach
    void preparar() {
        conexion = new ConexionFalsa();
        conexion.instalar();
        sesion(ID_CLIENTE, RolUsuario.CLIENTE);

        solicitudDAO = new DaosFalsos.Solicitudes();
        obra = new SolicitudAveria();
        obra.setIdSolicitud(ID_SOLICITUD);
        obra.setIdCliente(ID_CLIENTE);
        obra.setTitulo("Persiana");
        obra.setEstado(EstadoSolicitud.CITA_CONFIRMADA);
        solicitudDAO.poner(obra);

        presupuestoDAO = new DaosFalsos.Presupuestos();
        Presupuesto p = new Presupuesto();
        p.setIdPresupuesto(ID_PRESUPUESTO);
        p.setIdSolicitud(ID_SOLICITUD);
        p.setIdProfesional(ID_PRO);
        p.setImporteTotal(new BigDecimal("100.00"));
        p.setEstado(EstadoPresupuesto.ACEPTADO);
        presupuestoDAO.poner(p);

        citaDAO = new DaosFalsos.Citas();
        cita = new Cita();
        cita.setIdPresupuesto(ID_PRESUPUESTO);
        cita.setIdProfesional(ID_PRO);
        citaDentroDe(72);
        citaDAO.guardarConTransaccion(cita, null);

        pagoDAO = new DaosFalsos.Pagos();
        cancelacionDAO = new DaosFalsos.Cancelaciones();
        profesionalDAO = new DaosFalsos.Profesionales();
        penalizacion = new DaosFalsos.PenalizacionEspia();
        notificacionDAO = new DaosFalsos.Notificaciones();
        service = new CancelacionService(solicitudDAO, presupuestoDAO, citaDAO, pagoDAO, cancelacionDAO,
            profesionalDAO, penalizacion, new NotificacionService(notificacionDAO));
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
        ConexionFalsa.restaurar();
    }

    // RN-07: límites de la retención --------------------------------------------

    @Test
    void porcentajeDeRetencionEnLosLimites() {
        assertEquals(BigDecimal.ZERO, CancelacionService.porcentajeRetencion(new BigDecimal("48.01")));
        assertEquals(new BigDecimal("10"), CancelacionService.porcentajeRetencion(new BigDecimal("48.00")));
        assertEquals(new BigDecimal("10"), CancelacionService.porcentajeRetencion(new BigDecimal("24.00")));
        assertEquals(new BigDecimal("30"), CancelacionService.porcentajeRetencion(new BigDecimal("23.99")));
        assertEquals(new BigDecimal("30"), CancelacionService.porcentajeRetencion(BigDecimal.ZERO));
        // Cita ya pasada (horas negativas): retención máxima.
        assertEquals(new BigDecimal("30"), CancelacionService.porcentajeRetencion(new BigDecimal("-5")));
    }

    // Cancelación del cliente -------------------------------------------------

    @Test
    void clienteSinCitaCancelaSinRetencion() {
        obra.setEstado(EstadoSolicitud.PRESUPUESTADA);

        Cancelacion c = service.cancelarComoCliente(ID_SOLICITUD, "Ya no lo necesito");

        assertEquals(BigDecimal.ZERO, c.getPorcentajeRetencion());
        assertEquals(1, presupuestoDAO.rechazarOtrosLlamadas);
        assertEquals(EstadoSolicitud.CANCELADO_CLIENTE, solicitudDAO.estadosGuardados.get(ID_SOLICITUD));
        assertEquals(1, cancelacionDAO.insertadas.size());
        assertEquals(1, conexion.commits);
    }

    @Test
    void clienteConMasDe48HorasNoTieneRetencionYRecuperaTodo() {
        pagoRetenido();

        Cancelacion c = service.cancelarComoCliente(ID_SOLICITUD, "Cambio de planes");

        assertEquals(BigDecimal.ZERO, c.getPorcentajeRetencion());
        assertEquals(0, c.getImporteRetenido().signum());
        assertEquals(EstadoCita.CANCELADA, citaDAO.estadosGuardados.get(cita.getIdCita()));
        assertEquals(new BigDecimal("100.00"), pagoDAO.ultimoReembolso);
    }

    @Test
    void clienteEntre24y48HorasRetiene10PorCiento() {
        citaDentroDe(30);
        pagoRetenido();

        Cancelacion c = service.cancelarComoCliente(ID_SOLICITUD, "Cambio de planes");

        assertEquals(new BigDecimal("10"), c.getPorcentajeRetencion());
        assertEquals(new BigDecimal("10.00"), c.getImporteRetenido());
        assertEquals(new BigDecimal("90.00"), pagoDAO.ultimoReembolso);
    }

    @Test
    void clienteConMenosDe24HorasRetiene30PorCiento() {
        citaDentroDe(5);

        Cancelacion c = service.cancelarComoCliente(ID_SOLICITUD, "Cambio de planes");

        assertEquals(new BigDecimal("30"), c.getPorcentajeRetencion());
        assertEquals(new BigDecimal("30.00"), c.getImporteRetenido());
        // Sin pago registrado no hay nada que reembolsar.
        assertNull(pagoDAO.ultimoReembolso);
    }

    @Test
    void clienteNoCancelaUnaObraEmpezadaOTerminada() {
        for (EstadoSolicitud e : List.of(EstadoSolicitud.EN_PROCESO, EstadoSolicitud.PENDIENTE_REPUESTO,
            EstadoSolicitud.FINALIZADO, EstadoSolicitud.PAGADO, EstadoSolicitud.CANCELADO_PRO,
            EstadoSolicitud.CANCELADO_CLIENTE, EstadoSolicitud.EN_DISPUTA)) {
            obra.setEstado(e);
            assertThrows(InvalidStateTransitionException.class,
                () -> service.cancelarComoCliente(ID_SOLICITUD, "Motivo"), "estado " + e);
        }
        assertTrue(cancelacionDAO.insertadas.isEmpty());
        assertEquals(0, conexion.commits);
    }

    @Test
    void motivoVacioOLargoSeRechaza() {
        assertThrows(ValidationException.class, () -> service.cancelarComoCliente(ID_SOLICITUD, "  "));
        assertThrows(ValidationException.class, () -> service.cancelarComoCliente(ID_SOLICITUD, null));
        assertThrows(ValidationException.class, () -> service.cancelarComoCliente(ID_SOLICITUD, "x".repeat(256)));
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void otroClienteNoCancelaYSeHaceRollback() {
        sesion(11, RolUsuario.CLIENTE);

        assertThrows(AccessDeniedException.class, () -> service.cancelarComoCliente(ID_SOLICITUD, "Motivo"));
        assertTrue(conexion.rollbacks >= 1);
        assertEquals(EstadoSolicitud.CITA_CONFIRMADA, obra.getEstado());
    }

    @Test
    void solicitudInexistente() {
        assertThrows(EntityNotFoundException.class, () -> service.cancelarComoCliente(999, "Motivo"));
        assertTrue(conexion.cerrada);
    }

    // Cancelación del profesional (RF-18 y RN-04) -------------------------------

    @Test
    void cancelacionInjustificadaSumaYRevisaRn04() {
        sesion(ID_PRO, RolUsuario.PROFESIONAL);
        pagoRetenido();

        Cancelacion c = service.cancelarComoProfesional(ID_SOLICITUD, "No me viene bien", false);

        assertEquals(RolUsuario.PROFESIONAL, c.getRolCancela());
        assertEquals(1, profesionalDAO.cancelacionesSumadas);
        assertEquals(List.of(ID_PRO), penalizacion.evaluados);
        assertEquals(EstadoSolicitud.CANCELADO_PRO, solicitudDAO.estadosGuardados.get(ID_SOLICITUD));
        // El cliente recupera el importe completo.
        assertEquals(new BigDecimal("100.00"), pagoDAO.ultimoReembolso);
    }

    @Test
    void cancelacionJustificadaNoCuentaParaRn04() {
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        service.cancelarComoProfesional(ID_SOLICITUD, "Avería en la furgoneta", true);

        assertEquals(0, profesionalDAO.cancelacionesSumadas);
        assertTrue(penalizacion.evaluados.isEmpty());
    }

    @Test
    void profesionalNoAsignadoNoCancela() {
        sesion(21, RolUsuario.PROFESIONAL);

        assertThrows(AccessDeniedException.class,
            () -> service.cancelarComoProfesional(ID_SOLICITUD, "Motivo", false));
        assertEquals(0, profesionalDAO.cancelacionesSumadas);
        assertTrue(penalizacion.evaluados.isEmpty());
    }

    @Test
    void profesionalNoCancelaUnaObraFinalizadaOPagada() {
        sesion(ID_PRO, RolUsuario.PROFESIONAL);
        for (EstadoSolicitud e : List.of(EstadoSolicitud.FINALIZADO, EstadoSolicitud.PAGADO,
            EstadoSolicitud.CANCELADO_CLIENTE)) {
            obra.setEstado(e);
            assertThrows(InvalidStateTransitionException.class,
                () -> service.cancelarComoProfesional(ID_SOLICITUD, "Motivo", true));
        }
    }

    @Test
    void sinPresupuestoAceptadoNoHayObraQueCancelar() {
        sesion(ID_PRO, RolUsuario.PROFESIONAL);
        presupuestoDAO.filas.get(ID_PRESUPUESTO).setEstado(EstadoPresupuesto.EMITIDO);

        assertThrows(EntityNotFoundException.class,
            () -> service.cancelarComoProfesional(ID_SOLICITUD, "Motivo", true));
    }

    @Test
    void elClienteNoUsaLaCancelacionDelProfesional() {
        assertThrows(AccessDeniedException.class,
            () -> service.cancelarComoProfesional(ID_SOLICITUD, "Motivo", true));
        assertEquals(0, conexion.abiertas);
    }

    // Reprogramación (CU-11) ----------------------------------------------------

    @Test
    void reprogramarConMasDe24HorasMueveLaCita() {
        LocalDate nueva = LocalDate.now().plusDays(5);

        Cita movida = service.reprogramarCita(ID_SOLICITUD, nueva, LocalTime.of(10, 0), LocalTime.of(12, 0));

        assertEquals(nueva, movida.getFechaIntervencion());
        assertEquals(1, citaDAO.fechaHoraActualizadas);
        assertEquals(1, conexion.commits);
    }

    @Test
    void elAvisoDeReprogramacionLlevaFechaYHoraLegibles() {
        LocalDate nueva = LocalDate.of(LocalDate.now().getYear() + 1, 3, 4);

        service.reprogramarCita(ID_SOLICITUD, nueva, LocalTime.of(10, 0), LocalTime.of(12, 30));

        String texto = notificacionDAO.enviadas.get(0).getMensaje();
        assertTrue(texto.contains("pasa al 04/03/" + nueva.getYear() + " de 10:00 a 12:30"), texto);
        assertEquals(ID_PRO, notificacionDAO.enviadas.get(0).getIdUsuario());
    }

    @Test
    void cancelarEnUnEstadoNoPermitidoNoMuestraCodigosInternos() {
        obra.setEstado(EstadoSolicitud.EN_PROCESO);

        InvalidStateTransitionException e = assertThrows(InvalidStateTransitionException.class,
            () -> service.cancelarComoCliente(ID_SOLICITUD, "Ya no hace falta"));
        assertTrue(e.getMessage().contains("En proceso"), e.getMessage());
        assertTrue(!e.getMessage().contains("EN_PROCESO"), e.getMessage());
    }

    @Test
    void reprogramarConMenosDe24HorasObligaACancelar() {
        citaDentroDe(23);

        assertThrows(ValidationException.class, () -> service.reprogramarCita(ID_SOLICITUD,
            LocalDate.now().plusDays(5), LocalTime.of(10, 0), LocalTime.of(12, 0)));
        assertEquals(0, citaDAO.fechaHoraActualizadas);
    }

    @Test
    void reprogramarAUnaFranjaOcupadaDaConflicto() {
        LocalDate dia = LocalDate.now().plusDays(5);
        Cita otra = new Cita();
        otra.setIdPresupuesto(99);
        otra.setIdProfesional(ID_PRO);
        otra.setFechaIntervencion(dia);
        otra.setHoraInicio(LocalTime.of(11, 0));
        otra.setHoraFin(LocalTime.of(13, 0));
        citaDAO.guardarConTransaccion(otra, null);

        assertThrows(AgendaConflictException.class,
            () -> service.reprogramarCita(ID_SOLICITUD, dia, LocalTime.of(10, 0), LocalTime.of(12, 0)));
        assertTrue(conexion.rollbacks >= 1);
        assertEquals(0, citaDAO.fechaHoraActualizadas);
    }

    @Test
    void reprogramarSobreSuPropiaFranjaNoChocaConsigoMisma() {
        LocalDate dia = LocalDate.now().plusDays(5);
        cita.setFechaIntervencion(dia);
        cita.setHoraInicio(LocalTime.of(10, 0));
        cita.setHoraFin(LocalTime.of(12, 0));

        service.reprogramarCita(ID_SOLICITUD, dia, LocalTime.of(10, 0), LocalTime.of(13, 0));

        assertEquals(1, citaDAO.fechaHoraActualizadas);
    }

    @Test
    void reprogramarConFranjaInvalida() {
        LocalDate dia = LocalDate.now().plusDays(5);
        assertThrows(ValidationException.class,
            () -> service.reprogramarCita(ID_SOLICITUD, dia, LocalTime.of(12, 0), LocalTime.of(10, 0)));
        assertThrows(ValidationException.class,
            () -> service.reprogramarCita(ID_SOLICITUD, LocalDate.now().minusDays(1), LocalTime.of(10, 0),
                LocalTime.of(12, 0)));
        assertThrows(ValidationException.class,
            () -> service.reprogramarCita(ID_SOLICITUD, null, LocalTime.of(10, 0), LocalTime.of(12, 0)));
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void reprogramarFueraDeLaJornadaODuracion() {
        // Reprogramar aplica las mismas reglas de franja que la reserva: jornada de 08:00 a 20:00 y de 1 a 8 h.
        LocalDate dia = LocalDate.now().plusDays(5);
        assertThrows(ValidationException.class,
            () -> service.reprogramarCita(ID_SOLICITUD, dia, LocalTime.of(2, 0), LocalTime.of(3, 0)));
        assertThrows(ValidationException.class,
            () -> service.reprogramarCita(ID_SOLICITUD, dia, LocalTime.of(10, 0), LocalTime.of(10, 15)));
        assertEquals(0, citaDAO.fechaHoraActualizadas);
    }

    @Test
    void soloSeReprogramaUnaCitaConfirmada() {
        obra.setEstado(EstadoSolicitud.EN_CAMINO);

        assertThrows(InvalidStateTransitionException.class, () -> service.reprogramarCita(ID_SOLICITUD,
            LocalDate.now().plusDays(5), LocalTime.of(10, 0), LocalTime.of(12, 0)));
    }

    @Test
    void administradorNoReprograma() {
        sesion(1, RolUsuario.ADMINISTRADOR);

        assertThrows(AccessDeniedException.class, () -> service.reprogramarCita(ID_SOLICITUD,
            LocalDate.now().plusDays(5), LocalTime.of(10, 0), LocalTime.of(12, 0)));
    }

    // Ayudas ----------------------------------------------------------------

    // Pone la cita a las horas indicadas desde ahora (más un margen de minutos para no caer en el límite).
    private void citaDentroDe(int horas) {
        LocalDateTime cuando = LocalDateTime.now().plusHours(horas).plusMinutes(10);
        cita.setFechaIntervencion(cuando.toLocalDate());
        cita.setHoraInicio(cuando.toLocalTime().withSecond(0).withNano(0));
        // La hora fin no cruza la medianoche: si no cabe un minuto más, se queda en 23:59:59.
        cita.setHoraFin(cita.getHoraInicio().isBefore(LocalTime.of(23, 59))
            ? cita.getHoraInicio().plusMinutes(1) : LocalTime.of(23, 59, 59));
    }

    private void pagoRetenido() {
        Pago pago = new Pago();
        pago.setIdPago(1);
        pago.setIdPresupuesto(ID_PRESUPUESTO);
        pago.setImporteBruto(new BigDecimal("100.00"));
        pago.setEstado(EstadoPago.RETENIDO);
        pagoDAO.poner(pago);
    }

    private void sesion(int id, RolUsuario rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setRol(rol);
        u.setActivo(true);
        SessionManager.getInstance().iniciarSesion(u);
    }
}
