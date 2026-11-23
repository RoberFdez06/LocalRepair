package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.localrepair.dto.ContactoObraDTO;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.models.Cita;
import com.localrepair.models.Usuario;
import com.localrepair.security.SessionManager;

// Datos del cliente para el profesional: solo el profesional asignado con cita confirmada o posterior, o un admin.
class ContactoObraServiceTest {

    private static final int ID_PRO = 20;
    private static final int ID_OTRO_PRO = 21;

    private DaosFalsos.Contactos contactoDAO;
    private ContactoObraService service;

    @BeforeEach
    void preparar() {
        sesion(ID_PRO, RolUsuario.PROFESIONAL);
        contactoDAO = new DaosFalsos.Contactos();
        contactoDAO.filas.add(contacto(5, 1, ID_PRO, EstadoSolicitud.CITA_CONFIRMADA));
        contactoDAO.filas.add(contacto(6, 2, ID_PRO, EstadoSolicitud.EN_PROCESO));
        contactoDAO.filas.add(contacto(7, 3, ID_OTRO_PRO, EstadoSolicitud.EN_CAMINO));
        contactoDAO.filas.add(contacto(8, null, null, EstadoSolicitud.SOLICITUD_ABIERTA));
        contactoDAO.filas.add(contacto(9, 4, ID_PRO, EstadoSolicitud.CANCELADO_CLIENTE));
        service = new ContactoObraService(contactoDAO);
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
    }

    @Test
    void elProfesionalAsignadoVeLosDatosDelCliente() {
        ContactoObraDTO c = service.contactoDeSolicitud(5);

        assertEquals("Ana López", c.nombreCompleto());
        assertEquals("600111222", c.telefono());
        assertEquals("Calle Mayor 3, 28013 Madrid", c.direccionCompleta());
        assertEquals("Portero automático 2B", c.notasAcceso());
    }

    @Test
    void otroProfesionalNoVeLosDatos() {
        assertThrows(AccessDeniedException.class, () -> service.contactoDeSolicitud(7));
        assertThrows(AccessDeniedException.class, () -> service.contactoDeCita(3));
    }

    @Test
    void sinCitaConfirmadaNoHayDatos() {
        assertThrows(AccessDeniedException.class, () -> service.contactoDeSolicitud(8));
    }

    @Test
    void unaObraCanceladaYaNoDaLosDatos() {
        assertThrows(AccessDeniedException.class, () -> service.contactoDeSolicitud(9));
    }

    @Test
    void elClienteNoUsaEsteMetodo() {
        sesion(10, RolUsuario.CLIENTE);

        assertThrows(AccessDeniedException.class, () -> service.contactoDeSolicitud(5));
    }

    @Test
    void elAdministradorVeCualquierObra() {
        sesion(1, RolUsuario.ADMINISTRADOR);

        assertEquals(7, service.contactoDeSolicitud(7).idSolicitud());
        assertEquals(8, service.contactoDeSolicitud(8).idSolicitud());
    }

    @Test
    void unaSolicitudQueNoExisteDaEntityNotFound() {
        assertThrows(EntityNotFoundException.class, () -> service.contactoDeSolicitud(99));
        assertThrows(EntityNotFoundException.class, () -> service.contactoDeCita(99));
    }

    @Test
    void contactoDeCitaPropia() {
        assertEquals(6, service.contactoDeCita(2).idSolicitud());
    }

    @Test
    void lasCitasDelMesSeCarganEnUnaSolaConsulta() {
        Map<Integer, ContactoObraDTO> porCita = service.contactosDeCitas(List.of(cita(1), cita(2), cita(1)));

        assertEquals(1, contactoDAO.consultasPorCitas);
        assertEquals(2, porCita.size());
        assertEquals(5, porCita.get(1).idSolicitud());
        assertEquals(6, porCita.get(2).idSolicitud());
    }

    @Test
    void lasCitasDeUnaObraCanceladaSeOmitenSinError() {
        Map<Integer, ContactoObraDTO> porCita = service.contactosDeCitas(List.of(cita(1), cita(4)));

        assertEquals(1, porCita.size());
        assertTrue(porCita.containsKey(1));
    }

    @Test
    void unaCitaAjenaEnLaListaDeniegaTodo() {
        assertThrows(AccessDeniedException.class, () -> service.contactosDeCitas(List.of(cita(1), cita(3))));
    }

    @Test
    void listaVaciaNoConsulta() {
        assertTrue(service.contactosDeCitas(List.of()).isEmpty());
        assertEquals(0, contactoDAO.consultasPorCitas);
    }

    private ContactoObraDTO contacto(int idSolicitud, Integer idCita, Integer idProfesional, EstadoSolicitud estado) {
        return new ContactoObraDTO(idSolicitud, idCita, idProfesional, estado, "Ana", "López", "600111222",
            "Casa", "Calle Mayor 3", "28013", "Madrid", "Portero automático 2B");
    }

    private Cita cita(int idCita) {
        Cita c = new Cita();
        c.setIdCita(idCita);
        c.setIdProfesional(ID_PRO);
        return c;
    }

    private void sesion(int id, RolUsuario rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setRol(rol);
        u.setActivo(true);
        SessionManager.getInstance().iniciarSesion(u);
    }
}
