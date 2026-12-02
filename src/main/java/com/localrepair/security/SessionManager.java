package com.localrepair.security;

import com.localrepair.config.LoggerConfig;
import com.localrepair.models.Usuario;
import java.util.Set;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

// Guarda en memoria el usuario que ha iniciado sesión (RNF-05).
// La sesión caduca tras 30 minutos sin actividad.
public final class SessionManager {
    private static final Logger LOG = LoggerConfig.getLogger(SessionManager.class);
    private static final long INACTIVIDAD_MS = 30L * 60L * 1000L;
    private static final SessionManager INSTANCIA = new SessionManager();
    // Ids de usuarios suspendidos por el administrador mientras la aplicación está abierta.
    // Rbac lo consulta en cada llamada sin ir a la BD (la suspensión ya queda guardada en usuarios.activo).
    private static final Set<Integer> SUSPENDIDOS = ConcurrentHashMap.newKeySet();

    private Usuario usuarioActual;
    private long ultimaActividad;
    private Timer temporizador;
    private Runnable alExpirar;

    private SessionManager() {
    }

    public static SessionManager getInstance() {
        return INSTANCIA;
    }

    public synchronized void iniciarSesion(Usuario usuario) {
        this.usuarioActual = usuario;
        this.ultimaActividad = System.currentTimeMillis();
        arrancarTemporizador();
        LOG.info("Sesión iniciada, usuario id " + usuario.getIdUsuario());
    }

    // Cambia el usuario guardado (por ejemplo tras editar el perfil) sin reiniciar la sesión ni el temporizador.
    public synchronized void actualizarUsuario(Usuario usuario) {
        if (usuarioActual != null && usuario != null) {
            this.usuarioActual = usuario;
        }
    }

    public synchronized void cerrarSesion() {
        if (usuarioActual != null) {
            LOG.info("Sesión cerrada, usuario id " + usuarioActual.getIdUsuario());
        }
        usuarioActual = null;
        pararTemporizador();
    }

    public synchronized Usuario getUsuarioActual() {
        return usuarioActual;
    }

    public synchronized boolean haySesion() {
        return usuarioActual != null;
    }

    // Las vistas y los servicios lo llaman en cada acción para reiniciar la cuenta atrás.
    public synchronized void registrarActividad() {
        ultimaActividad = System.currentTimeMillis();
    }

    public void marcarSuspendido(int idUsuario) {
        SUSPENDIDOS.add(idUsuario);
    }

    public void quitarSuspendido(int idUsuario) {
        SUSPENDIDOS.remove(idUsuario);
    }

    public boolean estaSuspendido(int idUsuario) {
        return SUSPENDIDOS.contains(idUsuario);
    }

    // La aplicación indica qué hacer cuando la sesión caduca (por ejemplo, volver al login).
    public synchronized void setAlExpirar(Runnable accion) {
        this.alExpirar = accion;
    }

    private void arrancarTemporizador() {
        pararTemporizador();
        temporizador = new Timer("sesion-inactividad", true);
        temporizador.schedule(new TimerTask() {
            @Override
            public void run() {
                comprobarInactividad();
            }
        }, 60_000L, 60_000L);
    }

    private void pararTemporizador() {
        if (temporizador != null) {
            temporizador.cancel();
            temporizador = null;
        }
    }

    private void comprobarInactividad() {
        Runnable accion = null;
        synchronized (this) {
            if (usuarioActual != null && System.currentTimeMillis() - ultimaActividad > INACTIVIDAD_MS) {
                LOG.info("Sesión caducada por inactividad");
                cerrarSesion();
                accion = alExpirar;
            }
        }
        if (accion != null) {
            accion.run();
        }
    }
}
