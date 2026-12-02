package com.localrepair.controllers;

import com.localrepair.dto.ConversacionDTO;
import com.localrepair.models.Mensaje;
import com.localrepair.models.Notificacion;
import com.localrepair.models.Usuario;
import com.localrepair.services.MensajeriaService;
import com.localrepair.services.NotificacionService;
import com.localrepair.services.UsuarioService;
import java.math.BigDecimal;
import java.util.List;

// Acciones comunes a los tres roles.
public class GeneralController {
    private final UsuarioService usuarioService;
    private final NotificacionService notificacionService;
    private final MensajeriaService mensajeriaService;

    public GeneralController(UsuarioService usuarioService, NotificacionService notificacionService,
                             MensajeriaService mensajeriaService) {
        this.usuarioService = usuarioService;
        this.notificacionService = notificacionService;
        this.mensajeriaService = mensajeriaService;
    }

    public Resultado<Usuario> obtenerPerfil() {
        return Resultado.ejecutar(usuarioService::obtenerPerfil);
    }

    // Los campos que no son del rol del usuario se pueden pasar a null.
    public Resultado<Usuario> actualizarPerfil(String nombre, String apellidos, String telefono,
                                               String direccionPrincipal, BigDecimal tarifaHoraBase,
                                               Integer radioCoberturaKm, String codigoPostalBase) {
        return Resultado.ejecutar(() -> usuarioService.actualizarPerfil(nombre, apellidos, telefono,
            direccionPrincipal, tarifaHoraBase, radioCoberturaKm, codigoPostalBase));
    }

    public Resultado<List<Notificacion>> misNotificaciones() {
        return Resultado.ejecutar(notificacionService::misNotificaciones);
    }

    public Resultado<Integer> contarNoLeidas() {
        return Resultado.ejecutar(notificacionService::contarNoLeidas);
    }

    public Resultado<Void> marcarTodasLeidas() {
        return Resultado.ejecutarVoid(notificacionService::marcarTodasLeidas);
    }

    public Resultado<Mensaje> enviar(int idSolicitud, int idReceptor, String contenido) {
        return Resultado.ejecutar(() -> mensajeriaService.enviar(idSolicitud, idReceptor, contenido));
    }

    public Resultado<List<Mensaje>> listarConversacion(int idSolicitud, int idOtroUsuario) {
        return Resultado.ejecutar(() -> mensajeriaService.listarConversacion(idSolicitud, idOtroUsuario));
    }

    public Resultado<Integer> marcarLeidos(int idSolicitud) {
        return Resultado.ejecutar(() -> mensajeriaService.marcarLeidos(idSolicitud));
    }

    // Marca solo los mensajes de esa persona, para que cada conversación lleve su propio contador.
    public Resultado<Integer> marcarLeidos(int idSolicitud, int idOtroUsuario) {
        return Resultado.ejecutar(() -> mensajeriaService.marcarLeidos(idSolicitud, idOtroUsuario));
    }

    public Resultado<Integer> contarMensajesNoLeidos() {
        return Resultado.ejecutar(mensajeriaService::contarNoLeidos);
    }

    public Resultado<List<ConversacionDTO>> misConversaciones() {
        return Resultado.ejecutar(mensajeriaService::misConversaciones);
    }
}
