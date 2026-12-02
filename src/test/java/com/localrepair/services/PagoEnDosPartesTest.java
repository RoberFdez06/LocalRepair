package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.InvalidStateTransitionException;
import com.localrepair.models.Notificacion;
import com.localrepair.models.Pago;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.Profesional;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.security.SessionManager;

// Cambio v2: el técnico cobra la mitad de su neto al empezar la obra y el resto al liberar el pago.
// Obra de 100 EUR con 10 de comisión: neto 90, adelanto 45 y segunda parte 45.
class PagoEnDosPartesTest {

    private static final int ID_CLIENTE = 10;
    private static final int ID_PRO = 20;
    private static final int ID_ADMIN = 30;
    private static final int ID_SOLICITUD = 5;
    private static final int ID_PRESUPUESTO = 7;

    private ConexionFalsa conexion;
    private SolicitudAveria obra;
    private DaosFalsos.Solicitudes solicitudDAO;
    private DaosFalsos.Pagos pagoDAO;
    private DaosFalsos.Notificaciones notificacionDAO;
    private EstadoObraService estadoObra;
    private PagoService pagos;
    private CancelacionService cancelaciones;

    @BeforeEach
    void preparar() {
        conexion = new ConexionFalsa();
        conexion.instalar();

        solicitudDAO = new DaosFalsos.Solicitudes();
        obra = new SolicitudAveria();
        obra.setIdSolicitud(ID_SOLICITUD);
        obra.setIdCliente(ID_CLIENTE);
        obra.setTitulo("Caldera");
        obra.setEstado(EstadoSolicitud.EN_CAMINO);
        solicitudDAO.poner(obra);

        DaosFalsos.Presupuestos presupuestoDAO = new DaosFalsos.Presupuestos();
        Presupuesto p = new Presupuesto();
        p.setIdPresupuesto(ID_PRESUPUESTO);
        p.setIdSolicitud(ID_SOLICITUD);
        p.setIdProfesional(ID_PRO);
        p.setImporteTotal(new BigDecimal("100.00"));
        p.setComisionPlataforma(new BigDecimal("10.00"));
        p.setEstado(EstadoPresupuesto.ACEPTADO);
        presupuestoDAO.poner(p);

        DaosFalsos.Profesionales profesionalDAO = new DaosFalsos.Profesionales();
        Profesional pro = new Profesional();
        pro.setIdUsuario(ID_PRO);
        pro.setEstadoCuenta(EstadoCuenta.ACTIVO);
        profesionalDAO.poner(pro);

        pagoDAO = new DaosFalsos.Pagos();
        notificacionDAO = new DaosFalsos.Notificaciones();
        NotificacionService notificaciones = new NotificacionService(notificacionDAO);
        DaosFalsos.Citas citaDAO = new DaosFalsos.Citas();
        estadoObra = new EstadoObraService(solicitudDAO, presupuestoDAO, citaDAO, profesionalDAO, pagoDAO,
            notificaciones);
        pagos = new PagoService(pagoDAO, presupuestoDAO, solicitudDAO, new DaosFalsos.AuditoriasAdmin(),
            new DaosFalsos.Usuarios(), notificaciones);
        cancelaciones = new CancelacionService(solicitudDAO, presupuestoDAO, citaDAO, pagoDAO,
            new DaosFalsos.Cancelaciones(), profesionalDAO, new DaosFalsos.PenalizacionEspia(), notificaciones,
            new DaosFalsos.Reprogramaciones());
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
        ConexionFalsa.restaurar();
    }

    // Adelanto al empezar ---------------------------------------------------

    @Test
    void alEmpezarLaObraSeEnviaLaMitadDelNeto() {
        Pago pago = pagoRetenido("90.00");
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        estadoObra.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_PROCESO);

        assertEquals(new BigDecimal("45.00"), pago.getImporteAdelanto());
        assertTrue(pago.tieneAdelanto());
        assertEquals(new BigDecimal("45.00"), pago.getSegundaParte());
        // El dinero sigue retenido: el adelanto no cambia el estado del pago.
        assertFalse(pagoDAO.estadosGuardados.containsKey(pago.getIdPago()));
        assertEquals(EstadoSolicitud.EN_PROCESO, solicitudDAO.estadosGuardados.get(ID_SOLICITUD));
        assertTrue(avisoPara(ID_PRO).contains("adelanto de 45,00 EUR"), avisoPara(ID_PRO));
        assertTrue(avisoPara(ID_CLIENTE).contains("adelanto de 45,00 EUR"), avisoPara(ID_CLIENTE));
        assertEquals(1, conexion.commits);
    }

    @Test
    void sinPagoNoSeEmpiezaYSeAvisaAlClienteYAlTecnico() {
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        assertThrows(InvalidStateTransitionException.class,
            () -> estadoObra.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_PROCESO));

        assertEquals(EstadoSolicitud.EN_CAMINO, obra.getEstado());
        assertNull(solicitudDAO.estadosGuardados.get(ID_SOLICITUD));
        assertEquals(0, conexion.commits);
        assertTrue(conexion.rollbacks >= 1);
        // Los avisos se guardan fuera de la transacción deshecha.
        List<Integer> destinatarios = notificacionDAO.fueraDeTransaccion.stream()
            .map(Notificacion::getIdUsuario).toList();
        assertEquals(List.of(ID_CLIENTE, ID_PRO), destinatarios);
        assertTrue(notificacionDAO.fueraDeTransaccion.get(0).getMensaje().contains("Pagar ahora"));
    }

    @Test
    void conElPagoYaReembolsadoTampocoSeEmpieza() {
        pagoRetenido("90.00").setEstado(EstadoPago.REEMBOLSADO);
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        assertThrows(InvalidStateTransitionException.class,
            () -> estadoObra.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_PROCESO));
        assertEquals(0, pagoDAO.adelantosRegistrados);
    }

    @Test
    void alReanudarTrasUnaPausaNoSeRepiteElAdelanto() {
        Pago pago = pagoRetenido("90.00");
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        estadoObra.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_PROCESO);
        estadoObra.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.PENDIENTE_REPUESTO);
        int avisosAntes = notificacionDAO.enviadas.size();
        estadoObra.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_PROCESO);

        assertEquals(1, pagoDAO.adelantosRegistrados);
        assertEquals(new BigDecimal("45.00"), pago.getImporteAdelanto());
        // Solo el aviso de avance al cliente, sin avisos de adelanto.
        assertEquals(avisosAntes + 1, notificacionDAO.enviadas.size());
    }

    @Test
    void alReanudarUnaObraAntiguaSinAdelantoNoSeEnviaAdelanto() {
        Pago pago = pagoRetenido("90.00");
        obra.setEstado(EstadoSolicitud.PENDIENTE_REPUESTO);
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        estadoObra.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_PROCESO);

        assertEquals(EstadoSolicitud.EN_PROCESO, solicitudDAO.estadosGuardados.get(ID_SOLICITUD));
        assertEquals(0, pagoDAO.adelantosRegistrados);
        assertFalse(pago.tieneAdelanto());
        assertTrue(notificacionDAO.enviadas.stream().noneMatch(n -> n.getTitulo().startsWith("Adelanto")));
        // Al final cobra todo el neto.
        assertEquals(new BigDecimal("90.00"), pago.getSegundaParte());
    }

    @Test
    void conElPagoEnDisputaNoSeEmpieza() {
        pagoRetenido("90.00").setEstado(EstadoPago.EN_DISPUTA);
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        assertThrows(InvalidStateTransitionException.class,
            () -> estadoObra.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_PROCESO));
        assertEquals(0, pagoDAO.adelantosRegistrados);
        assertEquals(EstadoSolicitud.EN_CAMINO, obra.getEstado());
    }

    @Test
    void elClienteNoPuedeCancelarConLaObraEmpezada() {
        Pago pago = pagoConAdelanto();
        obra.setEstado(EstadoSolicitud.EN_PROCESO);
        sesion(ID_CLIENTE, RolUsuario.CLIENTE);

        assertThrows(InvalidStateTransitionException.class,
            () -> cancelaciones.cancelarComoCliente(ID_SOLICITUD, "Ya no lo necesito"));
        assertFalse(pagoDAO.estadosGuardados.containsKey(pago.getIdPago()));
        assertNull(pagoDAO.ultimoReembolso);
        assertEquals(EstadoSolicitud.EN_PROCESO, obra.getEstado());
    }

    @Test
    void pagarConLaObraYaEmpezadaAvisaDeQueCobraTodoAlFinal() {
        obra.setEstado(EstadoSolicitud.EN_PROCESO);
        sesion(ID_CLIENTE, RolUsuario.CLIENTE);

        pagos.registrarPago(ID_PRESUPUESTO);

        assertTrue(avisoPara(ID_PRO).contains("Recibes tu parte, 90,00 EUR"), avisoPara(ID_PRO));
        assertFalse(avisoPara(ID_PRO).contains("adelanto"), avisoPara(ID_PRO));
    }

    @Test
    void pagarAntesDeEmpezarAvisaDelAdelanto() {
        obra.setEstado(EstadoSolicitud.CITA_CONFIRMADA);
        sesion(ID_CLIENTE, RolUsuario.CLIENTE);

        pagos.registrarPago(ID_PRESUPUESTO);

        assertTrue(avisoPara(ID_PRO).contains("adelanto de 45,00 EUR"), avisoPara(ID_PRO));
    }

    @Test
    void conCentimosImparesLaSegundaParteSeQuedaElCentimo() {
        Pago pago = pagoRetenido("90.01");
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        estadoObra.avanzarEstado(ID_SOLICITUD, EstadoSolicitud.EN_PROCESO);

        assertEquals(new BigDecimal("45.00"), pago.getImporteAdelanto());
        assertEquals(new BigDecimal("45.01"), pago.getSegundaParte());
        assertEquals(pago.getImporteNetoProfesional(), pago.getImporteAdelanto().add(pago.getSegundaParte()));
    }

    // Segunda parte: las tres vías de liberación --------------------------------

    @Test
    void laConformidadDelClienteLiberaLaSegundaParte() {
        Pago pago = pagoConAdelanto();
        obra.setEstado(EstadoSolicitud.FINALIZADO);
        sesion(ID_CLIENTE, RolUsuario.CLIENTE);

        pagos.confirmarConformidad(ID_SOLICITUD);

        assertEquals(EstadoPago.LIBERADO, pagoDAO.estadosGuardados.get(pago.getIdPago()));
        assertTrue(avisoPara(ID_PRO).contains("segunda parte, 45,00 EUR"), avisoPara(ID_PRO));
        assertTrue(avisoPara(ID_PRO).contains("ya has cobrado 90,00 EUR"), avisoPara(ID_PRO));
    }

    @Test
    void laLiberacionAutomaticaPagaLaSegundaParte() {
        Pago pago = pagoConAdelanto();
        obra.setEstado(EstadoSolicitud.FINALIZADO);
        obra.setFechaActualizacion(LocalDateTime.now().minusDays(PagoService.DIAS_LIBERACION_AUTOMATICA + 1));
        solicitudDAO.finalizadasAntiguas.add(obra);

        assertEquals(1, pagos.liberarPagosVencidos());

        assertEquals(EstadoPago.LIBERADO, pagoDAO.estadosGuardados.get(pago.getIdPago()));
        assertTrue(avisoPara(ID_PRO).contains("segunda parte, 45,00 EUR"), avisoPara(ID_PRO));
    }

    @Test
    void laDisputaGanadaPorElTecnicoLiberaLaSegundaParte() {
        Pago pago = pagoConAdelanto();
        pago.setEstado(EstadoPago.EN_DISPUTA);
        obra.setEstado(EstadoSolicitud.EN_DISPUTA);
        sesion(ID_ADMIN, RolUsuario.ADMINISTRADOR);

        pagos.resolverDisputa(ID_SOLICITUD, false, "Trabajo bien hecho");

        assertEquals(EstadoPago.LIBERADO, pagoDAO.estadosGuardados.get(pago.getIdPago()));
        assertTrue(avisoPara(ID_PRO).contains("segunda parte, 45,00 EUR"), avisoPara(ID_PRO));
    }

    @Test
    void unPagoAntiguoSinAdelantoLiberaTodoElNeto() {
        Pago pago = pagoRetenido("90.00");
        obra.setEstado(EstadoSolicitud.FINALIZADO);
        sesion(ID_CLIENTE, RolUsuario.CLIENTE);

        pagos.confirmarConformidad(ID_SOLICITUD);

        assertEquals(new BigDecimal("90.00"), pago.getSegundaParte());
        assertTrue(avisoPara(ID_PRO).contains("Recibes 90,00 EUR"), avisoPara(ID_PRO));
    }

    // Reembolso total ----------------------------------------------------------

    @Test
    void laDisputaGanadaPorElClienteDevuelveTodoYElTecnicoDevuelveElAdelanto() {
        Pago pago = pagoConAdelanto();
        pago.setEstado(EstadoPago.EN_DISPUTA);
        obra.setEstado(EstadoSolicitud.EN_DISPUTA);
        sesion(ID_ADMIN, RolUsuario.ADMINISTRADOR);

        pagos.resolverDisputa(ID_SOLICITUD, true, "La avería sigue igual");

        assertEquals(EstadoPago.REEMBOLSADO, pagoDAO.estadosGuardados.get(pago.getIdPago()));
        assertEquals(new BigDecimal("100.00"), pagoDAO.ultimoReembolso);
        assertTrue(avisoPara(ID_CLIENTE).contains("Se te devuelven 100,00 EUR"), avisoPara(ID_CLIENTE));
        assertTrue(avisoPara(ID_PRO).contains("devolver el adelanto de 45,00 EUR"), avisoPara(ID_PRO));
    }

    @Test
    void elTecnicoQueCancelaAMediasDevuelveElAdelantoYElClienteRecuperaTodo() {
        Pago pago = pagoConAdelanto();
        obra.setEstado(EstadoSolicitud.EN_PROCESO);
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        cancelaciones.cancelarComoProfesional(ID_SOLICITUD, "Avería en la furgoneta", true);

        assertEquals(EstadoPago.REEMBOLSADO, pagoDAO.estadosGuardados.get(pago.getIdPago()));
        assertEquals(new BigDecimal("100.00"), pagoDAO.ultimoReembolso);
        assertTrue(avisoPara(ID_CLIENTE).contains("Se te devuelven 100,00 EUR"), avisoPara(ID_CLIENTE));
        assertTrue(avisoPara(ID_PRO).contains("devolver el adelanto de 45,00 EUR"), avisoPara(ID_PRO));
    }

    // Ayudas -----------------------------------------------------------------------

    private Pago pagoRetenido(String neto) {
        Pago pago = new Pago();
        pago.setIdPago(1);
        pago.setIdPresupuesto(ID_PRESUPUESTO);
        pago.setImporteBruto(new BigDecimal("100.00"));
        pago.setImporteNetoProfesional(new BigDecimal(neto));
        pago.setComisionRetenida(new BigDecimal("100.00").subtract(new BigDecimal(neto)));
        pago.setEstado(EstadoPago.RETENIDO);
        pagoDAO.poner(pago);
        return pago;
    }

    private Pago pagoConAdelanto() {
        Pago pago = pagoRetenido("90.00");
        pago.setImporteAdelanto(new BigDecimal("45.00"));
        pago.setFechaAdelanto(LocalDateTime.now().minusDays(1));
        return pago;
    }

    // Texto del último aviso guardado para ese usuario.
    private String avisoPara(int idUsuario) {
        List<Notificacion> suyas = notificacionDAO.enviadas.stream()
            .filter(n -> n.getIdUsuario() == idUsuario).toList();
        return suyas.isEmpty() ? "" : suyas.get(suyas.size() - 1).getMensaje();
    }

    private void sesion(int id, RolUsuario rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setRol(rol);
        u.setActivo(true);
        SessionManager.getInstance().iniciarSesion(u);
    }
}
