package com.localrepair.controllers;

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

    public Resultado<Usuario> registrar(RegistroUsuarioDTO dto) {
        return Resultado.ejecutar(() -> authService.registrar(dto));
    }

    public Resultado<Void> logout() {
        return Resultado.ejecutarVoid(authService::logout);
    }

    public Resultado<Void> cambiarPassword(String actual, String nueva) {
        return Resultado.ejecutarVoid(() -> authService.cambiarPassword(actual, nueva));
    }

    // Devuelve el token generado (en esta versión se muestra en pantalla en lugar de enviarlo por correo).
    public Resultado<String> solicitarRecuperacion(String email) {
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
