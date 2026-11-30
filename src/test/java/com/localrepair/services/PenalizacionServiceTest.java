package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.RolUsuario;
import com.localrepair.models.AuditoriaAdmin;
import com.localrepair.models.Cancelacion;
import com.localrepair.models.Notificacion;
import com.localrepair.models.Profesional;
import com.localrepair.models.Usuario;
import com.localrepair.models.Valoracion;
import com.localrepair.repository.AuditoriaAdminDAO;
import com.localrepair.repository.CancelacionDAO;
import com.localrepair.repository.NotificacionDAO;
import com.localrepair.repository.ProfesionalDAO;
import com.localrepair.repository.UsuarioDAO;
import com.localrepair.repository.ValoracionDAO;

// RN-04: congelación automática por valoraciones bajas o cancelaciones injustificadas, sin base de datos.
class PenalizacionServiceTest {

    private static final int ID_PRO = 20;
    private static final int ID_ADMIN = 1;

    private ConexionFalsa conexion;
    private Profesional pro;
    private final List<Valoracion> valoraciones = new ArrayList<>();
    private final List<Cancelacion> cancelaciones = new ArrayList<>();
    private LocalDateTime ultimaReactivacion;
    private AuditoriaAdminDAOFake auditoriaDAO;
    private NotificacionDAOFake notificacionDAO;
    private PenalizacionService service;

    @BeforeEach
    void preparar() {
        conexion = new ConexionFalsa();
        conexion.instalar();

        pro = new Profesional();
        pro.setIdUsuario(ID_PRO);
        pro.setEstadoCuenta(EstadoCuenta.ACTIVO);
        valoraciones.clear();
        cancelaciones.clear();
        ultimaReactivacion = null;

        auditoriaDAO = new AuditoriaAdminDAOFake();
        notificacionDAO = new NotificacionDAOFake();
        // La tarea programada no se arranca, así que PagoService y PresupuestoService no hacen falta.
        service = new PenalizacionService(new ProfesionalDAOFake(), new ValoracionDAOFake(), new CancelacionDAOFake(),
            auditoriaDAO, new UsuarioDAOFake(), null, new NotificacionService(notificacionDAO), null, null);
    }

    @AfterEach
    void limpiar() {
        com.localrepair.security.SessionManager.getInstance().cerrarSesion();
        ConexionFalsa.restaurar();
    }

    // Valoraciones -----------------------------------------------------------

    @Test
    void tresValoracionesSeguidasBajasCongelan() {
        valorar(1, 1, 1);

        assertTrue(service.evaluarPenalizacionAutomatica(ID_PRO));
        assertEquals(EstadoCuenta.CONGELADO_REVISION, pro.getEstadoCuenta());
        assertEquals(1, auditoriaDAO.insertadas.size());
        assertEquals(PenalizacionService.ACCION_CONGELACION_AUTOMATICA, auditoriaDAO.insertadas.get(0).getAccion());
        // Aviso al profesional y al administrador.
        assertEquals(2, notificacionDAO.enviadas.size());
        assertEquals(1, conexion.commits);
    }

    @Test
    void dosBajasYUnaBuenaNoCongelan() {
        valorar(1, 5, 1);

        assertFalse(service.evaluarPenalizacionAutomatica(ID_PRO));
        assertEquals(EstadoCuenta.ACTIVO, pro.getEstadoCuenta());
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void puntuacionDosNoCuentaComoBaja() {
        // La regla es "inferior a 2.0": un 2 no cuenta.
        valorar(1, 2, 1);

        assertFalse(service.evaluarPenalizacionAutomatica(ID_PRO));
        assertEquals(EstadoCuenta.ACTIVO, pro.getEstadoCuenta());
    }

    @Test
    void menosDeTresValoracionesNoCongelan() {
        valorar(1, 1);

        assertFalse(service.evaluarPenalizacionAutomatica(ID_PRO));
    }

    @Test
    void valoracionesAnterioresALaReactivacionNoCuentan() {
        valorar(1, 1, 1);
        ultimaReactivacion = LocalDateTime.now().plusMinutes(1);

        assertFalse(service.evaluarPenalizacionAutomatica(ID_PRO));
        assertEquals(EstadoCuenta.ACTIVO, pro.getEstadoCuenta());
    }

    // Cancelaciones ----------------------------------------------------------

    @Test
    void dosCancelacionesInjustificadasEnSieteDiasCongelan() {
        cancelar(false, 1);
        cancelar(false, 3);

        assertTrue(service.evaluarPenalizacionAutomatica(ID_PRO));
        assertEquals(EstadoCuenta.CONGELADO_REVISION, pro.getEstadoCuenta());
        assertTrue(auditoriaDAO.insertadas.get(0).getMotivo().contains("cancelaciones"));
    }

    @Test
    void cancelacionesJustificadasNoCuentan() {
        cancelar(true, 1);
        cancelar(true, 2);
        cancelar(false, 3);

        assertFalse(service.evaluarPenalizacionAutomatica(ID_PRO));
        assertEquals(EstadoCuenta.ACTIVO, pro.getEstadoCuenta());
    }

    @Test
    void cancelacionesDeHaceMasDeSieteDiasNoCuentan() {
        cancelar(false, 1);
        cancelar(false, 10);

        assertFalse(service.evaluarPenalizacionAutomatica(ID_PRO));
    }

    @Test
    void cuentaYaCongeladaNoSeVuelveAEvaluar() {
        pro.setEstadoCuenta(EstadoCuenta.CONGELADO_REVISION);
        valorar(1, 1, 1);

        assertFalse(service.evaluarPenalizacionAutomatica(ID_PRO));
        assertTrue(auditoriaDAO.insertadas.isEmpty());
    }

    // Más casos límite de RN-04 -------------------------------------------------

    @Test
    void unaBuenaLaMasRecienteRompeLaRacha() {
        // La más reciente es un 5: las 3 últimas no son todas bajas aunque haya 3 bajas antes.
        valorar(5, 1, 1, 1);

        assertFalse(service.evaluarPenalizacionAutomatica(ID_PRO));
    }

    @Test
    void cuatroBajasSeguidasTambienCongelan() {
        valorar(1, 1, 1, 1);

        assertTrue(service.evaluarPenalizacionAutomatica(ID_PRO));
    }

    @Test
    void unaSolaCancelacionInjustificadaNoBasta() {
        cancelar(false, 1);

        assertFalse(service.evaluarPenalizacionAutomatica(ID_PRO));
        assertEquals(EstadoCuenta.ACTIVO, pro.getEstadoCuenta());
    }

    @Test
    void dosInjustificadasJustoDentroDeLosSieteDiasCongelan() {
        cancelar(false, 0);
        Cancelacion limite = new Cancelacion();
        limite.setIdUsuario(ID_PRO);
        limite.setRolCancela(RolUsuario.PROFESIONAL);
        limite.setFechaCancelacion(LocalDateTime.now().minusDays(7).plusMinutes(5));
        cancelaciones.add(limite);

        assertTrue(service.evaluarPenalizacionAutomatica(ID_PRO));
    }

    @Test
    void cancelacionesDelClienteNoCuentanParaElProfesional() {
        cancelar(false, 1);
        Cancelacion delCliente = new Cancelacion();
        delCliente.setIdUsuario(ID_PRO);
        delCliente.setRolCancela(RolUsuario.CLIENTE);
        delCliente.setFechaCancelacion(LocalDateTime.now().minusDays(1));
        cancelaciones.add(delCliente);

        assertFalse(service.evaluarPenalizacionAutomatica(ID_PRO));
    }

    @Test
    void profesionalInexistenteOBloqueadoNoSeEvalua() {
        assertFalse(service.evaluarPenalizacionAutomatica(999));
        pro.setEstadoCuenta(EstadoCuenta.BLOQUEADO);
        valorar(1, 1, 1);
        assertFalse(service.evaluarPenalizacionAutomatica(ID_PRO));
        assertEquals(EstadoCuenta.BLOQUEADO, pro.getEstadoCuenta());
    }

    // Gestión manual de cuentas (CU-23) ------------------------------------------

    @Test
    void soloElAdministradorGestionaCuentas() {
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        assertThrows(com.localrepair.exceptions.AccessDeniedException.class,
            () -> service.reactivar(ID_PRO, "Revisado"));
        assertThrows(com.localrepair.exceptions.AccessDeniedException.class,
            () -> service.bloquear(ID_PRO, "Mala praxis"));
        com.localrepair.security.SessionManager.getInstance().cerrarSesion();
        assertThrows(com.localrepair.exceptions.AccessDeniedException.class,
            () -> service.congelar(ID_PRO, "Revisión"));
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void reactivarUnaCuentaActivaONoExistente() {
        sesion(ID_ADMIN, RolUsuario.ADMINISTRADOR);

        assertThrows(com.localrepair.exceptions.InvalidStateTransitionException.class,
            () -> service.reactivar(ID_PRO, "Revisado"));
        assertThrows(com.localrepair.exceptions.EntityNotFoundException.class,
            () -> service.reactivar(999, "Revisado"));
    }

    @Test
    void motivoObligatorioYConLimite() {
        sesion(ID_ADMIN, RolUsuario.ADMINISTRADOR);

        assertThrows(com.localrepair.exceptions.ValidationException.class, () -> service.bloquear(ID_PRO, " "));
        assertThrows(com.localrepair.exceptions.ValidationException.class,
            () -> service.bloquear(ID_PRO, "x".repeat(256)));
        assertEquals(EstadoCuenta.ACTIVO, pro.getEstadoCuenta());
    }

    @Test
    void congelarYReactivarPorElAdministrador() {
        sesion(ID_ADMIN, RolUsuario.ADMINISTRADOR);

        service.congelar(ID_PRO, "Quejas de clientes");
        assertEquals(EstadoCuenta.CONGELADO_REVISION, pro.getEstadoCuenta());
        assertThrows(com.localrepair.exceptions.InvalidStateTransitionException.class,
            () -> service.congelar(ID_PRO, "Otra vez"));

        service.reactivar(ID_PRO, "Alegaciones aceptadas");
        assertEquals(EstadoCuenta.ACTIVO, pro.getEstadoCuenta());

        service.bloquear(ID_PRO, "Mala praxis grave");
        assertThrows(com.localrepair.exceptions.InvalidStateTransitionException.class,
            () -> service.bloquear(ID_PRO, "Otra vez"));
    }

    private void sesion(int id, RolUsuario rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setRol(rol);
        u.setActivo(true);
        com.localrepair.security.SessionManager.getInstance().iniciarSesion(u);
    }

    // Valoraciones de la más reciente a la más antigua, una por hora hacia atrás.
    private void valorar(int... puntuaciones) {
        LocalDateTime fecha = LocalDateTime.now();
        for (int p : puntuaciones) {
            Valoracion v = new Valoracion();
            v.setIdProfesional(ID_PRO);
            v.setPuntuacion(p);
            v.setFechaValoracion(fecha);
            valoraciones.add(v);
            fecha = fecha.minusHours(1);
        }
    }

    private void cancelar(boolean justificada, int haceDias) {
        Cancelacion c = new Cancelacion();
        c.setIdUsuario(ID_PRO);
        c.setRolCancela(RolUsuario.PROFESIONAL);
        c.setJustificada(justificada);
        c.setFechaCancelacion(LocalDateTime.now().minusDays(haceDias));
        cancelaciones.add(c);
    }

    // DAOs falsos en memoria -------------------------------------------------

    private class ProfesionalDAOFake implements ProfesionalDAO {
        public Optional<Profesional> buscarPorId(int id) { return id == ID_PRO ? Optional.of(pro) : Optional.empty(); }
        // Igual que el UPDATE real: solo congela si sigue ACTIVO.
        public int congelarSiActiva(int id, Connection c) {
            if (pro.getEstadoCuenta() != EstadoCuenta.ACTIVO) {
                return 0;
            }
            pro.setEstadoCuenta(EstadoCuenta.CONGELADO_REVISION);
            return 1;
        }
        public void insertar(Profesional p) { }
        public void insertar(Profesional p, Connection c) { }
        public boolean actualizar(Profesional p) { return true; }
        public List<Profesional> listar(EstadoCuenta e) { return List.of(pro); }
        public List<Profesional> listarActivosAcreditadosEnCategoria(int idCategoria) { return List.of(); }
        public boolean actualizarEstadoCuenta(int id, EstadoCuenta e) { pro.setEstadoCuenta(e); return true; }
        public boolean actualizarEstadoCuenta(int id, EstadoCuenta e, Connection c) { pro.setEstadoCuenta(e); return true; }
        public boolean decrementarCancelaciones(int id, Connection c) { return true; }
        public boolean incrementarCancelaciones(int id) { return true; }
        public boolean incrementarCancelaciones(int id, Connection c) { return true; }
        public boolean reiniciarCancelaciones(int id) { return true; }
        public boolean reiniciarCancelaciones(int id, Connection c) { return true; }
        public boolean actualizarPuntuacionMedia(int id, BigDecimal p) { return true; }
        public boolean actualizarPuntuacionMedia(int id, BigDecimal p, Connection c) { return true; }
        public boolean estaAcreditadoEnCategoria(int idProfesional, int idCategoria) { return true; }
    }

    private class ValoracionDAOFake implements ValoracionDAO {
        // Las n más recientes (la lista ya está de más reciente a más antigua).
        public List<Valoracion> ultimasDelProfesional(int id, int n) {
            return valoraciones.subList(0, Math.min(n, valoraciones.size()));
        }
        public int insertar(Valoracion v) { return 0; }
        public int insertar(Valoracion v, Connection c) { return 0; }
        public List<Valoracion> listarPorProfesional(int id) { return valoraciones; }
        public List<Valoracion> listarPorCliente(int id) { return List.of(); }
        public boolean existePorSolicitud(int id) { return false; }
        public BigDecimal promedioDelProfesional(int id) { return BigDecimal.ZERO; }
        public BigDecimal promedioDelProfesional(int id, Connection c) { return BigDecimal.ZERO; }
    }

    private class CancelacionDAOFake implements CancelacionDAO {
        // Misma condición que la consulta SQL real: del profesional, injustificadas y desde la fecha dada.
        public int contarInjustificadasProfesionalDesde(int id, LocalDateTime desde) {
            int total = 0;
            for (Cancelacion c : cancelaciones) {
                if (c.getIdUsuario() == id && c.getRolCancela() == RolUsuario.PROFESIONAL && !c.isJustificada()
                    && !c.getFechaCancelacion().isBefore(desde)) {
                    total++;
                }
            }
            return total;
        }
        public int contarInjustificadasProfesionalDesde(int id, LocalDateTime desde, Connection c) {
            return contarInjustificadasProfesionalDesde(id, desde);
        }
        public int insertar(Cancelacion c, Connection conn) { return 0; }
        public List<Cancelacion> listarPorSolicitud(int id) { return List.of(); }
        public Optional<Cancelacion> buscarPorId(int id) { return Optional.empty(); }
        public List<Cancelacion> listarPorProfesional(int id, int limite) { return cancelaciones; }
        public boolean actualizarJustificada(int id, boolean justificada, Connection c) { return true; }
    }

    private class AuditoriaAdminDAOFake implements AuditoriaAdminDAO {
        final List<AuditoriaAdmin> insertadas = new ArrayList<>();

        public int insertar(AuditoriaAdmin a) { insertadas.add(a); return insertadas.size(); }
        public int insertar(AuditoriaAdmin a, Connection c) { insertadas.add(a); return insertadas.size(); }
        public List<AuditoriaAdmin> listar(int limite) { return insertadas; }
        public Optional<LocalDateTime> ultimaFechaAccion(int id, String accion) {
            return PenalizacionService.ACCION_REACTIVACION.equals(accion)
                ? Optional.ofNullable(ultimaReactivacion) : Optional.empty();
        }
    }

    private static class UsuarioDAOFake implements UsuarioDAO {
        public List<Usuario> listarPorRol(RolUsuario rol) {
            Usuario admin = new Usuario();
            admin.setIdUsuario(ID_ADMIN);
            admin.setRol(RolUsuario.ADMINISTRADOR);
            return rol == RolUsuario.ADMINISTRADOR ? List.of(admin) : List.of();
        }
        public int insertar(Usuario u) { return 0; }
        public int insertar(Usuario u, Connection c) { return 0; }
        public Optional<Usuario> buscarPorEmail(String email) { return Optional.empty(); }
        public Optional<Usuario> buscarPorId(int id) { return Optional.empty(); }
        public boolean existeEmail(String email) { return false; }
        public boolean existeNif(String nif) { return false; }
        public List<Usuario> listar() { return List.of(); }
        public boolean actualizarActivo(int id, boolean activo) { return true; }
        public boolean actualizarActivo(int id, boolean activo, Connection c) { return true; }
        public boolean actualizarPassword(int id, String hash) { return true; }
        public boolean actualizarDatos(Usuario u) { return true; }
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
