package com.localrepair.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.models.Usuario;

// Sesión en memoria (RNF-05): cierre explícito, caducidad por inactividad, sesión nula y cuenta suspendida.
class SessionManagerTest {

    private final SessionManager sesion = SessionManager.getInstance();

    @AfterEach
    void limpiar() {
        sesion.cerrarSesion();
        sesion.setAlExpirar(null);
        sesion.quitarSuspendido(10);
    }

    @Test
    void sinSesionCualquierRolSeDeniega() {
        assertFalse(sesion.haySesion());
        for (RolUsuario rol : RolUsuario.values()) {
            assertThrows(AccessDeniedException.class, () -> Rbac.exigirRol(rol));
        }
    }

    @Test
    void exigirRolSinRolesPermitidosSiempreDeniega() {
        sesion.iniciarSesion(usuario(RolUsuario.ADMINISTRADOR));

        assertThrows(AccessDeniedException.class, () -> Rbac.exigirRol());
    }

    @Test
    void cerrarSesionDejaSinUsuario() {
        sesion.iniciarSesion(usuario(RolUsuario.CLIENTE));

        sesion.cerrarSesion();

        assertFalse(sesion.haySesion());
        assertThrows(AccessDeniedException.class, () -> Rbac.exigirRol(RolUsuario.CLIENTE));
        // Cerrar dos veces no falla.
        sesion.cerrarSesion();
    }

    @Test
    void clienteNoEntraEnMetodosDeAdministrador() {
        sesion.iniciarSesion(usuario(RolUsuario.CLIENTE));

        assertThrows(AccessDeniedException.class, () -> Rbac.exigirRol(RolUsuario.ADMINISTRADOR));
        assertThrows(AccessDeniedException.class,
            () -> Rbac.exigirRol(RolUsuario.PROFESIONAL, RolUsuario.ADMINISTRADOR));
        // Un intento denegado no cierra la sesión.
        assertTrue(sesion.haySesion());
    }

    @Test
    void recursoDeOtroUsuarioSeDeniega() {
        Usuario u = usuario(RolUsuario.PROFESIONAL);

        assertThrows(AccessDeniedException.class, () -> Rbac.exigirPropietario(u, 99));
    }

    @Test
    void cuentaSuspendidaPierdeLaSesionEnLaSiguienteAccion() {
        sesion.iniciarSesion(usuario(RolUsuario.CLIENTE));
        sesion.marcarSuspendido(10);

        assertThrows(AccessDeniedException.class, () -> Rbac.exigirRol(RolUsuario.CLIENTE));
        assertFalse(sesion.haySesion());
    }

    @Test
    void sesionInactivaMasDeTreintaMinutosCaduca() throws Exception {
        AtomicInteger avisos = new AtomicInteger();
        sesion.setAlExpirar(avisos::incrementAndGet);
        sesion.iniciarSesion(usuario(RolUsuario.CLIENTE));
        ponerUltimaActividad(System.currentTimeMillis() - 31L * 60L * 1000L);

        comprobarInactividad();

        assertFalse(sesion.haySesion());
        assertEquals(1, avisos.get());
        assertThrows(AccessDeniedException.class, () -> Rbac.exigirRol(RolUsuario.CLIENTE));
    }

    @Test
    void sesionConActividadRecienteNoCaduca() throws Exception {
        AtomicInteger avisos = new AtomicInteger();
        sesion.setAlExpirar(avisos::incrementAndGet);
        sesion.iniciarSesion(usuario(RolUsuario.CLIENTE));
        ponerUltimaActividad(System.currentTimeMillis() - 29L * 60L * 1000L);

        comprobarInactividad();

        assertTrue(sesion.haySesion());
        assertEquals(0, avisos.get());
    }

    @Test
    void cadaLlamadaPermitidaReiniciaLaCuentaAtras() throws Exception {
        sesion.iniciarSesion(usuario(RolUsuario.CLIENTE));
        ponerUltimaActividad(System.currentTimeMillis() - 31L * 60L * 1000L);

        Rbac.exigirRol(RolUsuario.CLIENTE);
        comprobarInactividad();

        assertTrue(sesion.haySesion());
    }

    private Usuario usuario(RolUsuario rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(10);
        u.setRol(rol);
        u.setActivo(true);
        return u;
    }

    // El temporizador real revisa cada minuto: aquí se fuerza la revisión sin esperar.
    private void ponerUltimaActividad(long instante) throws Exception {
        Field campo = SessionManager.class.getDeclaredField("ultimaActividad");
        campo.setAccessible(true);
        campo.setLong(sesion, instante);
    }

    private void comprobarInactividad() throws Exception {
        Method metodo = SessionManager.class.getDeclaredMethod("comprobarInactividad");
        metodo.setAccessible(true);
        metodo.invoke(sesion);
    }
}
