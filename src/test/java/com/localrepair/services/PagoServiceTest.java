package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.InvalidStateTransitionException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.Pago;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.security.SessionManager;

// CU-08 / RF-11 (pago retenido), conformidad y disputas (CU-24): estados no permitidos, duplicados y permisos.
class PagoServiceTest {

    private static final int ID_CLIENTE = 10;
    private static final int ID_PRO = 20;
    private static final int ID_SOLICITUD = 5;
    private static final int ID_PRESUPUESTO = 7;

    private ConexionFalsa conexion;
    private SolicitudAveria obra;
    private Presupuesto presupuesto;
    private DaosFalsos.Solicitudes solicitudDAO;
    private DaosFalsos.Pagos pagoDAO;
    private DaosFalsos.AuditoriasAdmin auditoriaDAO;
    private DaosFalsos.Notificaciones notificacionDAO;
    private PagoService service;

    @BeforeEach
    void preparar() {
        conexion = new ConexionFalsa();
        conexion.instalar();
        sesion(ID_CLIENTE, RolUsuario.CLIENTE);

        solicitudDAO = new DaosFalsos.Solicitudes();
        obra = new SolicitudAveria();
        obra.setIdSolicitud(ID_SOLICITUD);
        obra.setIdCliente(ID_CLIENTE);
        obra.setTitulo("Enchufe");
        obra.setEstado(EstadoSolicitud.EN_PROCESO);
        solicitudDAO.poner(obra);

        DaosFalsos.Presupuestos presupuestoDAO = new DaosFalsos.Presupuestos();
        presupuesto = new Presupuesto();
        presupuesto.setIdPresupuesto(ID_PRESUPUESTO);
        presupuesto.setIdSolicitud(ID_SOLICITUD);
        presupuesto.setIdProfesional(ID_PRO);
        presupuesto.setImporteTotal(new BigDecimal("120.00"));
        presupuesto.setComisionPlataforma(new BigDecimal("12.00"));
        presupuesto.setEstado(EstadoPresupuesto.ACEPTADO);
        presupuestoDAO.poner(presupuesto);

        pagoDAO = new DaosFalsos.Pagos();
        auditoriaDAO = new DaosFalsos.AuditoriasAdmin();
        notificacionDAO = new DaosFalsos.Notificaciones();
        service = new PagoService(pagoDAO, presupuestoDAO, solicitudDAO, auditoriaDAO, new DaosFalsos.Usuarios(),
            new NotificacionService(notificacionDAO));
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
        ConexionFalsa.restaurar();
    }

    // Registrar pago --------------------------------------------------------

    @Test
    void pagoCorrectoQuedaRetenidoConElNetoDelProfesional() {
        Pago p = service.registrarPago(ID_PRESUPUESTO);

        assertEquals(EstadoPago.RETENIDO, p.getEstado());
        assertEquals(new BigDecimal("120.00"), p.getImporteBruto());
        assertEquals(new BigDecimal("12.00"), p.getComisionRetenida());
        assertEquals(new BigDecimal("108.00"), p.getImporteNetoProfesional());
        assertEquals(1, conexion.commits);
    }

    @Test
    void pagoDobleSeRechaza() {
        service.registrarPago(ID_PRESUPUESTO);

        assertThrows(DuplicateKeyException.class, () -> service.registrarPago(ID_PRESUPUESTO));
        assertEquals(1, pagoDAO.insertados.size());
        assertTrue(conexion.rollbacks >= 1);
    }

    @Test
    void presupuestoNoAceptadoNoSePaga() {
        presupuesto.setEstado(EstadoPresupuesto.EMITIDO);

        assertThrows(ValidationException.class, () -> service.registrarPago(ID_PRESUPUESTO));
        presupuesto.setEstado(EstadoPresupuesto.CADUCADO);
        assertThrows(ValidationException.class, () -> service.registrarPago(ID_PRESUPUESTO));
        assertTrue(pagoDAO.insertados.isEmpty());
    }

    @Test
    void obraSinEmpezarPagadaOCanceladaNoAdmitePago() {
        for (EstadoSolicitud e : List.of(EstadoSolicitud.SOLICITUD_ABIERTA, EstadoSolicitud.PRESUPUESTADA,
            EstadoSolicitud.PAGADO, EstadoSolicitud.CANCELADO_CLIENTE, EstadoSolicitud.CANCELADO_PRO,
            EstadoSolicitud.EN_DISPUTA)) {
            obra.setEstado(e);
            assertThrows(InvalidStateTransitionException.class, () -> service.registrarPago(ID_PRESUPUESTO),
                "estado " + e);
        }
        assertTrue(pagoDAO.insertados.isEmpty());
    }

    @Test
    void presupuestoInexistenteYPagoAjeno() {
        assertThrows(EntityNotFoundException.class, () -> service.registrarPago(999));

        sesion(11, RolUsuario.CLIENTE);
        assertThrows(AccessDeniedException.class, () -> service.registrarPago(ID_PRESUPUESTO));
        assertTrue(pagoDAO.insertados.isEmpty());
    }

    @Test
    void elProfesionalNoRegistraPagos() {
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        assertThrows(AccessDeniedException.class, () -> service.registrarPago(ID_PRESUPUESTO));
        assertEquals(0, conexion.abiertas);
    }

    // Pagos pendientes (reintento con "Pagar ahora") ---------------------------

    @Test
    void obraConCitaSinPagoQuedaPendienteConSuPresupuesto() {
        obra.setEstado(EstadoSolicitud.CITA_CONFIRMADA);

        Map<Integer, Presupuesto> pendientes = service.pendientesDePago();

        assertEquals(1, pendientes.size());
        assertEquals(ID_PRESUPUESTO, pendientes.get(ID_SOLICITUD).getIdPresupuesto());
    }

    @Test
    void trasPagarDejaDeEstarPendienteYNoSePagaDosVeces() {
        obra.setEstado(EstadoSolicitud.CITA_CONFIRMADA);
        service.registrarPago(ID_PRESUPUESTO);

        assertTrue(service.pendientesDePago().isEmpty());
        assertThrows(DuplicateKeyException.class, () -> service.registrarPago(ID_PRESUPUESTO));
        assertEquals(1, pagoDAO.insertados.size());
    }

    @Test
    void sinCitaCanceladaPagadaOSinPresupuestoAceptadoNoHayPendiente() {
        for (EstadoSolicitud e : List.of(EstadoSolicitud.SOLICITUD_ABIERTA, EstadoSolicitud.PRESUPUESTADA,
            EstadoSolicitud.PAGADO, EstadoSolicitud.CANCELADO_CLIENTE, EstadoSolicitud.CANCELADO_PRO,
            EstadoSolicitud.EN_DISPUTA)) {
            obra.setEstado(e);
            assertTrue(service.pendientesDePago().isEmpty(), "estado " + e);
        }
        obra.setEstado(EstadoSolicitud.CITA_CONFIRMADA);
        presupuesto.setEstado(EstadoPresupuesto.RECHAZADO);
        assertTrue(service.pendientesDePago().isEmpty());
    }

    @Test
    void pendientesSoloDelClienteDueno() {
        obra.setEstado(EstadoSolicitud.CITA_CONFIRMADA);

        sesion(11, RolUsuario.CLIENTE);
        assertTrue(service.pendientesDePago().isEmpty());

        sesion(ID_PRO, RolUsuario.PROFESIONAL);
        assertThrows(AccessDeniedException.class, () -> service.pendientesDePago());
    }

    // Conformidad -----------------------------------------------------------

    @Test
    void conformidadLiberaElPagoYPasaAPagado() {
        obra.setEstado(EstadoSolicitud.FINALIZADO);
        pago(EstadoPago.RETENIDO);

        service.confirmarConformidad(ID_SOLICITUD);

        assertEquals(EstadoPago.LIBERADO, pagoDAO.estadosGuardados.get(1));
        assertEquals(EstadoSolicitud.PAGADO, solicitudDAO.estadosGuardados.get(ID_SOLICITUD));
    }

    @Test
    void conformidadAntesDeTerminarOSinPago() {
        pago(EstadoPago.RETENIDO);
        assertThrows(InvalidStateTransitionException.class, () -> service.confirmarConformidad(ID_SOLICITUD));

        obra.setEstado(EstadoSolicitud.FINALIZADO);
        pagoDAO.porPresupuesto.clear();
        assertThrows(ValidationException.class, () -> service.confirmarConformidad(ID_SOLICITUD));
        assertEquals(0, conexion.commits);
    }

    @Test
    void conformidadDosVecesNoLiberaDosVeces() {
        obra.setEstado(EstadoSolicitud.FINALIZADO);
        pago(EstadoPago.LIBERADO);

        assertThrows(ValidationException.class, () -> service.confirmarConformidad(ID_SOLICITUD));
    }

    // Disputas --------------------------------------------------------------

    @Test
    void abrirDisputaCongelaElPago() {
        pago(EstadoPago.RETENIDO);

        service.abrirDisputa(ID_SOLICITUD, "No funciona");

        assertEquals(EstadoSolicitud.EN_DISPUTA, solicitudDAO.estadosGuardados.get(ID_SOLICITUD));
        assertEquals(EstadoPago.EN_DISPUTA, pagoDAO.estadosGuardados.get(1));
        assertEquals(1, auditoriaDAO.insertadas.size());
    }

    @Test
    void disputaSobreObraPagadaOCanceladaOSinMotivo() {
        assertThrows(ValidationException.class, () -> service.abrirDisputa(ID_SOLICITUD, " "));
        for (EstadoSolicitud e : List.of(EstadoSolicitud.PAGADO, EstadoSolicitud.CANCELADO_CLIENTE,
            EstadoSolicitud.SOLICITUD_ABIERTA, EstadoSolicitud.EN_DISPUTA)) {
            obra.setEstado(e);
            assertThrows(InvalidStateTransitionException.class, () -> service.abrirDisputa(ID_SOLICITUD, "Motivo"));
        }
        assertTrue(auditoriaDAO.insertadas.isEmpty());
    }

    @Test
    void motivoDeDisputaConElLimiteExactoSeGuardaEnteroYUnoMasSeRechaza() {
        String largo = "x".repeat(PagoService.MAX_MOTIVO_DISPUTA + 1);
        assertThrows(ValidationException.class, () -> service.abrirDisputa(ID_SOLICITUD, largo));
        assertTrue(auditoriaDAO.insertadas.isEmpty());
        assertEquals(0, conexion.abiertas);

        String justo = "x".repeat(PagoService.MAX_MOTIVO_DISPUTA);
        service.abrirDisputa(ID_SOLICITUD, justo);

        String guardado = auditoriaDAO.insertadas.get(0).getMotivo();
        assertEquals("Solicitud " + ID_SOLICITUD + ": " + justo, guardado);
        assertTrue(guardado.length() <= 255);
    }

    @Test
    void resolverDisputaConReembolsoDevuelveElBruto() {
        obra.setEstado(EstadoSolicitud.EN_DISPUTA);
        pago(EstadoPago.EN_DISPUTA);
        sesion(1, RolUsuario.ADMINISTRADOR);

        service.resolverDisputa(ID_SOLICITUD, true, "Trabajo mal hecho");

        assertEquals(EstadoSolicitud.CANCELADO_CLIENTE, solicitudDAO.estadosGuardados.get(ID_SOLICITUD));
        assertEquals(new BigDecimal("120.00"), pagoDAO.ultimoReembolso);
        assertEquals("DISPUTA_REEMBOLSO", auditoriaDAO.insertadas.get(0).getAccion());
    }

    @Test
    void resolverDisputaAFavorDelTecnicoConPagoLiberaYPasaAPagado() {
        obra.setEstado(EstadoSolicitud.EN_DISPUTA);
        pago(EstadoPago.EN_DISPUTA);
        sesion(1, RolUsuario.ADMINISTRADOR);

        service.resolverDisputa(ID_SOLICITUD, false, "Trabajo bien hecho");

        assertEquals(EstadoSolicitud.PAGADO, solicitudDAO.estadosGuardados.get(ID_SOLICITUD));
        assertEquals(EstadoPago.LIBERADO, pagoDAO.estadosGuardados.get(1));
        assertEquals(1, conexion.commits);
    }

    @Test
    void resolverDisputaAFavorDelTecnicoSinPagoNoMarcaPagado() {
        obra.setEstado(EstadoSolicitud.EN_DISPUTA);
        sesion(1, RolUsuario.ADMINISTRADOR);

        ValidationException e = assertThrows(ValidationException.class,
            () -> service.resolverDisputa(ID_SOLICITUD, false, "Trabajo bien hecho"));

        assertTrue(e.getMessage().contains("ningún pago"));
        assertEquals(EstadoSolicitud.EN_DISPUTA, obra.getEstado());
        assertTrue(solicitudDAO.estadosGuardados.isEmpty());
        assertTrue(auditoriaDAO.insertadas.isEmpty());
        assertTrue(notificacionDAO.enviadas.isEmpty());
        assertEquals(0, conexion.commits);
        assertTrue(conexion.rollbacks >= 1);
    }

    @Test
    void resolverDisputaAFavorDelClienteSinPagoCancelaSinReembolsar() {
        obra.setEstado(EstadoSolicitud.EN_DISPUTA);
        sesion(1, RolUsuario.ADMINISTRADOR);

        service.resolverDisputa(ID_SOLICITUD, true, "El técnico no vino");

        assertEquals(EstadoSolicitud.CANCELADO_CLIENTE, solicitudDAO.estadosGuardados.get(ID_SOLICITUD));
        assertEquals(null, pagoDAO.ultimoReembolso);
        assertTrue(notificacionDAO.enviadas.get(0).getMensaje().contains("no hay nada que devolver"));
        assertEquals("DISPUTA_CANCELACION_SIN_PAGO", auditoriaDAO.insertadas.get(0).getAccion());
        assertEquals(1, conexion.commits);
    }

    @Test
    void resolverDisputaSinDisputaOSinSerAdministrador() {
        assertThrows(AccessDeniedException.class, () -> service.resolverDisputa(ID_SOLICITUD, false, "Motivo"));

        sesion(1, RolUsuario.ADMINISTRADOR);
        assertThrows(InvalidStateTransitionException.class,
            () -> service.resolverDisputa(ID_SOLICITUD, false, "Motivo"));
        assertThrows(ValidationException.class, () -> service.resolverDisputa(ID_SOLICITUD, false, ""));
    }

    // Liberación automática ---------------------------------------------------

    @Test
    void liberacionAutomaticaSoloConPagoRetenidoYPasadoElPlazo() {
        obra.setEstado(EstadoSolicitud.FINALIZADO);
        obra.setFechaActualizacion(LocalDateTime.now().minusDays(PagoService.DIAS_LIBERACION_AUTOMATICA + 1));
        solicitudDAO.finalizadasAntiguas.add(obra);
        pago(EstadoPago.RETENIDO);

        assertEquals(1, service.liberarPagosVencidos());
        assertEquals(EstadoSolicitud.PAGADO, obra.getEstado());
    }

    @Test
    void liberacionAutomaticaNoTocaObrasSinPagoORecientes() {
        obra.setEstado(EstadoSolicitud.FINALIZADO);
        obra.setFechaActualizacion(LocalDateTime.now().minusDays(PagoService.DIAS_LIBERACION_AUTOMATICA + 1));
        solicitudDAO.finalizadasAntiguas.add(obra);

        assertEquals(0, service.liberarPagosVencidos());

        pago(EstadoPago.RETENIDO);
        obra.setFechaActualizacion(LocalDateTime.now().minusDays(PagoService.DIAS_LIBERACION_AUTOMATICA - 1));
        assertEquals(0, service.liberarPagosVencidos());
        assertEquals(EstadoSolicitud.FINALIZADO, obra.getEstado());
    }

    // Ayudas ----------------------------------------------------------------

    private void pago(EstadoPago estado) {
        Pago p = new Pago();
        p.setIdPago(1);
        p.setIdPresupuesto(ID_PRESUPUESTO);
        p.setImporteBruto(new BigDecimal("120.00"));
        p.setEstado(estado);
        pagoDAO.poner(p);
    }

    private void sesion(int id, RolUsuario rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setRol(rol);
        u.setActivo(true);
        SessionManager.getInstance().iniciarSesion(u);
    }
}
