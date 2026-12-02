package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.localrepair.dto.AcreditacionPendienteDTO;
import com.localrepair.enums.EstadoValidacion;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.AcreditacionProfesional;
import com.localrepair.models.AuditoriaAdmin;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Notificacion;
import com.localrepair.models.Usuario;
import com.localrepair.repository.AcreditacionDAO;
import com.localrepair.security.SessionManager;

// CU-21 E-01: el administrador no puede ver el documento y pide al profesional que lo reenvíe.
class AcreditacionReenvioTest {

    private static final int ID_ACREDITACION = 4;
    private static final int ID_PROFESIONAL = 20;

    private Acreditaciones acreditacionDAO;
    private DaosFalsos.AuditoriasAdmin auditoriaDAO;
    private DaosFalsos.Notificaciones notificacionDAO;
    private ConexionFalsa conexion;
    private AcreditacionService service;

    @BeforeEach
    void preparar() {
        conexion = new ConexionFalsa();
        conexion.instalar();
        sesion(RolUsuario.ADMINISTRADOR);

        CategoriaServicio categoria = new CategoriaServicio();
        categoria.setIdCategoria(3);
        categoria.setNombreCategoria("Fontanería");
        DaosFalsos.Categorias categoriaDAO = new DaosFalsos.Categorias();
        categoriaDAO.poner(categoria);

        acreditacionDAO = new Acreditaciones();
        acreditacionDAO.poner(acreditacion(EstadoValidacion.PENDIENTE));
        auditoriaDAO = new DaosFalsos.AuditoriasAdmin();
        notificacionDAO = new DaosFalsos.Notificaciones();
        service = new AcreditacionService(acreditacionDAO, categoriaDAO, auditoriaDAO,
            new NotificacionService(notificacionDAO));
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
        ConexionFalsa.restaurar();
    }

    @Test
    void sinRolAdministradorNoSePuede() {
        for (RolUsuario rol : List.of(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL)) {
            sesion(rol);
            assertThrows(AccessDeniedException.class, () -> service.pedirReenvio(ID_ACREDITACION, "Ilegible"));
        }
        SessionManager.getInstance().cerrarSesion();
        assertThrows(AccessDeniedException.class, () -> service.pedirReenvio(ID_ACREDITACION, "Ilegible"));
        assertTrue(notificacionDAO.enviadas.isEmpty());
        assertTrue(auditoriaDAO.insertadas.isEmpty());
    }

    @Test
    void motivoVacioNoSePermite() {
        assertThrows(ValidationException.class, () -> service.pedirReenvio(ID_ACREDITACION, "   "));
        assertThrows(ValidationException.class, () -> service.pedirReenvio(ID_ACREDITACION, null));
        assertTrue(notificacionDAO.enviadas.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void acreditacionYaRevisadaNoSePuedePedir() {
        acreditacionDAO.poner(acreditacion(EstadoValidacion.VALIDADO));
        assertThrows(ValidationException.class, () -> service.pedirReenvio(ID_ACREDITACION, "Ilegible"));

        acreditacionDAO.poner(acreditacion(EstadoValidacion.RECHAZADO));
        assertThrows(ValidationException.class, () -> service.pedirReenvio(ID_ACREDITACION, "Ilegible"));
        assertTrue(notificacionDAO.enviadas.isEmpty());
    }

    @Test
    void avisaAlProfesionalYDejaLaAcreditacionPendiente() {
        service.pedirReenvio(ID_ACREDITACION, "  El PDF está en blanco  ");

        assertEquals(1, notificacionDAO.enviadas.size());
        Notificacion n = notificacionDAO.enviadas.get(0);
        assertEquals(ID_PROFESIONAL, n.getIdUsuario());
        assertTrue(n.getMensaje().contains("El PDF está en blanco"));
        assertTrue(n.getMensaje().contains("Fontanería"));

        assertEquals(1, auditoriaDAO.insertadas.size());
        AuditoriaAdmin a = auditoriaDAO.insertadas.get(0);
        assertEquals("PEDIR_REENVIO_ACREDITACION", a.getAccion());
        assertEquals("El PDF está en blanco", a.getMotivo());
        assertEquals(ID_PROFESIONAL, a.getIdUsuarioAfectado());

        assertEquals(0, acreditacionDAO.cambiosDeEstado);
        assertEquals(EstadoValidacion.PENDIENTE,
            acreditacionDAO.buscarPorId(ID_ACREDITACION).orElseThrow().getEstadoValidacion());
        assertEquals(1, conexion.commits);
        assertTrue(conexion.cerrada);
    }

    @Test
    void motivoDemasiadoLargoNoSePermite() {
        String largo = "a".repeat(201);
        ValidationException e = assertThrows(ValidationException.class,
            () -> service.pedirReenvio(ID_ACREDITACION, largo));
        assertEquals("El motivo es demasiado largo. Máximo 200 caracteres.", e.getMessage());
        assertThrows(ValidationException.class, () -> service.rechazar(ID_ACREDITACION, largo));
        assertTrue(notificacionDAO.enviadas.isEmpty());
        assertTrue(auditoriaDAO.insertadas.isEmpty());
        assertEquals(0, conexion.abiertas);

        service.pedirReenvio(ID_ACREDITACION, "a".repeat(200));
        assertEquals(1, notificacionDAO.enviadas.size());
    }

    @Test
    void siFallaLaAuditoriaHaceRollbackYCierraLaConexion() {
        DaosFalsos.AuditoriasAdmin rota = new DaosFalsos.AuditoriasAdmin() {
            @Override
            public int insertar(AuditoriaAdmin a, Connection c) {
                throw new IllegalStateException("fallo simulado");
            }
        };
        AcreditacionService s = servicioCon(rota, notificacionDAO);
        assertThrows(LocalRepairException.class, () -> s.pedirReenvio(ID_ACREDITACION, "Ilegible"));
        // cerrar() repite el rollback si no hubo commit, por eso se comprueba "al menos uno".
        assertTrue(conexion.rollbacks >= 1);
        assertEquals(0, conexion.commits);
        assertTrue(conexion.cerrada);
        assertTrue(notificacionDAO.enviadas.isEmpty());
    }

    @Test
    void siFallaLaNotificacionHaceRollbackYCierraLaConexion() {
        DaosFalsos.Notificaciones rota = new DaosFalsos.Notificaciones() {
            @Override
            public int insertar(Notificacion n, Connection c) {
                throw new IllegalStateException("fallo simulado");
            }
        };
        AcreditacionService s = servicioCon(auditoriaDAO, rota);
        assertThrows(LocalRepairException.class, () -> s.pedirReenvio(ID_ACREDITACION, "Ilegible"));
        assertTrue(conexion.rollbacks >= 1);
        assertEquals(0, conexion.commits);
        assertTrue(conexion.cerrada);
    }

    private AcreditacionService servicioCon(DaosFalsos.AuditoriasAdmin auditorias, DaosFalsos.Notificaciones notis) {
        CategoriaServicio categoria = new CategoriaServicio();
        categoria.setIdCategoria(3);
        categoria.setNombreCategoria("Fontanería");
        DaosFalsos.Categorias categoriaDAO = new DaosFalsos.Categorias();
        categoriaDAO.poner(categoria);
        return new AcreditacionService(acreditacionDAO, categoriaDAO, auditorias, new NotificacionService(notis));
    }

    private AcreditacionProfesional acreditacion(EstadoValidacion estado) {
        AcreditacionProfesional a = new AcreditacionProfesional();
        a.setIdAcreditacion(ID_ACREDITACION);
        a.setIdProfesional(ID_PROFESIONAL);
        a.setIdCategoria(3);
        a.setNumeroLicencia("LIC-1");
        a.setDocumentoUrl("uploads/licencias/no-existe.pdf");
        a.setEstadoValidacion(estado);
        return a;
    }

    private void sesion(RolUsuario rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(1);
        u.setRol(rol);
        u.setActivo(true);
        SessionManager.getInstance().iniciarSesion(u);
    }

    private static class Acreditaciones implements AcreditacionDAO {
        final Map<Integer, AcreditacionProfesional> filas = new HashMap<>();
        int cambiosDeEstado;

        void poner(AcreditacionProfesional a) { filas.put(a.getIdAcreditacion(), a); }

        public int insertar(AcreditacionProfesional a) { poner(a); return a.getIdAcreditacion(); }
        public Optional<AcreditacionProfesional> buscarPorId(int id) { return Optional.ofNullable(filas.get(id)); }
        public List<AcreditacionPendienteDTO> listarPendientes() { return List.of(); }
        public List<AcreditacionProfesional> listarPorProfesional(int id) { return List.of(); }
        public Optional<AcreditacionProfesional> buscarPorProfesionalYCategoria(int idPro, int idCat) {
            return Optional.empty();
        }
        public boolean actualizarEstado(int id, EstadoValidacion e, String motivo, int idAdmin) {
            cambiosDeEstado++;
            return true;
        }
        public boolean actualizarEstado(int id, EstadoValidacion e, String motivo, int idAdmin, Connection c) {
            return actualizarEstado(id, e, motivo, idAdmin);
        }
        public boolean actualizarDocumento(int id, String numero, String url) { return true; }
    }
}
