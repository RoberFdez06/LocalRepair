package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.localrepair.dto.FiltroMarketplaceDTO;
import com.localrepair.dto.HistorialViviendaDTO;
import com.localrepair.dto.PresupuestoConProfesionalDTO;
import com.localrepair.dto.PresupuestoDTO;
import com.localrepair.dto.ResumenMarketplaceDTO;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccountFrozenException;
import com.localrepair.exceptions.InvalidValueRangeException;
import com.localrepair.exceptions.UnaccreditedProfessionalException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Notificacion;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.Profesional;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Vivienda;
import com.localrepair.repository.CategoriaDAO;
import com.localrepair.repository.NotificacionDAO;
import com.localrepair.repository.PresupuestoDAO;
import com.localrepair.repository.ProfesionalDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.security.SessionManager;
import com.localrepair.services.ai.AsistenteIAManual;

// RN-01, RN-03, RN-04 (cuenta congelada) y rango de tarifa en PresupuestoService, sin base de datos.
class PresupuestoServiceTest {

    private static final int ID_PRO = 20;
    private static final int ID_CLIENTE = 10;
    private static final int ID_SOLICITUD = 5;
    private static final int ID_CATEGORIA = 3;
    private static final int ID_VIVIENDA = 8;

    private ConexionFalsa conexion;
    private Profesional pro;
    private Vivienda vivienda;
    private CategoriaServicio categoria;
    private SolicitudAveria solicitud;
    private ProfesionalDAOFake profesionalDAO;
    private PresupuestoDAOFake presupuestoDAO;
    private SolicitudDAOFake solicitudDAO;
    private NotificacionDAOFake notificacionDAO;
    private PresupuestoService service;

    @BeforeEach
    void preparar() {
        conexion = new ConexionFalsa();
        conexion.instalar();

        pro = new Profesional();
        pro.setIdUsuario(ID_PRO);
        pro.setRol(RolUsuario.PROFESIONAL);
        pro.setActivo(true);
        pro.setEstadoCuenta(EstadoCuenta.ACTIVO);
        pro.setTarifaHoraBase(new BigDecimal("40.00"));
        SessionManager.getInstance().iniciarSesion(pro);

        categoria = new CategoriaServicio();
        categoria.setIdCategoria(ID_CATEGORIA);
        categoria.setPorcentajeComision(new BigDecimal("12.50"));
        categoria.setRequiereLicencia(true);

        solicitud = new SolicitudAveria();
        solicitud.setIdSolicitud(ID_SOLICITUD);
        solicitud.setIdCliente(ID_CLIENTE);
        solicitud.setIdCategoria(ID_CATEGORIA);
        solicitud.setTitulo("Fuga en el baño");
        solicitud.setEstado(EstadoSolicitud.SOLICITUD_ABIERTA);
        solicitud.setIdVivienda(ID_VIVIENDA);

        // Como en la demo: profesional y vivienda en la zona 417.
        pro.setCodigoPostalBase("41749");
        vivienda = new Vivienda();
        vivienda.setIdVivienda(ID_VIVIENDA);
        vivienda.setIdCliente(ID_CLIENTE);
        vivienda.setCodigoPostal("41740");
        DaosFalsos.Viviendas viviendaDAO = new DaosFalsos.Viviendas();
        viviendaDAO.poner(vivienda);

        profesionalDAO = new ProfesionalDAOFake();
        presupuestoDAO = new PresupuestoDAOFake();
        solicitudDAO = new SolicitudDAOFake();
        notificacionDAO = new NotificacionDAOFake();
        service = new PresupuestoService(presupuestoDAO, profesionalDAO, new CategoriaDAOFake(), solicitudDAO,
            viviendaDAO, new NotificacionService(notificacionDAO), new AsistenteIAManual());
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
        ConexionFalsa.restaurar();
    }

    // RN-03 -----------------------------------------------------------------

    @Test
    void rn03CalculaImporteYComisionConDosDecimales() {
        // 2,5 h x 40 €/h + 35,50 € = 135,50 €; comisión 12,5 % = 16,9375 -> 16,94 €
        Presupuesto p = service.calcularVistaPrevia(new BigDecimal("2.5"), new BigDecimal("40.00"),
            new BigDecimal("35.50"), ID_CATEGORIA);

        assertEquals(new BigDecimal("135.50"), p.getImporteTotal());
        assertEquals(new BigDecimal("16.94"), p.getComisionPlataforma());
    }

    @Test
    void rn03RedondeaElImporteTotalHaciaArribaEnLaMitad() {
        // 1,25 h x 10,02 €/h = 12,525 -> 12,53 €; comisión 10 % = 1,253 -> 1,25 €
        Presupuesto p = new Presupuesto();
        p.setHorasEstimadas(new BigDecimal("1.25"));
        p.setTarifaHoraAplicada(new BigDecimal("10.02"));
        p.setCosteMateriales(null);
        p.calcularTotales(new BigDecimal("10"));

        assertEquals(new BigDecimal("12.53"), p.getImporteTotal());
        assertEquals(new BigDecimal("1.25"), p.getComisionPlataforma());
    }

    @Test
    void emitirGuardaEnEmitidoConImportesYCaducidadDe72Horas() {
        profesionalDAO.acreditado = true;

        Presupuesto p = service.emitirPresupuesto(new PresupuestoDTO(ID_SOLICITUD, new BigDecimal("3"),
            null, new BigDecimal("20.00"), "Cambio de latiguillo"));

        // Sin tarifa en el formulario se usa la tarifa base del perfil (40 €/h).
        assertEquals(new BigDecimal("40.00"), p.getTarifaHoraAplicada());
        assertEquals(new BigDecimal("140.00"), p.getImporteTotal());
        assertEquals(new BigDecimal("17.50"), p.getComisionPlataforma());
        assertEquals(EstadoPresupuesto.EMITIDO, p.getEstado());
        LocalDateTime esperada = LocalDateTime.now().plusHours(72);
        assertTrue(Math.abs(java.time.Duration.between(esperada.atZone(java.time.ZoneId.systemDefault()), p.getFechaCaducidad().atZone(java.time.ZoneId.systemDefault())).toSeconds()) < 5);

        assertEquals(1, presupuestoDAO.insertados.size());
        assertEquals(EstadoSolicitud.PRESUPUESTADA, solicitudDAO.ultimoEstadoGuardado);
        assertEquals(1, notificacionDAO.enviadas.size());
        assertEquals(ID_CLIENTE, notificacionDAO.enviadas.get(0).getIdUsuario());
        assertEquals(1, conexion.commits);
        assertTrue(conexion.cerrada);
    }

    // RN-01 -----------------------------------------------------------------

    @Test
    void rn01SinAcreditacionValidadaLanzaExcepcionYNoGuarda() {
        profesionalDAO.acreditado = false;

        assertThrows(UnaccreditedProfessionalException.class, () -> service.emitirPresupuesto(dtoValido()));
        assertTrue(presupuestoDAO.insertados.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void rn01CategoriaSinLicenciaNoExigeAcreditacion() {
        profesionalDAO.acreditado = false;
        categoria.setRequiereLicencia(false);

        assertNotNull(service.emitirPresupuesto(dtoValido()));
        assertEquals(1, presupuestoDAO.insertados.size());
    }

    // CU-14: zona de cobertura -----------------------------------------------

    @Test
    void averiaFueraDeZonaNoAdmitePresupuestoYNoGuarda() {
        profesionalDAO.acreditado = true;
        vivienda.setCodigoPostal("28001");

        ValidationException e = assertThrows(ValidationException.class,
            () -> service.emitirPresupuesto(dtoValido()));
        assertTrue(e.getMessage().contains("zona"));
        assertTrue(presupuestoDAO.insertados.isEmpty());
        assertTrue(notificacionDAO.enviadas.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void averiaEnLaMismaZonaConOtroCodigoPostalSeAcepta() {
        profesionalDAO.acreditado = true;
        // 41749 y 41710 comparten el prefijo 417, como los de Juan y Sofía en la demo.
        vivienda.setCodigoPostal("41710");

        assertNotNull(service.emitirPresupuesto(dtoValido()));
        assertEquals(1, presupuestoDAO.insertados.size());
    }

    @Test
    void sinCodigoPostalBaseNoSeFiltraPorZona() {
        profesionalDAO.acreditado = true;
        pro.setCodigoPostalBase(null);
        vivienda.setCodigoPostal("28001");

        assertNotNull(service.emitirPresupuesto(dtoValido()));
    }

    // RN-04: cuenta congelada ------------------------------------------------

    @Test
    void cuentaCongeladaNoEmitePresupuestos() {
        profesionalDAO.acreditado = true;
        pro.setEstadoCuenta(EstadoCuenta.CONGELADO_REVISION);

        assertThrows(AccountFrozenException.class, () -> service.emitirPresupuesto(dtoValido()));
        assertTrue(presupuestoDAO.insertados.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    // Rango de tarifa (0,01 - 500,00) ----------------------------------------

    @Test
    void tarifaFueraDeRangoLanzaInvalidValueRange() {
        profesionalDAO.acreditado = true;

        assertThrows(InvalidValueRangeException.class, () -> service.emitirPresupuesto(
            new PresupuestoDTO(ID_SOLICITUD, BigDecimal.ONE, new BigDecimal("0.00"), BigDecimal.ZERO, null)));
        assertThrows(InvalidValueRangeException.class, () -> service.emitirPresupuesto(
            new PresupuestoDTO(ID_SOLICITUD, BigDecimal.ONE, new BigDecimal("500.01"), BigDecimal.ZERO, null)));
        assertThrows(InvalidValueRangeException.class, () -> service.emitirPresupuesto(
            new PresupuestoDTO(ID_SOLICITUD, BigDecimal.ONE, new BigDecimal("-50"), BigDecimal.ZERO, null)));
        assertTrue(presupuestoDAO.insertados.isEmpty());
    }

    @Test
    void tarifaEnLosLimitesSeAcepta() {
        Presupuesto minimo = service.calcularVistaPrevia(BigDecimal.ONE, new BigDecimal("0.01"), null, ID_CATEGORIA);
        Presupuesto maximo = service.calcularVistaPrevia(BigDecimal.ONE, new BigDecimal("500.00"), null, ID_CATEGORIA);

        assertEquals(new BigDecimal("0.01"), minimo.getImporteTotal());
        assertEquals(new BigDecimal("500.00"), maximo.getImporteTotal());
    }

    @Test
    void horasCeroLanzaInvalidValueRange() {
        assertThrows(InvalidValueRangeException.class,
            () -> service.calcularVistaPrevia(BigDecimal.ZERO, new BigDecimal("40"), null, ID_CATEGORIA));
    }

    @Test
    void presupuestoDuplicadoHaceRollback() {
        profesionalDAO.acreditado = true;
        presupuestoDAO.yaTieneActivo = true;

        assertThrows(ValidationException.class, () -> service.emitirPresupuesto(dtoValido()));
        assertTrue(presupuestoDAO.insertados.isEmpty());
        assertEquals(0, conexion.commits);
        assertTrue(conexion.rollbacks >= 1);
        assertTrue(conexion.cerrada);
    }

    // Casos límite de la sección 1.8 ---------------------------------------------

    @Test
    void cuentaBloqueadaNoEmitePresupuestos() {
        profesionalDAO.acreditado = true;
        pro.setEstadoCuenta(EstadoCuenta.BLOQUEADO);

        assertThrows(AccountFrozenException.class, () -> service.emitirPresupuesto(dtoValido()));
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void horasCeroNegativasONulasAlEmitir() {
        profesionalDAO.acreditado = true;

        assertThrows(InvalidValueRangeException.class, () -> service.emitirPresupuesto(
            new PresupuestoDTO(ID_SOLICITUD, BigDecimal.ZERO, new BigDecimal("40"), BigDecimal.ZERO, null)));
        assertThrows(InvalidValueRangeException.class, () -> service.emitirPresupuesto(
            new PresupuestoDTO(ID_SOLICITUD, new BigDecimal("-1"), new BigDecimal("40"), BigDecimal.ZERO, null)));
        assertThrows(ValidationException.class, () -> service.emitirPresupuesto(
            new PresupuestoDTO(ID_SOLICITUD, null, new BigDecimal("40"), BigDecimal.ZERO, null)));
        assertTrue(presupuestoDAO.insertados.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void materialesNegativosOImporteDesorbitado() {
        profesionalDAO.acreditado = true;

        assertThrows(InvalidValueRangeException.class, () -> service.emitirPresupuesto(
            new PresupuestoDTO(ID_SOLICITUD, BigDecimal.ONE, new BigDecimal("40"), new BigDecimal("-0.01"), null)));
        assertThrows(InvalidValueRangeException.class, () -> service.emitirPresupuesto(
            new PresupuestoDTO(ID_SOLICITUD, BigDecimal.ONE, new BigDecimal("500"), new BigDecimal("999999.99"),
                null)));
        assertThrows(InvalidValueRangeException.class, () -> service.emitirPresupuesto(
            new PresupuestoDTO(ID_SOLICITUD, new BigDecimal("1000"), new BigDecimal("40"), BigDecimal.ZERO, null)));
        assertTrue(presupuestoDAO.insertados.isEmpty());
    }

    @Test
    void datosNulosOSolicitudInexistente() {
        profesionalDAO.acreditado = true;

        assertThrows(ValidationException.class, () -> service.emitirPresupuesto(null));
        assertThrows(com.localrepair.exceptions.EntityNotFoundException.class, () -> service.emitirPresupuesto(
            new PresupuestoDTO(999, BigDecimal.ONE, new BigDecimal("40"), BigDecimal.ZERO, null)));
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void solicitudYaConCitaNoAdmitePresupuestos() {
        profesionalDAO.acreditado = true;
        solicitud.setEstado(EstadoSolicitud.CITA_CONFIRMADA);

        assertThrows(com.localrepair.exceptions.InvalidStateTransitionException.class,
            () -> service.emitirPresupuesto(dtoValido()));
        assertTrue(presupuestoDAO.insertados.isEmpty());
    }

    @Test
    void unClienteNoPuedeEmitirPresupuestos() {
        com.localrepair.models.Usuario cliente = new com.localrepair.models.Usuario();
        cliente.setIdUsuario(ID_CLIENTE);
        cliente.setRol(RolUsuario.CLIENTE);
        SessionManager.getInstance().iniciarSesion(cliente);

        assertThrows(com.localrepair.exceptions.AccessDeniedException.class,
            () -> service.emitirPresupuesto(dtoValido()));
        assertThrows(com.localrepair.exceptions.AccessDeniedException.class,
            () -> service.calcularVistaPrevia(BigDecimal.ONE, BigDecimal.TEN, null, ID_CATEGORIA));
    }

    @Test
    void rn05PresupuestosCaducadosReabrenLaSolicitud() {
        solicitud.setEstado(EstadoSolicitud.PRESUPUESTADA);
        presupuestoDAO.caducados = 2;
        solicitudDAO.presupuestadasSinVigente.add(solicitud);

        assertEquals(2, service.caducarVencidos());

        assertEquals(EstadoSolicitud.SOLICITUD_ABIERTA, solicitudDAO.ultimoEstadoGuardado);
        assertEquals(ID_CLIENTE, notificacionDAO.enviadas.get(0).getIdUsuario());
        assertEquals(1, conexion.commits);
    }

    @Test
    void rn05NoReabreSiEntretantoSeAceptoOtroPresupuesto() {
        // La consulta la dio por presupuestada, pero al bloquearla ya tiene cita.
        solicitud.setEstado(EstadoSolicitud.CITA_CONFIRMADA);
        presupuestoDAO.caducados = 1;
        solicitudDAO.presupuestadasSinVigente.add(solicitud);

        service.caducarVencidos();

        assertEquals(EstadoSolicitud.CITA_CONFIRMADA, solicitud.getEstado());
        assertTrue(notificacionDAO.enviadas.isEmpty());
    }

    private PresupuestoDTO dtoValido() {
        return new PresupuestoDTO(ID_SOLICITUD, new BigDecimal("2"), new BigDecimal("40.00"), BigDecimal.ZERO, null);
    }

    // DAOs falsos en memoria -------------------------------------------------

    private class ProfesionalDAOFake implements ProfesionalDAO {
        boolean acreditado;

        public Optional<Profesional> buscarPorId(int id) { return id == ID_PRO ? Optional.of(pro) : Optional.empty(); }
        public boolean estaAcreditadoEnCategoria(int idProfesional, int idCategoria) { return acreditado; }
        public void insertar(Profesional p) { }
        public void insertar(Profesional p, Connection c) { }
        public boolean actualizar(Profesional p) { return true; }
        public List<Profesional> listar(EstadoCuenta e) { return List.of(); }
        public List<Profesional> listarActivosAcreditadosEnCategoria(int idCategoria) { return List.of(); }
        public boolean actualizarEstadoCuenta(int id, EstadoCuenta e) { return true; }
        public boolean actualizarEstadoCuenta(int id, EstadoCuenta e, Connection c) { return true; }
        public int congelarSiActiva(int id, Connection c) { return 0; }
        public boolean decrementarCancelaciones(int id, Connection c) { return true; }
        public boolean incrementarCancelaciones(int id) { return true; }
        public boolean incrementarCancelaciones(int id, Connection c) { return true; }
        public boolean reiniciarCancelaciones(int id) { return true; }
        public boolean reiniciarCancelaciones(int id, Connection c) { return true; }
        public boolean actualizarPuntuacionMedia(int id, BigDecimal p) { return true; }
        public boolean actualizarPuntuacionMedia(int id, BigDecimal p, Connection c) { return true; }
    }

    private class CategoriaDAOFake implements CategoriaDAO {
        public Optional<CategoriaServicio> buscarPorId(int id) {
            return id == ID_CATEGORIA ? Optional.of(categoria) : Optional.empty();
        }
        public int insertar(CategoriaServicio c) { return 0; }
        public boolean actualizar(CategoriaServicio c) { return true; }
        public boolean eliminarSinAcreditaciones(int id) { return true; }
        public Optional<CategoriaServicio> buscarPorNombre(String nombre) { return Optional.empty(); }
        public List<CategoriaServicio> listar() { return List.of(categoria); }
    }

    private class SolicitudDAOFake implements SolicitudDAO {
        EstadoSolicitud ultimoEstadoGuardado;

        public Optional<SolicitudAveria> buscarPorId(int id) { return buscar(id); }
        public Optional<SolicitudAveria> buscarPorIdParaActualizar(int id, Connection c) { return buscar(id); }
        public boolean actualizarEstado(int id, EstadoSolicitud e, Connection c) {
            ultimoEstadoGuardado = e;
            return true;
        }
        private Optional<SolicitudAveria> buscar(int id) {
            return id == ID_SOLICITUD ? Optional.of(solicitud) : Optional.empty();
        }
        public int insertar(SolicitudAveria s) { return 0; }
        public int insertar(SolicitudAveria s, Connection c) { return 0; }
        public List<SolicitudAveria> listarPorEstado(EstadoSolicitud e) { return List.of(); }
        public List<SolicitudAveria> listarPorCliente(int id) { return List.of(); }
        public List<ResumenMarketplaceDTO> listarAbiertasParaProfesional(FiltroMarketplaceDTO f) { return List.of(); }
        public List<ResumenMarketplaceDTO> listarAbiertasParaProfesional(FiltroMarketplaceDTO f, int id) { return List.of(); }
        final List<SolicitudAveria> presupuestadasSinVigente = new ArrayList<>();
        public List<SolicitudAveria> listarPresupuestadasSinPresupuestoVigente() { return presupuestadasSinVigente; }
        public List<SolicitudAveria> listarFinalizadasAntesDe(LocalDateTime limite) { return List.of(); }
        public List<SolicitudAveria> listarPorEstadoYProfesional(int id, List<EstadoSolicitud> e) { return List.of(); }
        public List<com.localrepair.dto.TrabajoProfesionalDTO> listarTrabajosDeProfesionales(List<Integer> ids) { return List.of(); }
        public boolean actualizarEstado(int id, EstadoSolicitud e) { return true; }
        public List<HistorialViviendaDTO> historialPorVivienda(int id) { return List.of(); }
    }

    private static class PresupuestoDAOFake implements PresupuestoDAO {
        final List<Presupuesto> insertados = new ArrayList<>();
        boolean yaTieneActivo;

        public int insertar(Presupuesto p, Connection c) {
            insertados.add(p);
            p.setIdPresupuesto(insertados.size());
            return p.getIdPresupuesto();
        }
        public boolean existeActivoDeProfesional(int idSolicitud, int idProfesional, Connection c) { return yaTieneActivo; }
        public int insertar(Presupuesto p) { return 0; }
        public Optional<Presupuesto> buscarPorId(int id) { return Optional.empty(); }
        public Optional<Presupuesto> buscarPorIdParaActualizar(int id, Connection c) { return Optional.empty(); }
        public List<Presupuesto> listarPorSolicitud(int id) { return List.of(); }
        public List<PresupuestoConProfesionalDTO> listarPorSolicitudConProfesional(int id) { return List.of(); }
        public boolean existeActivoDeProfesional(int idSolicitud, int idProfesional) { return yaTieneActivo; }
        public int contarVigentesPorSolicitud(int id, Connection c) { return 0; }
        public List<Presupuesto> listarPorProfesional(int id) { return List.of(); }
        public Optional<Presupuesto> buscarAceptadoPorSolicitud(int id) { return Optional.empty(); }
        public Optional<Presupuesto> buscarAceptadoPorSolicitud(int id, Connection c) { return Optional.empty(); }
        public boolean actualizarEstado(int id, EstadoPresupuesto e) { return true; }
        public boolean actualizarEstado(int id, EstadoPresupuesto e, Connection c) { return true; }
        public int rechazarOtros(int idSolicitud, int idAceptado, Connection c) { return 0; }
        int caducados;
        public int marcarCaducados() { return caducados; }
    }

    private static class NotificacionDAOFake implements NotificacionDAO {
        final List<Notificacion> enviadas = new ArrayList<>();

        public int insertar(Notificacion n) { enviadas.add(n); return enviadas.size(); }
        public int insertar(Notificacion n, Connection c) { enviadas.add(n); return enviadas.size(); }
        public List<Notificacion> listarPorUsuario(int id) { return List.of(); }
        public int contarNoLeidas(int id) { return 0; }
        public boolean marcarLeida(int id) { return true; }
        public int marcarTodasLeidas(int id) { return 0; }
    }
}
