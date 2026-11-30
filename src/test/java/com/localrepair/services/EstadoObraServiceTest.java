package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.localrepair.enums.EstadoCita;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.AccountFrozenException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.InvalidStateTransitionException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.Cita;
import com.localrepair.models.Pago;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.Profesional;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.security.SessionManager;

// CU-16 / RF-17: saltos de estado, estados finales, pausa por repuesto y cuenta congelada o bloqueada.
class EstadoObraServiceTest {

    private static final int ID_CLIENTE = 10;
    private static final int ID_PRO = 20;
    private static final int ID_SOLICITUD = 5;
    private static final int ID_PRESUPUESTO = 7;

    private ConexionFalsa conexion;
    private SolicitudAveria obra;
    private Profesional pro;
    private DaosFalsos.Solicitudes solicitudDAO;
    private DaosFalsos.Citas citaDAO;
    private DaosFalsos.Notificaciones notificacionDAO;
    private DaosFalsos.Pagos pagoDAO;
    private EstadoObraService service;

    @BeforeEach
    void preparar() {
        conexion = new ConexionFalsa();
        conexion.instalar();
        SessionManager.getInstance().iniciarSesion(usuario(ID_PRO, RolUsuario.PROFESIONAL));

        solicitudDAO = new DaosFalsos.Solicitudes();
        obra = new SolicitudAveria();
        obra.setIdSolicitud(ID_SOLICITUD);
        obra.setIdCliente(ID_CLIENTE);
        obra.setTitulo("Caldera");
        obra.setEstado(EstadoSolicitud.CITA_CONFIRMADA);
        solicitudDAO.poner(obra);

        DaosFalsos.Presupuestos presupuestoDAO = new DaosFalsos.Presupuestos();
        Presupuesto p = new Presupuesto();
        p.setIdPresupuesto(ID_PRESUPUESTO);
        p.setIdSolicitud(ID_SOLICITUD);
        p.setIdProfesional(ID_PRO);
        p.setEstado(EstadoPresupuesto.ACEPTADO);
        presupuestoDAO.poner(p);

        citaDAO = new DaosFalsos.Citas();
        Cita cita = new Cita();
        cita.setIdPresupuesto(ID_PRESUPUESTO);
        cita.setIdProfesional(ID_PRO);
        cita.setFechaIntervencion(LocalDate.now());
        cita.setHoraInicio(LocalTime.of(9, 0));
        cita.setHoraFin(LocalTime.of(11, 0));
        citaDAO.guardarConTransaccion(cita, null);

        DaosFalsos.Profesionales profesionalDAO = new DaosFalsos.Profesionales();
        pro = new Profesional();
        pro.setIdUsuario(ID_PRO);
        pro.setEstadoCuenta(EstadoCuenta.ACTIVO);
        profesionalDAO.poner(pro);

        // El cliente ya ha pagado: sin pago retenido no se puede empezar la obra.
        pagoDAO = new DaosFalsos.Pagos();
        Pago pago = new Pago();
        pago.setIdPago(1);
        pago.setIdPresupuesto(ID_PRESUPUESTO);
        pago.setImporteBruto(new BigDecimal("100.00"));
        pago.setComisionRetenida(new BigDecimal("10.00"));
        pago.setImporteNetoProfesional(new BigDecimal("90.00"));
        pago.setEstado(EstadoPago.RETENIDO);
        pagoDAO.poner(pago);

        notificacionDAO = new DaosFalsos.Notificaciones();
        service = new EstadoObraService(solicitudDAO, presupuestoDAO, citaDAO, profesionalDAO, pagoDAO,
            new NotificacionService(notificacionDAO));
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
        ConexionFalsa.restaurar();
    }

    @Test
    void flujoCompletoHastaFinalizado() {
        service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_CAMINO);
        service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_PROCESO);
        assertEquals(EstadoCita.EN_EJECUCION, citaDAO.estadosGuardados.get(1));
        service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.FINALIZADO);

        assertEquals(EstadoSolicitud.FINALIZADO, solicitudDAO.estadosGuardados.get(ID_SOLICITUD));
        assertEquals(EstadoCita.COMPLETADA, citaDAO.estadosGuardados.get(1));
        assertEquals(3, conexion.commits);
        // Un aviso al cliente por cada avance y, al empezar, los dos avisos del adelanto.
        assertEquals(5, notificacionDAO.enviadas.size());
        assertEquals(ID_CLIENTE, notificacionDAO.enviadas.get(0).getIdUsuario());
    }

    @Test
    void elAvisoAlClienteUsaNombresLegibles() {
        obra.setEstado(EstadoSolicitud.EN_CAMINO);

        service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_PROCESO);

        String texto = notificacionDAO.enviadas.get(0).getMensaje();
        assertTrue(texto.contains("ha pasado de En camino a En proceso"), texto);
        assertTrue(!texto.contains("_"), texto);
    }

    @Test
    void elErrorDeSaltoDeEstadoUsaNombresLegibles() {
        obra.setEstado(EstadoSolicitud.EN_CAMINO);

        InvalidStateTransitionException e = assertThrows(InvalidStateTransitionException.class,
            () -> service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.FINALIZADO));
        assertEquals("No se puede pasar de En camino a Finalizado.", e.getMessage());
    }

    @Test
    void saltarDeEnCaminoAFinalizadoSeDeniega() {
        obra.setEstado(EstadoSolicitud.EN_CAMINO);

        assertThrows(InvalidStateTransitionException.class,
            () -> service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.FINALIZADO));
        assertEquals(EstadoSolicitud.EN_CAMINO, obra.getEstado());
        assertNull(solicitudDAO.estadosGuardados.get(ID_SOLICITUD));
        assertEquals(0, conexion.commits);
        assertTrue(conexion.rollbacks >= 1);
        assertTrue(notificacionDAO.enviadas.isEmpty());
    }

    @Test
    void saltarDeCitaConfirmadaAEnProcesoSeDeniega() {
        assertThrows(InvalidStateTransitionException.class,
            () -> service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_PROCESO));
        assertThrows(InvalidStateTransitionException.class,
            () -> service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.FINALIZADO));
    }

    @Test
    void volverAtrasSeDeniega() {
        obra.setEstado(EstadoSolicitud.EN_PROCESO);

        assertThrows(InvalidStateTransitionException.class,
            () -> service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_CAMINO));
    }

    @Test
    void desdeEstadosFinalesNoSeMueve() {
        for (EstadoSolicitud fin : List.of(EstadoSolicitud.FINALIZADO, EstadoSolicitud.PAGADO,
            EstadoSolicitud.CANCELADO_CLIENTE, EstadoSolicitud.CANCELADO_PRO, EstadoSolicitud.EN_DISPUTA)) {
            obra.setEstado(fin);
            for (EstadoSolicitud destino : List.of(EstadoSolicitud.EN_CAMINO, EstadoSolicitud.EN_PROCESO,
                EstadoSolicitud.PENDIENTE_REPUESTO, EstadoSolicitud.FINALIZADO)) {
                assertThrows(InvalidStateTransitionException.class,
                    () -> service.avanzarEstado(ID_SOLICITUD, destino), fin + " -> " + destino);
            }
        }
        assertEquals(0, conexion.commits);
    }

    @Test
    void elProfesionalNoPuedeMarcarPagadoNiCancelarDesdeAqui() {
        obra.setEstado(EstadoSolicitud.FINALIZADO);

        for (EstadoSolicitud e : List.of(EstadoSolicitud.PAGADO, EstadoSolicitud.CANCELADO_PRO,
            EstadoSolicitud.EN_DISPUTA, EstadoSolicitud.SOLICITUD_ABIERTA, EstadoSolicitud.CITA_CONFIRMADA)) {
            assertThrows(InvalidStateTransitionException.class, () -> service.avanzarEstado(ID_SOLICITUD, e));
        }
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void estadoNuloSeRechaza() {
        assertThrows(ValidationException.class, () -> service.avanzarEstado(ID_SOLICITUD, null));
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void pausaPorRepuestoYReanudacion() {
        obra.setEstado(EstadoSolicitud.EN_PROCESO);

        service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.PENDIENTE_REPUESTO);
        assertEquals(EstadoSolicitud.PENDIENTE_REPUESTO, solicitudDAO.estadosGuardados.get(ID_SOLICITUD));
        // Pausada no se puede terminar sin reanudar.
        assertThrows(InvalidStateTransitionException.class,
            () -> service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.FINALIZADO));
        service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_PROCESO);
        service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.FINALIZADO);

        assertEquals(EstadoSolicitud.FINALIZADO, obra.getEstado());
    }

    @Test
    void pausarDosVecesSeguidasSeDeniega() {
        obra.setEstado(EstadoSolicitud.PENDIENTE_REPUESTO);

        assertThrows(InvalidStateTransitionException.class,
            () -> service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.PENDIENTE_REPUESTO));
    }

    @Test
    void siguientesEstadosSoloOfreceLoPermitido() {
        assertEquals(List.of(EstadoSolicitud.EN_CAMINO),
            service.siguientesEstadosValidos(EstadoSolicitud.CITA_CONFIRMADA));
        assertTrue(service.siguientesEstadosValidos(EstadoSolicitud.EN_PROCESO)
            .containsAll(List.of(EstadoSolicitud.FINALIZADO, EstadoSolicitud.PENDIENTE_REPUESTO)));
        assertEquals(2, service.siguientesEstadosValidos(EstadoSolicitud.EN_PROCESO).size());
        assertTrue(service.siguientesEstadosValidos(EstadoSolicitud.PAGADO).isEmpty());
        assertTrue(service.siguientesEstadosValidos(null).isEmpty());
    }

    @Test
    void otroProfesionalNoMueveLaObra() {
        SessionManager.getInstance().iniciarSesion(usuario(21, RolUsuario.PROFESIONAL));
        Profesional otro = new Profesional();
        otro.setIdUsuario(21);

        DaosFalsos.Profesionales profesionalDAO = new DaosFalsos.Profesionales();
        profesionalDAO.poner(otro);
        DaosFalsos.Presupuestos presupuestoDAO = new DaosFalsos.Presupuestos();
        Presupuesto p = new Presupuesto();
        p.setIdPresupuesto(ID_PRESUPUESTO);
        p.setIdSolicitud(ID_SOLICITUD);
        p.setIdProfesional(ID_PRO);
        p.setEstado(EstadoPresupuesto.ACEPTADO);
        presupuestoDAO.poner(p);
        EstadoObraService otroService = new EstadoObraService(solicitudDAO, presupuestoDAO, citaDAO, profesionalDAO,
            pagoDAO, new NotificacionService(notificacionDAO));

        assertThrows(AccessDeniedException.class,
            () -> otroService.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_CAMINO));
        assertEquals(EstadoSolicitud.CITA_CONFIRMADA, obra.getEstado());
        assertTrue(conexion.rollbacks >= 1);
    }

    @Test
    void elClienteNoMueveLaObra() {
        SessionManager.getInstance().iniciarSesion(usuario(ID_CLIENTE, RolUsuario.CLIENTE));

        assertThrows(AccessDeniedException.class,
            () -> service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_CAMINO));
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void obraInexistente() {
        assertThrows(EntityNotFoundException.class, () -> service.avanzarEstado(999, EstadoSolicitud.EN_CAMINO));
        assertTrue(conexion.cerrada);
    }

    @Test
    void cuentaCongeladaTerminaLoEmpezadoPeroNoEmpiezaNuevo() {
        pro.setEstadoCuenta(EstadoCuenta.CONGELADO_REVISION);

        // CITA_CONFIRMADA: no puede salir hacia la obra (RN-04, CU-23 E-01).
        assertThrows(AccountFrozenException.class,
            () -> service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_CAMINO));

        obra.setEstado(EstadoSolicitud.EN_PROCESO);
        service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.FINALIZADO);
        assertEquals(EstadoSolicitud.FINALIZADO, obra.getEstado());
    }

    @Test
    void cuentaBloqueadaNoMueveNinguna() {
        pro.setEstadoCuenta(EstadoCuenta.BLOQUEADO);
        obra.setEstado(EstadoSolicitud.EN_PROCESO);

        assertThrows(AccountFrozenException.class,
            () -> service.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.FINALIZADO));
        assertEquals(0, conexion.abiertas);
    }

    private Usuario usuario(int id, RolUsuario rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setRol(rol);
        u.setActivo(true);
        return u;
    }
}
