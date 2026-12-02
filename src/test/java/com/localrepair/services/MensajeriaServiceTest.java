package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.Mensaje;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.repository.MensajeDAO;
import com.localrepair.security.SessionManager;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// RF-31: solo hablan el cliente dueño de la solicitud y un profesional con presupuesto en ella.
class MensajeriaServiceTest {

    private static final int ID_CLIENTE = 10;
    private static final int ID_PRO = 20;
    private static final int ID_PRO_SIN_PRESUPUESTO = 21;
    private static final int ID_SOLICITUD = 5;

    private static class MensajesFalsos implements MensajeDAO {
        final List<Mensaje> filas = new ArrayList<>();

        public int insertar(Mensaje m) {
            m.setIdMensaje(filas.size() + 1);
            filas.add(m);
            return m.getIdMensaje();
        }

        public List<Mensaje> listarPorSolicitud(int idSolicitud) {
            return filas.stream().filter(m -> m.getIdSolicitud() == idSolicitud).toList();
        }

        public int marcarLeidos(int idSolicitud, int idReceptor) {
            return 0;
        }
    }

    private MensajesFalsos mensajes;
    private DaosFalsos.Notificaciones notificaciones;
    private MensajeriaService service;

    @BeforeEach
    void preparar() {
        mensajes = new MensajesFalsos();
        notificaciones = new DaosFalsos.Notificaciones();
        DaosFalsos.Solicitudes solicitudes = new DaosFalsos.Solicitudes();
        SolicitudAveria s = new SolicitudAveria();
        s.setIdSolicitud(ID_SOLICITUD);
        s.setIdCliente(ID_CLIENTE);
        s.setTitulo("Fuga en el baño");
        solicitudes.poner(s);
        DaosFalsos.Presupuestos presupuestos = new DaosFalsos.Presupuestos();
        Presupuesto p = new Presupuesto();
        p.setIdPresupuesto(1);
        p.setIdSolicitud(ID_SOLICITUD);
        p.setIdProfesional(ID_PRO);
        presupuestos.poner(p);
        service = new MensajeriaService(mensajes, solicitudes, presupuestos,
            new NotificacionService(notificaciones));
        sesion(ID_CLIENTE, RolUsuario.CLIENTE);
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
    }

    @Test
    void elClienteEscribeAlProfesionalYSeAvisaAlReceptor() {
        Mensaje m = service.enviar(ID_SOLICITUD, ID_PRO, "  Hola, ¿cuándo puedes venir?  ");

        assertEquals("Hola, ¿cuándo puedes venir?", m.getContenido());
        assertEquals(ID_CLIENTE, m.getIdEmisor());
        assertEquals(1, notificaciones.enviadas.size());
        assertEquals(ID_PRO, notificaciones.enviadas.get(0).getIdUsuario());
    }

    @Test
    void elProfesionalConPresupuestoResponde() {
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        service.enviar(ID_SOLICITUD, ID_CLIENTE, "Voy el martes");

        assertEquals(1, mensajes.filas.size());
        assertEquals(ID_PRO, mensajes.filas.get(0).getIdEmisor());
    }

    @Test
    void unMensajeVacioOMuyLargoSeRechaza() {
        assertThrows(ValidationException.class, () -> service.enviar(ID_SOLICITUD, ID_PRO, "   "));
        assertThrows(ValidationException.class, () -> service.enviar(ID_SOLICITUD, ID_PRO, null));
        String largo = "a".repeat(MensajeriaService.MAX_CARACTERES + 1);
        assertThrows(ValidationException.class, () -> service.enviar(ID_SOLICITUD, ID_PRO, largo));
        assertTrue(mensajes.filas.isEmpty());
    }

    @Test
    void unProfesionalSinPresupuestoNoPuedeHablar() {
        assertThrows(AccessDeniedException.class, () -> service.enviar(ID_SOLICITUD, ID_PRO_SIN_PRESUPUESTO, "Hola"));
        sesion(ID_PRO_SIN_PRESUPUESTO, RolUsuario.PROFESIONAL);
        assertThrows(AccessDeniedException.class, () -> service.enviar(ID_SOLICITUD, ID_CLIENTE, "Hola"));
        assertThrows(AccessDeniedException.class, () -> service.listarConversacion(ID_SOLICITUD, ID_CLIENTE));
    }

    @Test
    void noSePuedeEscribirUnoASiMismoNiEntreDosProfesionales() {
        assertThrows(ValidationException.class, () -> service.enviar(ID_SOLICITUD, ID_CLIENTE, "Hola"));
        sesion(ID_PRO, RolUsuario.PROFESIONAL);
        assertThrows(AccessDeniedException.class, () -> service.enviar(ID_SOLICITUD, ID_PRO_SIN_PRESUPUESTO, "Hola"));
    }

    @Test
    void elAdministradorNoUsaLaMensajeria() {
        sesion(1, RolUsuario.ADMINISTRADOR);

        assertThrows(AccessDeniedException.class, () -> service.enviar(ID_SOLICITUD, ID_PRO, "Hola"));
        assertThrows(AccessDeniedException.class, () -> service.listarConversacion(ID_SOLICITUD, ID_PRO));
    }

    @Test
    void unaSolicitudQueNoExisteDaEntityNotFound() {
        assertThrows(EntityNotFoundException.class, () -> service.enviar(99, ID_PRO, "Hola"));
        assertThrows(EntityNotFoundException.class, () -> service.listarConversacion(99, ID_PRO));
    }

    @Test
    void laConversacionSoloIncluyeLosMensajesEntreLosDosYVieneEnOrden() {
        service.enviar(ID_SOLICITUD, ID_PRO, "Primero");
        sesion(ID_PRO, RolUsuario.PROFESIONAL);
        service.enviar(ID_SOLICITUD, ID_CLIENTE, "Segundo");
        Mensaje ajeno = new Mensaje();
        ajeno.setIdSolicitud(ID_SOLICITUD);
        ajeno.setIdEmisor(ID_CLIENTE);
        ajeno.setIdReceptor(ID_PRO_SIN_PRESUPUESTO);
        ajeno.setContenido("Otra conversación");
        mensajes.insertar(ajeno);

        List<Mensaje> conversacion = service.listarConversacion(ID_SOLICITUD, ID_CLIENTE);

        assertEquals(2, conversacion.size());
        assertEquals("Primero", conversacion.get(0).getContenido());
        assertEquals("Segundo", conversacion.get(1).getContenido());
    }

    @Test
    void marcarLeidosSoloLoPuedeUnParticipante() {
        assertEquals(0, service.marcarLeidos(ID_SOLICITUD));
        sesion(ID_PRO_SIN_PRESUPUESTO, RolUsuario.PROFESIONAL);
        assertThrows(AccessDeniedException.class, () -> service.marcarLeidos(ID_SOLICITUD));
    }

    private void sesion(int id, RolUsuario rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setNombre("Usuario " + id);
        u.setRol(rol);
        u.setActivo(true);
        SessionManager.getInstance().iniciarSesion(u);
    }
}
