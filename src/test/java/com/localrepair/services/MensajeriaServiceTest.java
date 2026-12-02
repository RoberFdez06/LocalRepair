package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.localrepair.dto.ConversacionDTO;
import com.localrepair.enums.EstadoPresupuesto;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

        public int marcarLeidosDe(int idSolicitud, int idReceptor, int idEmisor) {
            int n = 0;
            for (Mensaje m : filas) {
                if (m.getIdSolicitud() == idSolicitud && m.getIdReceptor() == idReceptor
                    && m.getIdEmisor() == idEmisor && !m.isLeido()) {
                    m.setLeido(true);
                    n++;
                }
            }
            return n;
        }

        public Map<String, Integer> contarNoLeidosPorConversacion(int idReceptor) {
            Map<String, Integer> cuentas = new HashMap<>();
            for (Mensaje m : filas) {
                if (m.getIdReceptor() == idReceptor && !m.isLeido()) {
                    cuentas.merge(MensajeDAO.clave(m.getIdSolicitud(), m.getIdEmisor()), 1, Integer::sum);
                }
            }
            return cuentas;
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
        DaosFalsos.Presupuestos presupuestos = new DaosFalsos.Presupuestos() {
            @Override
            public List<Presupuesto> listarPorProfesional(int id) {
                return filas.values().stream().filter(x -> x.getIdProfesional() == id).toList();
            }
        };
        Presupuesto p = new Presupuesto();
        p.setIdPresupuesto(1);
        p.setIdSolicitud(ID_SOLICITUD);
        p.setIdProfesional(ID_PRO);
        // Sin aceptar: el técnico ya puede hablar con el cliente.
        p.setEstado(EstadoPresupuesto.EMITIDO);
        presupuestos.poner(p);
        DaosFalsos.Usuarios usuarios = new DaosFalsos.Usuarios();
        usuarios.poner(usuario(ID_CLIENTE, "Ana", "Ruiz", "ana@demo.es"));
        usuarios.poner(usuario(ID_PRO, "Luis", "Gil", "luis@demo.es"));
        service = new MensajeriaService(mensajes, solicitudes, presupuestos, usuarios,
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

    @Test
    void elTecnicoConPresupuestoSinAceptarVeLaConversacionEnSuBandeja() {
        service.enviar(ID_SOLICITUD, ID_PRO, "¿Puedes venir el lunes?");
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        List<ConversacionDTO> bandeja = service.misConversaciones();

        assertEquals(1, bandeja.size());
        ConversacionDTO c = bandeja.get(0);
        assertEquals(ID_SOLICITUD, c.idSolicitud());
        assertEquals(ID_CLIENTE, c.idOtroUsuario());
        assertEquals("Ana Ruiz", c.nombreOtro());
        assertEquals(EstadoPresupuesto.EMITIDO, c.estadoPresupuesto());
        assertEquals(1, c.noLeidos());
        assertEquals(1, service.contarNoLeidos());
        assertEquals("¿Puedes venir el lunes?", service.listarConversacion(ID_SOLICITUD, ID_CLIENTE).get(0)
            .getContenido());
    }

    @Test
    void elClienteVeUnaConversacionPorCadaTecnicoConPresupuesto() {
        List<ConversacionDTO> bandeja = service.misConversaciones();

        assertEquals(1, bandeja.size());
        assertEquals(ID_PRO, bandeja.get(0).idOtroUsuario());
        assertEquals("Luis Gil", bandeja.get(0).nombreOtro());
        assertEquals(0, bandeja.get(0).noLeidos());
    }

    @Test
    void alAbrirLaConversacionSoloSeMarcanLosMensajesDeEsaPersona() {
        sesion(ID_PRO, RolUsuario.PROFESIONAL);
        service.enviar(ID_SOLICITUD, ID_CLIENTE, "Hola");
        service.enviar(ID_SOLICITUD, ID_CLIENTE, "Te paso precio");
        Mensaje otro = new Mensaje();
        otro.setIdSolicitud(ID_SOLICITUD);
        otro.setIdEmisor(ID_PRO_SIN_PRESUPUESTO);
        otro.setIdReceptor(ID_CLIENTE);
        otro.setContenido("De otra conversación");
        mensajes.insertar(otro);
        sesion(ID_CLIENTE, RolUsuario.CLIENTE);
        assertEquals(3, service.contarNoLeidos());

        assertEquals(2, service.marcarLeidos(ID_SOLICITUD, ID_PRO));

        assertEquals(1, service.contarNoLeidos());
    }

    @Test
    void laBandejaNoEsParaElAdministrador() {
        sesion(1, RolUsuario.ADMINISTRADOR);

        assertThrows(AccessDeniedException.class, () -> service.misConversaciones());
        assertThrows(AccessDeniedException.class, () -> service.contarNoLeidos());
    }

    private static Usuario usuario(int id, String nombre, String apellidos, String email) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setNombre(nombre);
        u.setApellidos(apellidos);
        u.setEmail(email);
        return u;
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
