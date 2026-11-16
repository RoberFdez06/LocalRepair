package com.localrepair.security;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.models.Usuario;

class RbacTest {

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
    }

    @Test
    void testRolCorrectoPermiteAcceso() {
        Usuario cliente = new Usuario();
        cliente.setIdUsuario(10);
        cliente.setRol(RolUsuario.CLIENTE);
        cliente.setActivo(true);
        SessionManager.getInstance().iniciarSesion(cliente);

        assertDoesNotThrow(() -> Rbac.exigirRol(RolUsuario.CLIENTE));
    }

    @Test
    void testRolIncorrectoLanzaAccessDenied() {
        Usuario cliente = new Usuario();
        cliente.setIdUsuario(10);
        cliente.setRol(RolUsuario.CLIENTE);
        cliente.setActivo(true);
        SessionManager.getInstance().iniciarSesion(cliente);

        assertThrows(AccessDeniedException.class, () -> Rbac.exigirRol(RolUsuario.PROFESIONAL));
        assertThrows(AccessDeniedException.class, () -> Rbac.exigirRol(RolUsuario.ADMINISTRADOR));
    }
}
