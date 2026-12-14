package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.localrepair.enums.EstadoValidacion;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.AcreditacionProfesional;
import com.localrepair.models.AuditoriaAdmin;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Notificacion;
import com.localrepair.models.Usuario;
import com.localrepair.repository.AcreditacionDAO;
import com.localrepair.repository.AuditoriaAdminDAO;
import com.localrepair.repository.CategoriaDAO;
import com.localrepair.repository.NotificacionDAO;
import com.localrepair.security.SessionManager;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

// RN-01 / CU-21: el administrador aprueba o rechaza las licencias. Con mocks se provoca lo difícil de montar a mano:
// dos administradores revisando a la vez y fallos a mitad de la transacción.
@ExtendWith(MockitoExtension.class)
class AcreditacionRevisionMockitoTest {

    private static final int ID_ACREDITACION = 4;
    private static final int ID_PROFESIONAL = 20;
    private static final int ID_ADMIN = 1;

    @Mock
    private AcreditacionDAO acreditacionDAO;
    @Mock
    private CategoriaDAO categoriaDAO;
    @Mock
    private AuditoriaAdminDAO auditoriaDAO;
    @Mock
    private NotificacionDAO notificacionDAO;

    private ConexionFalsa conexion;
    private AcreditacionService service;

    @BeforeEach
    void preparar() {
        conexion = new ConexionFalsa();
        conexion.instalar();
        sesion(RolUsuario.ADMINISTRADOR, ID_ADMIN);
        service = new AcreditacionService(acreditacionDAO, categoriaDAO, auditoriaDAO,
            new NotificacionService(notificacionDAO));
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
        ConexionFalsa.restaurar();
    }

    @Test
    void aprobarValidaLaLicenciaDejaAuditoriaYAvisaAlProfesionalEnUnaSolaTransaccion() {
        pendiente();
        when(acreditacionDAO.actualizarEstado(eq(ID_ACREDITACION), eq(EstadoValidacion.VALIDADO), eq(null),
            eq(ID_ADMIN), any(Connection.class))).thenReturn(true);

        service.aprobar(ID_ACREDITACION, "  ");

        ArgumentCaptor<AuditoriaAdmin> auditoria = ArgumentCaptor.forClass(AuditoriaAdmin.class);
        verify(auditoriaDAO).insertar(auditoria.capture(), any(Connection.class));
        assertEquals("APROBAR_ACREDITACION", auditoria.getValue().getAccion());
        assertEquals("Sin motivo indicado", auditoria.getValue().getMotivo());
        ArgumentCaptor<Notificacion> aviso = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificacionDAO).insertar(aviso.capture(), any(Connection.class));
        assertEquals(ID_PROFESIONAL, aviso.getValue().getIdUsuario());
        assertTrue(aviso.getValue().getMensaje().contains("Fontanería"));
        assertEquals(1, conexion.commits);
        assertEquals(0, conexion.rollbacks);
    }

    @Test
    void siOtroAdministradorLaRevisoALaVezNoSePisaSuDecisionNiSeAvisaDosVeces() {
        pendiente();
        when(acreditacionDAO.actualizarEstado(anyInt(), any(), any(), anyInt(), any(Connection.class)))
            .thenReturn(false);

        ValidationException e = assertThrows(ValidationException.class,
            () -> service.rechazar(ID_ACREDITACION, "Licencia caducada"));

        assertTrue(e.getMessage().toLowerCase().contains("revis"), e.getMessage());
        verify(auditoriaDAO, never()).insertar(any(AuditoriaAdmin.class), any(Connection.class));
        verify(notificacionDAO, never()).insertar(any(Notificacion.class), any(Connection.class));
        assertTrue(conexion.rollbacks >= 1, "debe hacer rollback");
        assertEquals(0, conexion.commits);
    }

    @Test
    void unaAcreditacionYaRevisadaNoSeVuelveARevisarNiAbreTransaccion() {
        AcreditacionProfesional a = acreditacion(EstadoValidacion.VALIDADO);
        when(acreditacionDAO.buscarPorId(ID_ACREDITACION)).thenReturn(Optional.of(a));

        assertThrows(ValidationException.class, () -> service.aprobar(ID_ACREDITACION, null));

        assertEquals(0, conexion.abiertas);
        verifyNoInteractions(auditoriaDAO, notificacionDAO);
    }

    @Test
    void rechazarExigeMotivoYLoRechazaEnBlancoSinTocarLaBase() {
        assertThrows(ValidationException.class, () -> service.rechazar(ID_ACREDITACION, "   "));
        assertThrows(ValidationException.class, () -> service.rechazar(ID_ACREDITACION, null));

        verifyNoInteractions(acreditacionDAO, auditoriaDAO, notificacionDAO);
    }

    @Test
    void unaAcreditacionQueNoExisteDaNoEncontrada() {
        when(acreditacionDAO.buscarPorId(99)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.aprobar(99, null));
    }

    @Test
    void siFallaLaNotificacionTodoSeDeshaceYElErrorNoFiltraDetallesInternos() {
        pendiente();
        when(acreditacionDAO.actualizarEstado(anyInt(), any(), any(), anyInt(), any(Connection.class)))
            .thenReturn(true);
        when(notificacionDAO.insertar(any(Notificacion.class), any(Connection.class)))
            .thenThrow(new IllegalStateException("Table 'localrepair_db.notificaciones' doesn't exist"));

        LocalRepairException e = assertThrows(LocalRepairException.class,
            () -> service.aprobar(ID_ACREDITACION, null));

        assertEquals("No se pudo guardar la revisión de la acreditación.", e.getMessage());
        assertTrue(conexion.rollbacks >= 1, "debe hacer rollback");
        assertEquals(0, conexion.commits);
        assertTrue(conexion.cerrada);
    }

    @Test
    void soloElAdministradorRevisaLicencias() {
        sesion(RolUsuario.PROFESIONAL, ID_PROFESIONAL);

        assertThrows(AccessDeniedException.class, () -> service.aprobar(ID_ACREDITACION, null));
        assertThrows(AccessDeniedException.class, () -> service.rechazar(ID_ACREDITACION, "motivo"));

        verifyNoInteractions(acreditacionDAO);
    }

    @Test
    void noSePuedePedirAcreditacionDosVecesNiSiYaEstaValidada() {
        sesion(RolUsuario.PROFESIONAL, ID_PROFESIONAL);
        when(categoriaDAO.buscarPorId(3)).thenReturn(Optional.of(categoria()));
        when(acreditacionDAO.buscarPorProfesionalYCategoria(ID_PROFESIONAL, 3))
            .thenReturn(Optional.of(acreditacion(EstadoValidacion.PENDIENTE)))
            .thenReturn(Optional.of(acreditacion(EstadoValidacion.VALIDADO)));

        ValidationException pendiente = assertThrows(ValidationException.class,
            () -> service.solicitarAcreditacion(3, "LIC-1", Path.of("licencia.pdf")));
        ValidationException validada = assertThrows(ValidationException.class,
            () -> service.solicitarAcreditacion(3, "LIC-1", Path.of("licencia.pdf")));

        assertTrue(pendiente.getMessage().contains("pendiente"));
        assertTrue(validada.getMessage().contains("validada"));
        verify(acreditacionDAO, never()).insertar(any());
    }

    @Test
    void solicitarSinNumeroDeLicenciaOSinDocumentoSeRechaza() {
        sesion(RolUsuario.PROFESIONAL, ID_PROFESIONAL);

        assertThrows(ValidationException.class,
            () -> service.solicitarAcreditacion(3, "  ", Path.of("licencia.pdf")));
        assertThrows(ValidationException.class, () -> service.solicitarAcreditacion(3, "LIC-1", null));

        verifyNoInteractions(acreditacionDAO, categoriaDAO);
    }

    private void pendiente() {
        when(acreditacionDAO.buscarPorId(ID_ACREDITACION))
            .thenReturn(Optional.of(acreditacion(EstadoValidacion.PENDIENTE)));
        when(categoriaDAO.buscarPorId(3)).thenReturn(Optional.of(categoria()));
    }

    private static CategoriaServicio categoria() {
        CategoriaServicio c = new CategoriaServicio();
        c.setIdCategoria(3);
        c.setNombreCategoria("Fontanería");
        return c;
    }

    private static AcreditacionProfesional acreditacion(EstadoValidacion estado) {
        AcreditacionProfesional a = new AcreditacionProfesional();
        a.setIdAcreditacion(ID_ACREDITACION);
        a.setIdProfesional(ID_PROFESIONAL);
        a.setIdCategoria(3);
        a.setNumeroLicencia("LIC-1");
        a.setEstadoValidacion(estado);
        return a;
    }

    private static void sesion(RolUsuario rol, int id) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setRol(rol);
        u.setActivo(true);
        SessionManager.getInstance().iniciarSesion(u);
    }
}
