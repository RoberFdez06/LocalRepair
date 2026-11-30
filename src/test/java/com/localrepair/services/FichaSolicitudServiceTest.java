package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.localrepair.dto.FichaSolicitudDTO;
import com.localrepair.dto.PasoObraDTO;
import com.localrepair.dto.PasoObraDTO.Situacion;
import com.localrepair.enums.EstadoCita;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.NivelUrgencia;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Cita;
import com.localrepair.models.Pago;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.models.Vivienda;
import com.localrepair.security.SessionManager;

// Ficha de seguimiento del cliente: solo la ve su dueño, con o sin cita, y con los pasos de la obra en orden.
class FichaSolicitudServiceTest {

    private static final int ID_CLIENTE = 10;
    private static final int ID_PRO = 20;
    private static final int ID_SOLICITUD = 5;

    private SolicitudAveria solicitud;
    private DaosFalsos.Presupuestos presupuestoDAO;
    private DaosFalsos.Citas citaDAO;
    private DaosFalsos.Pagos pagoDAO;
    private FichaSolicitudService service;

    @BeforeEach
    void preparar() {
        DaosFalsos.Solicitudes solicitudDAO = new DaosFalsos.Solicitudes();
        solicitud = new SolicitudAveria();
        solicitud.setIdSolicitud(ID_SOLICITUD);
        solicitud.setIdCliente(ID_CLIENTE);
        solicitud.setIdVivienda(1);
        solicitud.setIdCategoria(3);
        solicitud.setTitulo("Fuga en el baño");
        solicitud.setDescripcion("Gotea el grifo del lavabo.");
        solicitud.setUrgencia(NivelUrgencia.URGENTE_24H);
        solicitud.setEstado(EstadoSolicitud.SOLICITUD_ABIERTA);
        solicitudDAO.poner(solicitud);

        DaosFalsos.Viviendas viviendaDAO = new DaosFalsos.Viviendas();
        Vivienda v = new Vivienda();
        v.setIdVivienda(1);
        v.setIdCliente(ID_CLIENTE);
        v.setAlias("Casa principal");
        viviendaDAO.poner(v);

        DaosFalsos.Categorias categoriaDAO = new DaosFalsos.Categorias();
        CategoriaServicio cat = new CategoriaServicio();
        cat.setIdCategoria(3);
        cat.setNombreCategoria("Fontanería");
        categoriaDAO.poner(cat);

        DaosFalsos.Usuarios usuarioDAO = new DaosFalsos.Usuarios();
        Usuario pro = new Usuario();
        pro.setIdUsuario(ID_PRO);
        pro.setNombre("Juan");
        pro.setApellidos("Pérez");
        pro.setEmail("juan@ejemplo.com");
        pro.setRol(RolUsuario.PROFESIONAL);
        usuarioDAO.poner(pro);

        presupuestoDAO = new DaosFalsos.Presupuestos();
        citaDAO = new DaosFalsos.Citas();
        pagoDAO = new DaosFalsos.Pagos();
        service = new FichaSolicitudService(solicitudDAO, viviendaDAO, categoriaDAO, presupuestoDAO, citaDAO,
            usuarioDAO, pagoDAO);
        sesion(ID_CLIENTE, RolUsuario.CLIENTE);
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
    }

    @Test
    void otroClienteNoPuedeVerLaFicha() {
        sesion(11, RolUsuario.CLIENTE);

        assertThrows(AccessDeniedException.class, () -> service.fichaDe(ID_SOLICITUD));
    }

    @Test
    void unProfesionalNoPuedeVerLaFicha() {
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        assertThrows(AccessDeniedException.class, () -> service.fichaDe(ID_SOLICITUD));
    }

    @Test
    void unaSolicitudQueNoExisteDaEntityNotFound() {
        assertThrows(EntityNotFoundException.class, () -> service.fichaDe(99));
    }

    @Test
    void sinCitaNoHayFechaNiProfesional() {
        FichaSolicitudDTO f = service.fichaDe(ID_SOLICITUD);

        assertFalse(f.tieneCita());
        assertNull(f.horaInicio());
        assertNull(f.nombreProfesional());
        assertNull(f.importe());
        assertNull(f.aviso());
        assertEquals("Casa principal", f.vivienda());
        assertEquals("Fontanería", f.categoria());
        assertEquals(Situacion.ACTUAL, f.pasos().get(0).situacion());
        assertEquals(Situacion.PENDIENTE, f.pasos().get(1).situacion());
    }

    @Test
    void conCitaMuestraDiaFranjaProfesionalEImporte() {
        solicitud.setEstado(EstadoSolicitud.EN_CAMINO);
        aceptarConCita(EstadoCita.PROGRAMADA);

        FichaSolicitudDTO f = service.fichaDe(ID_SOLICITUD);

        assertTrue(f.tieneCita());
        assertFalse(f.citaCancelada());
        assertEquals(LocalDate.of(2026, 12, 3), f.fechaCita());
        assertEquals(LocalTime.of(9, 0), f.horaInicio());
        assertEquals(LocalTime.of(11, 0), f.horaFin());
        assertEquals("Juan Pérez", f.nombreProfesional());
        assertEquals(new BigDecimal("85.00"), f.importe());
        List<Situacion> esperado = List.of(Situacion.HECHO, Situacion.HECHO, Situacion.HECHO, Situacion.ACTUAL,
            Situacion.PENDIENTE, Situacion.PENDIENTE, Situacion.PENDIENTE);
        assertEquals(esperado, situaciones(f.pasos()));
    }

    @Test
    void enPausaPorRepuestoElPasoActualLoDiceConTexto() {
        solicitud.setEstado(EstadoSolicitud.PENDIENTE_REPUESTO);
        aceptarConCita(EstadoCita.EN_EJECUCION);

        FichaSolicitudDTO f = service.fichaDe(ID_SOLICITUD);

        PasoObraDTO enProceso = f.pasos().get(4);
        assertEquals(Situacion.ACTUAL, enProceso.situacion());
        assertEquals(FichaSolicitudService.NOMBRE_PAUSA, enProceso.nombre());
        assertTrue(f.aviso().contains("repuesto"));
    }

    @Test
    void canceladaTrasLaCitaMarcaHechoHastaLaCitaYElRestoDetenido() {
        solicitud.setEstado(EstadoSolicitud.CANCELADO_PRO);
        aceptarConCita(EstadoCita.CANCELADA);

        FichaSolicitudDTO f = service.fichaDe(ID_SOLICITUD);

        assertTrue(f.citaCancelada());
        assertTrue(f.aviso().contains("profesional"));
        List<Situacion> esperado = List.of(Situacion.HECHO, Situacion.HECHO, Situacion.HECHO, Situacion.DETENIDO,
            Situacion.DETENIDO, Situacion.DETENIDO, Situacion.DETENIDO);
        assertEquals(esperado, situaciones(f.pasos()));
    }

    @Test
    void elClienteVeLoPagadoYElAdelantoDelTecnico() {
        solicitud.setEstado(EstadoSolicitud.EN_PROCESO);
        aceptarConCita(EstadoCita.EN_EJECUCION);
        Pago pago = new Pago();
        pago.setIdPresupuesto(7);
        pago.setImporteBruto(new BigDecimal("85.00"));
        pago.setImporteNetoProfesional(new BigDecimal("76.50"));
        pago.setEstado(EstadoPago.RETENIDO);
        pago.setImporteAdelanto(new BigDecimal("38.25"));
        pago.setFechaAdelanto(LocalDateTime.now());
        pagoDAO.poner(pago);

        FichaSolicitudDTO f = service.fichaDe(ID_SOLICITUD);

        assertEquals(EstadoPago.RETENIDO, f.estadoPago());
        assertEquals(new BigDecimal("85.00"), f.importePagado());
        assertEquals(new BigDecimal("38.25"), f.adelantoTecnico());
        assertNull(f.importeReembolsado());
    }

    @Test
    void sinPagoNoHayImportesDePago() {
        solicitud.setEstado(EstadoSolicitud.EN_CAMINO);
        aceptarConCita(EstadoCita.PROGRAMADA);

        FichaSolicitudDTO f = service.fichaDe(ID_SOLICITUD);

        assertNull(f.estadoPago());
        assertNull(f.importePagado());
        assertNull(f.adelantoTecnico());
    }

    @Test
    void pagadaTieneTodosLosPasosHechos() {
        List<PasoObraDTO> pasos = FichaSolicitudService.pasos(EstadoSolicitud.PAGADO, 0);

        assertEquals(7, pasos.size());
        assertTrue(pasos.stream().allMatch(p -> p.situacion() == Situacion.HECHO));
    }

    private void aceptarConCita(EstadoCita estadoCita) {
        Presupuesto p = new Presupuesto();
        p.setIdPresupuesto(7);
        p.setIdSolicitud(ID_SOLICITUD);
        p.setIdProfesional(ID_PRO);
        p.setImporteTotal(new BigDecimal("85.00"));
        p.setEstado(EstadoPresupuesto.ACEPTADO);
        presupuestoDAO.poner(p);
        Cita c = new Cita();
        c.setIdCita(1);
        c.setIdPresupuesto(7);
        c.setIdProfesional(ID_PRO);
        c.setIdCliente(ID_CLIENTE);
        c.setFechaIntervencion(LocalDate.of(2026, 12, 3));
        c.setHoraInicio(LocalTime.of(9, 0));
        c.setHoraFin(LocalTime.of(11, 0));
        c.setEstado(estadoCita);
        citaDAO.filas.add(c);
    }

    private static List<Situacion> situaciones(List<PasoObraDTO> pasos) {
        return pasos.stream().map(PasoObraDTO::situacion).toList();
    }

    private void sesion(int id, RolUsuario rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setRol(rol);
        u.setActivo(true);
        SessionManager.getInstance().iniciarSesion(u);
    }
}
