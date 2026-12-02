package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.Cliente;
import com.localrepair.security.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// Edición del perfil del cliente (RF-03): campos obligatorios, teléfono y rol.
class UsuarioServiceTest {

    private DaosFalsos.Usuarios usuarioDAO;
    private DaosFalsos.Clientes clienteDAO;
    private UsuarioService service;
    private Cliente cliente;

    @BeforeEach
    void preparar() {
        usuarioDAO = new DaosFalsos.Usuarios();
        clienteDAO = new DaosFalsos.Clientes();
        service = new UsuarioService(usuarioDAO, clienteDAO, new DaosFalsos.Profesionales());
        cliente = new Cliente();
        cliente.setIdUsuario(1);
        cliente.setNombre("Ana");
        cliente.setApellidos("Pérez");
        cliente.setEmail("ana@test.com");
        cliente.setRol(RolUsuario.CLIENTE);
        cliente.setTelefono("600111222");
        clienteDAO.filas.put(1, cliente);
        SessionManager.getInstance().iniciarSesion(cliente);
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
    }

    @Test
    void actualizaNombreTelefonoYDireccion() {
        var u = (Cliente) service.actualizarPerfil(" Luisa ", "Gómez", "611 222 333", "Calle Sol 4", null, null, null);

        assertEquals("Luisa", u.getNombre());
        assertEquals("611222333", u.getTelefono());
        assertEquals("Calle Sol 4", u.getDireccionPrincipal());
    }

    @Test
    void nombreVacioSeRechaza() {
        assertThrows(ValidationException.class,
            () -> service.actualizarPerfil("  ", "Gómez", "611222333", null, null, null, null));
    }

    @Test
    void telefonoConLetrasSeRechaza() {
        assertThrows(ValidationException.class,
            () -> service.actualizarPerfil("Ana", "Pérez", "abc123", null, null, null, null));
    }

    @Test
    void telefonoVacioSeRechazaYMarcaElCampo() {
        var e = assertThrows(ValidationException.class,
            () -> service.actualizarPerfil("Ana", "Pérez", "  ", null, null, null, null));
        assertTrue(e.getCampos().contains("teléfono"));
    }

    @Test
    void telefonoConLetrasMarcaElCampoTelefono() {
        var e = assertThrows(ValidationException.class,
            () -> service.actualizarPerfil("Ana", "Pérez", "abc123", null, null, null, null));
        assertTrue(e.getCampos().contains("teléfono"));
    }

    @Test
    void apellidosVaciosSeRechazan() {
        var e = assertThrows(ValidationException.class,
            () -> service.actualizarPerfil("Ana", " ", "611222333", null, null, null, null));
        assertTrue(e.getCampos().contains("apellidos"));
    }

    @Test
    void nombreDemasiadoLargoSeRechaza() {
        String largo = "a".repeat(101);
        var e = assertThrows(ValidationException.class,
            () -> service.actualizarPerfil(largo, "Pérez", "611222333", null, null, null, null));
        assertTrue(e.getCampos().contains("nombre"));
        assertTrue(clienteDAO.actualizados.isEmpty());
    }

    @Test
    void guardaElClienteEnSuDao() {
        service.actualizarPerfil("Luisa", "Gómez", "611222333", null, null, null, null);
        assertEquals(1, clienteDAO.actualizados.size());
    }

    @Test
    void sinSesionSeDeniega() {
        SessionManager.getInstance().cerrarSesion();
        assertThrows(AccessDeniedException.class,
            () -> service.actualizarPerfil("Ana", "Pérez", "611222333", null, null, null, null));
    }
}
