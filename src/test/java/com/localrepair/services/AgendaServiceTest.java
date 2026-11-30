package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.localrepair.dto.FiltroMarketplaceDTO;
import com.localrepair.dto.HistorialViviendaDTO;
import com.localrepair.dto.PresupuestoConProfesionalDTO;
import com.localrepair.dto.ResumenMarketplaceDTO;
import com.localrepair.enums.EstadoCita;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.AccountFrozenException;
import com.localrepair.exceptions.AgendaConflictException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.Cita;
import com.localrepair.models.Notificacion;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.Profesional;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.repository.CitaDAO;
import com.localrepair.repository.NotificacionDAO;
import com.localrepair.repository.PresupuestoDAO;
import com.localrepair.repository.ProfesionalDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.security.SessionManager;

// RN-02 (sin solapamientos), reserva correcta y presupuesto caducado (RN-05) en AgendaService, sin base de datos.
class AgendaServiceTest {

    private static final int ID_CLIENTE = 10;
    private static final int ID_PRO = 20;
    private static final int ID_SOLICITUD = 5;
    private static final int ID_PRESUPUESTO = 7;

    // Mañana de 10:00 a 12:00: siempre en el futuro y dentro de la jornada.
    private static final LocalDate FECHA = LocalDate.now().plusDays(1);
    private static final LocalTime INICIO = LocalTime.of(10, 0);
    private static final LocalTime FIN = LocalTime.of(12, 0);

    private ConexionFalsa conexion;
    private SolicitudAveria solicitud;
    private Presupuesto presupuesto;
    private Profesional pro;
    private CitaDAOFake citaDAO;
    private PresupuestoDAOFake presupuestoDAO;
    private SolicitudDAOFake solicitudDAO;
    private NotificacionDAOFake notificacionDAO;
    private AgendaService service;

    @BeforeEach
    void preparar() {
        conexion = new ConexionFalsa();
        conexion.instalar();

        Usuario cliente = new Usuario();
        cliente.setIdUsuario(ID_CLIENTE);
        cliente.setRol(RolUsuario.CLIENTE);
        cliente.setActivo(true);
        SessionManager.getInstance().iniciarSesion(cliente);

        solicitud = new SolicitudAveria();
        solicitud.setIdSolicitud(ID_SOLICITUD);
        solicitud.setIdCliente(ID_CLIENTE);
        solicitud.setTitulo("Enchufe quemado");
        solicitud.setEstado(EstadoSolicitud.PRESUPUESTADA);

        presupuesto = new Presupuesto();
        presupuesto.setIdPresupuesto(ID_PRESUPUESTO);
        presupuesto.setIdSolicitud(ID_SOLICITUD);
        presupuesto.setIdProfesional(ID_PRO);
        presupuesto.setImporteTotal(new BigDecimal("80.00"));
        presupuesto.setEstado(EstadoPresupuesto.EMITIDO);
        presupuesto.setFechaCaducidad(LocalDateTime.now().plusHours(48));

        pro = new Profesional();
        pro.setIdUsuario(ID_PRO);
        pro.setEstadoCuenta(EstadoCuenta.ACTIVO);

        citaDAO = new CitaDAOFake();
        presupuestoDAO = new PresupuestoDAOFake();
        solicitudDAO = new SolicitudDAOFake();
        notificacionDAO = new NotificacionDAOFake();
        service = new AgendaService(citaDAO, presupuestoDAO, solicitudDAO, new ProfesionalDAOFake(),
            new NotificacionService(notificacionDAO));
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
        ConexionFalsa.restaurar();
    }

    @Test
    void reservaCorrectaConfirmaLaTransaccion() {
        Cita cita = service.reservarCita(ID_PRESUPUESTO, FECHA, INICIO, FIN);

        assertEquals(ID_PRO, cita.getIdProfesional());
        assertEquals(ID_CLIENTE, cita.getIdCliente());
        assertEquals(FECHA, cita.getFechaIntervencion());
        assertEquals(1, citaDAO.guardadas.size());
        assertEquals(EstadoPresupuesto.ACEPTADO, presupuestoDAO.estados.get(ID_PRESUPUESTO));
        assertTrue(presupuestoDAO.otrosRechazados);
        assertEquals(EstadoSolicitud.CITA_CONFIRMADA, solicitudDAO.ultimoEstadoGuardado);
        // Aviso prioritario al profesional.
        assertEquals(ID_PRO, notificacionDAO.enviadas.get(0).getIdUsuario());
        assertEquals(1, conexion.commits);
        assertEquals(0, conexion.rollbacks);
        assertTrue(conexion.cerrada);
    }

    @Test
    void rn02SolapamientoLanzaConflictoYHaceRollback() {
        citaDAO.haySolapamiento = true;

        AgendaConflictException e = assertThrows(AgendaConflictException.class,
            () -> service.reservarCita(ID_PRESUPUESTO, FECHA, INICIO, FIN));

        assertTrue(e.getMessage().contains("ya no está disponible"));
        assertEquals(0, conexion.commits);
        assertTrue(conexion.rollbacks >= 1);
        assertTrue(conexion.cerrada);
        // No se llega a guardar nada.
        assertTrue(citaDAO.guardadas.isEmpty());
        assertNull(presupuestoDAO.estados.get(ID_PRESUPUESTO));
        assertNull(solicitudDAO.ultimoEstadoGuardado);
        assertTrue(notificacionDAO.enviadas.isEmpty());
    }

    @Test
    void presupuestoCaducadoLanzaValidationYSeMarcaCaducado() {
        presupuesto.setFechaCaducidad(LocalDateTime.now().minusHours(1));

        assertThrows(ValidationException.class, () -> service.reservarCita(ID_PRESUPUESTO, FECHA, INICIO, FIN));

        assertEquals(EstadoPresupuesto.CADUCADO, presupuestoDAO.estados.get(ID_PRESUPUESTO));
        assertEquals(0, conexion.abiertas);
        assertTrue(citaDAO.guardadas.isEmpty());
    }

    @Test
    void profesionalCongeladoNoAceptaTrabajosNuevos() {
        pro.setEstadoCuenta(EstadoCuenta.CONGELADO_REVISION);

        assertThrows(AccountFrozenException.class, () -> service.reservarCita(ID_PRESUPUESTO, FECHA, INICIO, FIN));
        assertEquals(0, conexion.commits);
        assertTrue(conexion.rollbacks >= 1);
        assertTrue(citaDAO.guardadas.isEmpty());
    }

    @Test
    void franjaInvalidaSeRechazaAntesDeAbrirTransaccion() {
        // Fin antes que inicio y cita fuera de la jornada.
        assertThrows(ValidationException.class,
            () -> service.reservarCita(ID_PRESUPUESTO, FECHA, LocalTime.of(12, 0), LocalTime.of(10, 0)));
        assertThrows(ValidationException.class,
            () -> service.reservarCita(ID_PRESUPUESTO, FECHA, LocalTime.of(19, 0), LocalTime.of(21, 0)));
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void miAgendaMesSoloParaProfesionales() {
        // La sesión de preparar() es de un cliente.
        assertThrows(AccessDeniedException.class, () -> service.miAgendaMes(YearMonth.of(2026, 12)));
        assertEquals(0, citaDAO.consultasEntre);
    }

    @Test
    void miAgendaMesTraeLasCitasDelMesEnUnaConsulta() {
        Usuario profesional = new Usuario();
        profesional.setIdUsuario(ID_PRO);
        profesional.setRol(RolUsuario.PROFESIONAL);
        profesional.setActivo(true);
        SessionManager.getInstance().iniciarSesion(profesional);
        Cita cita = new Cita();
        cita.setFechaIntervencion(LocalDate.of(2026, 2, 10));
        citaDAO.citasMes.add(cita);

        List<Cita> citas = service.miAgendaMes(YearMonth.of(2026, 2));

        assertEquals(1, citas.size());
        assertEquals(1, citaDAO.consultasEntre);
        assertEquals(ID_PRO, citaDAO.idConsultado);
        assertEquals(LocalDate.of(2026, 2, 1), citaDAO.desdeConsultado);
        assertEquals(LocalDate.of(2026, 2, 28), citaDAO.hastaConsultado);
    }

    // RN-02: solapamiento exacto, parcial y contiguo --------------------------

    @Test
    void rn02MismaFranjaExactaSeRechaza() {
        citaDAO.existentes.add(citaReservada(INICIO, FIN));

        assertThrows(AgendaConflictException.class, () -> service.reservarCita(ID_PRESUPUESTO, FECHA, INICIO, FIN));
        assertEquals(0, conexion.commits);
    }

    @Test
    void rn02SolapamientoParcialSeRechaza() {
        // Reservada de 11:00 a 13:00; se pide de 10:00 a 12:00.
        citaDAO.existentes.add(citaReservada(LocalTime.of(11, 0), LocalTime.of(13, 0)));
        assertThrows(AgendaConflictException.class, () -> service.reservarCita(ID_PRESUPUESTO, FECHA, INICIO, FIN));

        // Reservada de 10:30 a 11:00, dentro de la pedida.
        citaDAO.existentes.clear();
        citaDAO.existentes.add(citaReservada(LocalTime.of(10, 30), LocalTime.of(11, 0)));
        assertThrows(AgendaConflictException.class, () -> service.reservarCita(ID_PRESUPUESTO, FECHA, INICIO, FIN));

        // Reservada de 9:00 a 14:00, que envuelve a la pedida.
        citaDAO.existentes.clear();
        citaDAO.existentes.add(citaReservada(LocalTime.of(9, 0), LocalTime.of(14, 0)));
        assertThrows(AgendaConflictException.class, () -> service.reservarCita(ID_PRESUPUESTO, FECHA, INICIO, FIN));
        assertTrue(citaDAO.guardadas.isEmpty());
    }

    @Test
    void rn02FranjaContiguaSePermite() {
        // Termina justo cuando empieza la nueva (12:00) y empieza justo cuando acaba (10:00).
        citaDAO.existentes.add(citaReservada(LocalTime.of(8, 0), INICIO));
        citaDAO.existentes.add(citaReservada(FIN, LocalTime.of(14, 0)));

        Cita cita = service.reservarCita(ID_PRESUPUESTO, FECHA, INICIO, FIN);

        assertEquals(INICIO, cita.getHoraInicio());
        assertEquals(1, conexion.commits);
    }

    @Test
    void rn02UnaCitaCanceladaNoOcupaLaFranja() {
        Cita cancelada = citaReservada(INICIO, FIN);
        cancelada.setEstado(EstadoCita.CANCELADA);
        citaDAO.existentes.add(cancelada);

        service.reservarCita(ID_PRESUPUESTO, FECHA, INICIO, FIN);

        assertEquals(1, citaDAO.guardadas.size());
    }

    @Test
    void franjasLibresMarcaOcupadasLasQueChocanYLibresLasContiguas() {
        citaDAO.existentes.add(citaReservada(LocalTime.of(10, 30), LocalTime.of(12, 0)));

        List<com.localrepair.dto.FranjaDTO> franjas = service.franjasLibres(ID_PRO, FECHA);

        assertEquals(12, franjas.size());
        assertTrue(franja(franjas, 9).libre());
        assertTrue(!franja(franjas, 10).libre());
        assertTrue(!franja(franjas, 11).libre());
        assertTrue(franja(franjas, 12).libre());
    }

    @Test
    void franjasDeUnDiaPasadoEstanTodasOcupadas() {
        List<com.localrepair.dto.FranjaDTO> franjas = service.franjasLibres(ID_PRO, LocalDate.now().minusDays(1));

        assertTrue(franjas.stream().noneMatch(com.localrepair.dto.FranjaDTO::libre));
        assertThrows(ValidationException.class, () -> service.franjasLibres(ID_PRO, null));
    }

    // Otros casos límite de la reserva ----------------------------------------

    @Test
    void duracionYDatosNulosFueraDeNorma() {
        assertThrows(ValidationException.class,
            () -> service.reservarCita(ID_PRESUPUESTO, FECHA, LocalTime.of(10, 0), LocalTime.of(10, 30)));
        assertThrows(ValidationException.class,
            () -> service.reservarCita(ID_PRESUPUESTO, FECHA, LocalTime.of(8, 0), LocalTime.of(17, 0)));
        assertThrows(ValidationException.class,
            () -> service.reservarCita(ID_PRESUPUESTO, FECHA, INICIO, INICIO));
        assertThrows(ValidationException.class, () -> service.reservarCita(ID_PRESUPUESTO, null, INICIO, FIN));
        assertThrows(ValidationException.class, () -> service.reservarCita(ID_PRESUPUESTO, FECHA, null, FIN));
        assertThrows(ValidationException.class,
            () -> service.reservarCita(ID_PRESUPUESTO, LocalDate.now().minusDays(1), INICIO, FIN));
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void limitesDeJornadaYDuracionSeAceptan() {
        // De 08:00 a 16:00 son justo 8 horas dentro de la jornada.
        Cita cita = service.reservarCita(ID_PRESUPUESTO, FECHA, LocalTime.of(8, 0), LocalTime.of(16, 0));

        assertEquals(LocalTime.of(16, 0), cita.getHoraFin());
    }

    @Test
    void presupuestoInexistenteOYaAceptado() {
        assertThrows(com.localrepair.exceptions.EntityNotFoundException.class,
            () -> service.reservarCita(999, FECHA, INICIO, FIN));

        presupuesto.setEstado(EstadoPresupuesto.ACEPTADO);
        assertThrows(com.localrepair.exceptions.InvalidStateTransitionException.class,
            () -> service.reservarCita(ID_PRESUPUESTO, FECHA, INICIO, FIN));
        presupuesto.setEstado(EstadoPresupuesto.RECHAZADO);
        assertThrows(com.localrepair.exceptions.InvalidStateTransitionException.class,
            () -> service.reservarCita(ID_PRESUPUESTO, FECHA, INICIO, FIN));
        assertTrue(citaDAO.guardadas.isEmpty());
    }

    @Test
    void otroClienteNoReservaElPresupuestoAjeno() {
        Usuario otro = new Usuario();
        otro.setIdUsuario(11);
        otro.setRol(RolUsuario.CLIENTE);
        SessionManager.getInstance().iniciarSesion(otro);

        assertThrows(AccessDeniedException.class, () -> service.reservarCita(ID_PRESUPUESTO, FECHA, INICIO, FIN));
        assertTrue(conexion.rollbacks >= 1);
        assertTrue(citaDAO.guardadas.isEmpty());
    }

    @Test
    void unProfesionalNoReservaCitas() {
        Usuario profesional = new Usuario();
        profesional.setIdUsuario(ID_PRO);
        profesional.setRol(RolUsuario.PROFESIONAL);
        SessionManager.getInstance().iniciarSesion(profesional);

        assertThrows(AccessDeniedException.class, () -> service.reservarCita(ID_PRESUPUESTO, FECHA, INICIO, FIN));
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void profesionalBloqueadoNoRecibeCitas() {
        pro.setEstadoCuenta(EstadoCuenta.BLOQUEADO);

        assertThrows(AccountFrozenException.class, () -> service.reservarCita(ID_PRESUPUESTO, FECHA, INICIO, FIN));
    }

    private Cita citaReservada(LocalTime inicio, LocalTime fin) {
        Cita c = new Cita();
        c.setIdProfesional(ID_PRO);
        c.setFechaIntervencion(FECHA);
        c.setHoraInicio(inicio);
        c.setHoraFin(fin);
        c.setEstado(EstadoCita.PROGRAMADA);
        return c;
    }

    private static com.localrepair.dto.FranjaDTO franja(List<com.localrepair.dto.FranjaDTO> franjas, int hora) {
        return franjas.stream().filter(f -> f.inicio().getHour() == hora).findFirst().orElseThrow();
    }

    // DAOs falsos en memoria -------------------------------------------------

    private static class CitaDAOFake implements CitaDAO {
        boolean haySolapamiento;
        final List<Cita> guardadas = new ArrayList<>();

        // Citas ya reservadas. Se comprueban con la misma condición que la consulta real:
        // mismo profesional y día, no CANCELADA, inicio < hora_fin AND fin > hora_inicio.
        final List<Cita> existentes = new ArrayList<>();

        public boolean existeSolapamiento(int id, LocalDate f, LocalTime i, LocalTime fn, Connection c) {
            for (Cita cita : existentes) {
                if (cita.getIdProfesional() == id && f.equals(cita.getFechaIntervencion())
                    && cita.getEstado() != EstadoCita.CANCELADA
                    && i.isBefore(cita.getHoraFin()) && fn.isAfter(cita.getHoraInicio())) {
                    return true;
                }
            }
            return haySolapamiento;
        }
        public int guardarConTransaccion(Cita cita, Connection c) {
            guardadas.add(cita);
            cita.setIdCita(guardadas.size());
            return cita.getIdCita();
        }
        public boolean existeSolapamientoExcluyendo(int id, LocalDate f, LocalTime i, LocalTime fn, int ex,
                                                    Connection c) { return haySolapamiento; }
        public Optional<Cita> buscarPorId(int id) { return Optional.empty(); }
        public Optional<Cita> buscarPorPresupuesto(int id) { return Optional.empty(); }
        public Optional<Cita> buscarPorPresupuesto(int id, Connection c) { return Optional.empty(); }
        public List<Cita> listarPorProfesional(int id, LocalDate f) { return existentes; }
        int consultasEntre;
        int idConsultado;
        LocalDate desdeConsultado;
        LocalDate hastaConsultado;
        final List<Cita> citasMes = new ArrayList<>();

        public List<Cita> listarPorProfesionalEntre(int id, LocalDate d, LocalDate h) {
            consultasEntre++;
            idConsultado = id;
            desdeConsultado = d;
            hastaConsultado = h;
            return citasMes;
        }
        public List<Cita> listarPorCliente(int id) { return List.of(); }
        public boolean actualizarEstado(int id, EstadoCita e) { return true; }
        public boolean actualizarEstado(int id, EstadoCita e, Connection c) { return true; }
        public boolean actualizarFechaHora(int id, LocalDate f, LocalTime i, LocalTime fn, Connection c) { return true; }
    }

    private class PresupuestoDAOFake implements PresupuestoDAO {
        // Estados guardados por id (solo los que el servicio ha cambiado).
        final Map<Integer, EstadoPresupuesto> estados = new HashMap<>();
        boolean otrosRechazados;

        public Optional<Presupuesto> buscarPorId(int id) { return buscar(id); }
        public Optional<Presupuesto> buscarPorIdParaActualizar(int id, Connection c) { return buscar(id); }
        public boolean actualizarEstado(int id, EstadoPresupuesto e) { estados.put(id, e); return true; }
        public boolean actualizarEstado(int id, EstadoPresupuesto e, Connection c) { estados.put(id, e); return true; }
        public int rechazarOtros(int idSolicitud, int idAceptado, Connection c) { otrosRechazados = true; return 1; }
        private Optional<Presupuesto> buscar(int id) {
            return id == ID_PRESUPUESTO ? Optional.of(presupuesto) : Optional.empty();
        }
        public int insertar(Presupuesto p) { return 0; }
        public int insertar(Presupuesto p, Connection c) { return 0; }
        public List<Presupuesto> listarPorSolicitud(int id) { return List.of(); }
        public List<PresupuestoConProfesionalDTO> listarPorSolicitudConProfesional(int id) { return List.of(); }
        public boolean existeActivoDeProfesional(int idSolicitud, int idProfesional) { return false; }
        public boolean existeActivoDeProfesional(int idSolicitud, int idProfesional, Connection c) { return false; }
        public int contarVigentesPorSolicitud(int id, Connection c) { return 0; }
        public List<Presupuesto> listarPorProfesional(int id) { return List.of(); }
        public Optional<Presupuesto> buscarAceptadoPorSolicitud(int id) { return Optional.empty(); }
        public Optional<Presupuesto> buscarAceptadoPorSolicitud(int id, Connection c) { return Optional.empty(); }
        public int marcarCaducados() { return 0; }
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
        public List<SolicitudAveria> listarPresupuestadasSinPresupuestoVigente() { return List.of(); }
        public List<SolicitudAveria> listarFinalizadasAntesDe(LocalDateTime limite) { return List.of(); }
        public List<SolicitudAveria> listarPorEstadoYProfesional(int id, List<EstadoSolicitud> e) { return List.of(); }
        public List<com.localrepair.dto.TrabajoProfesionalDTO> listarTrabajosDeProfesionales(List<Integer> ids) { return List.of(); }
        public boolean actualizarEstado(int id, EstadoSolicitud e) { ultimoEstadoGuardado = e; return true; }
        public List<HistorialViviendaDTO> historialPorVivienda(int id) { return List.of(); }
    }

    private class ProfesionalDAOFake implements ProfesionalDAO {
        public Optional<Profesional> buscarPorId(int id) { return id == ID_PRO ? Optional.of(pro) : Optional.empty(); }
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
        public boolean estaAcreditadoEnCategoria(int idProfesional, int idCategoria) { return true; }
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
