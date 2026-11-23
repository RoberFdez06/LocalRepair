package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.InvalidStateTransitionException;
import com.localrepair.exceptions.InvalidValueRangeException;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.models.Valoracion;
import com.localrepair.security.SessionManager;

// CU-09 / RF-08: solo de 1 a 5 estrellas, solo con la obra FINALIZADO o PAGADO y una por solicitud.
class ValoracionServiceTest {

    private static final int ID_CLIENTE = 10;
    private static final int ID_PRO = 20;
    private static final int ID_SOLICITUD = 5;

    private ConexionFalsa conexion;
    private SolicitudAveria solicitud;
    private DaosFalsos.Valoraciones valoracionDAO;
    private DaosFalsos.Profesionales profesionalDAO;
    private DaosFalsos.PenalizacionEspia penalizacion;
    private ValoracionService service;

    @BeforeEach
    void preparar() {
        conexion = new ConexionFalsa();
        conexion.instalar();
        SessionManager.getInstance().iniciarSesion(usuario(ID_CLIENTE, RolUsuario.CLIENTE));

        DaosFalsos.Solicitudes solicitudDAO = new DaosFalsos.Solicitudes();
        solicitud = new SolicitudAveria();
        solicitud.setIdSolicitud(ID_SOLICITUD);
        solicitud.setIdCliente(ID_CLIENTE);
        solicitud.setTitulo("Grifo roto");
        solicitud.setEstado(EstadoSolicitud.FINALIZADO);
        solicitudDAO.poner(solicitud);

        DaosFalsos.Presupuestos presupuestoDAO = new DaosFalsos.Presupuestos();
        Presupuesto p = new Presupuesto();
        p.setIdPresupuesto(7);
        p.setIdSolicitud(ID_SOLICITUD);
        p.setIdProfesional(ID_PRO);
        p.setEstado(EstadoPresupuesto.ACEPTADO);
        presupuestoDAO.poner(p);

        valoracionDAO = new DaosFalsos.Valoraciones();
        profesionalDAO = new DaosFalsos.Profesionales();
        penalizacion = new DaosFalsos.PenalizacionEspia();
        service = new ValoracionService(valoracionDAO, solicitudDAO, presupuestoDAO, profesionalDAO, penalizacion,
            new NotificacionService(new DaosFalsos.Notificaciones()));
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
        ConexionFalsa.restaurar();
    }

    @Test
    void valoracionCorrectaActualizaLaMediaYRevisaRn04() {
        Valoracion v = service.valorar(ID_SOLICITUD, 4, "  Muy bien  ");

        assertEquals(ID_PRO, v.getIdProfesional());
        assertEquals("Muy bien", v.getComentario());
        assertEquals(new BigDecimal("4.00"), profesionalDAO.ultimaMedia);
        assertEquals(List.of(ID_PRO), penalizacion.evaluados);
        assertEquals(1, conexion.commits);
    }

    @Test
    void cerosYSeisEstrellasFueraDeRango() {
        assertThrows(InvalidValueRangeException.class, () -> service.valorar(ID_SOLICITUD, 0, null));
        assertThrows(InvalidValueRangeException.class, () -> service.valorar(ID_SOLICITUD, 6, null));
        assertThrows(InvalidValueRangeException.class, () -> service.valorar(ID_SOLICITUD, -1, null));
        assertTrue(valoracionDAO.filas.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void unaYCincoEstrellasSonLosLimitesValidos() {
        service.valorar(ID_SOLICITUD, 1, null);
        valoracionDAO.filas.clear();
        service.valorar(ID_SOLICITUD, 5, null);

        assertEquals(1, valoracionDAO.filas.size());
    }

    @Test
    void servicioEnProcesoOCanceladoNoSeValora() {
        for (EstadoSolicitud e : List.of(EstadoSolicitud.EN_PROCESO, EstadoSolicitud.CANCELADO_CLIENTE,
            EstadoSolicitud.CANCELADO_PRO, EstadoSolicitud.CITA_CONFIRMADA, EstadoSolicitud.EN_DISPUTA)) {
            solicitud.setEstado(e);
            assertThrows(InvalidStateTransitionException.class, () -> service.valorar(ID_SOLICITUD, 3, null),
                "estado " + e);
        }
        assertTrue(valoracionDAO.filas.isEmpty());
    }

    @Test
    void servicioPagadoSiSeValora() {
        solicitud.setEstado(EstadoSolicitud.PAGADO);

        service.valorar(ID_SOLICITUD, 5, "");

        assertNull(valoracionDAO.filas.get(0).getComentario());
    }

    @Test
    void valoracionDuplicadaSeRechaza() {
        service.valorar(ID_SOLICITUD, 5, null);

        assertThrows(DuplicateKeyException.class, () -> service.valorar(ID_SOLICITUD, 1, null));
        assertEquals(1, valoracionDAO.filas.size());
    }

    @Test
    void solicitudInexistente() {
        assertThrows(EntityNotFoundException.class, () -> service.valorar(999, 3, null));
    }

    @Test
    void otroClienteNoPuedeValorar() {
        SessionManager.getInstance().iniciarSesion(usuario(11, RolUsuario.CLIENTE));

        assertThrows(AccessDeniedException.class, () -> service.valorar(ID_SOLICITUD, 1, null));
        assertTrue(valoracionDAO.filas.isEmpty());
    }

    @Test
    void elProfesionalNoPuedeValorarse() {
        SessionManager.getInstance().iniciarSesion(usuario(ID_PRO, RolUsuario.PROFESIONAL));

        assertThrows(AccessDeniedException.class, () -> service.valorar(ID_SOLICITUD, 5, null));
    }

    @Test
    void sinSesionNoSeValora() {
        SessionManager.getInstance().cerrarSesion();

        assertThrows(AccessDeniedException.class, () -> service.valorar(ID_SOLICITUD, 5, null));
    }

    private Usuario usuario(int id, RolUsuario rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setRol(rol);
        u.setActivo(true);
        return u;
    }
}
