package com.localrepair.controllers;

import com.localrepair.dto.CodigoRecuperacionDTO;
import com.localrepair.dto.CodigosVerificacionDTO;
import com.localrepair.dto.RegistroUsuarioDTO;
import com.localrepair.models.Usuario;
import com.localrepair.security.SessionManager;
import com.localrepair.services.AuthService;
import com.localrepair.services.RecuperacionService;

public class AuthController {
    private final AuthService authService;
    private final RecuperacionService recuperacionService;

    public AuthController(AuthService authService, RecuperacionService recuperacionService) {
        this.authService = authService;
        this.recuperacionService = recuperacionService;
    }

    public Resultado<Usuario> login(String email, String password) {
        return Resultado.ejecutar(() -> authService.login(email, password));
    }

    // Valida los datos y genera los códigos simulados del correo y del SMS. También sirve para reenviarlos.
    public Resultado<CodigosVerificacionDTO> pedirCodigosRegistro(RegistroUsuarioDTO dto) {
        return Resultado.ejecutar(() -> authService.iniciarRegistro(dto));
    }

    // Crea la cuenta solo si los dos códigos son correctos.
    public Resultado<Usuario> confirmarRegistro(RegistroUsuarioDTO dto, String codigoCorreo, String codigoSms) {
        return Resultado.ejecutar(() -> authService.confirmarRegistro(dto, codigoCorreo, codigoSms));
    }

    public Resultado<Void> logout() {
        return Resultado.ejecutarVoid(authService::logout);
    }

    public Resultado<Void> cambiarPassword(String actual, String nueva) {
        return Resultado.ejecutarVoid(() -> authService.cambiarPassword(actual, nueva));
    }

    // Devuelve el código generado. Se enseña en la ventana que imita el correo, no se envía.
    public Resultado<CodigoRecuperacionDTO> solicitarRecuperacion(String email) {
        return Resultado.ejecutar(() -> recuperacionService.solicitarRecuperacion(email));
    }

    public Resultado<Void> restablecer(String email, String token, String nuevaPassword) {
        return Resultado.ejecutarVoid(() -> recuperacionService.restablecer(email, token, nuevaPassword));
    }

    public Usuario usuarioActual() {
        return SessionManager.getInstance().getUsuarioActual();
    }

    public boolean haySesion() {
        return SessionManager.getInstance().haySesion();
    }
}
