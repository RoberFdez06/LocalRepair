package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.ReferencedEntityException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.Usuario;
import com.localrepair.models.Vivienda;
import com.localrepair.repository.ViviendaDAO;
import com.localrepair.security.SessionManager;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

// RF-04 / CU-04: un cliente solo toca sus viviendas. El DAO se simula con Mockito para provocar las respuestas
// que con un DAO falso a mano costaría más montar: dueño distinto, vivienda borrada y clave foránea.
@ExtendWith(MockitoExtension.class)
class ViviendaServiceMockitoTest {

    private static final int ID_CLIENTE = 7;
    private static final int ID_VIVIENDA = 40;

    @Mock
    private ViviendaDAO viviendaDAO;

    private ViviendaService service;

    @BeforeEach
    void preparar() {
        Usuario u = new Usuario();
        u.setIdUsuario(ID_CLIENTE);
        u.setRol(RolUsuario.CLIENTE);
        u.setActivo(true);
        SessionManager.getInstance().iniciarSesion(u);
        service = new ViviendaService(viviendaDAO);
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
    }

    @Test
    void eliminarUnaViviendaConSolicitudesDaUnErrorLegibleYNoSePierdeLaCausa() {
        Vivienda v = vivienda(ID_CLIENTE);
        when(viviendaDAO.buscarPorId(ID_VIVIENDA)).thenReturn(Optional.of(v));
        ReferencedEntityException fk = new ReferencedEntityException("fk_solicitud_vivienda");
        doThrow(fk).when(viviendaDAO).eliminar(ID_VIVIENDA);

        ValidationException e = assertThrows(ValidationException.class, () -> service.eliminar(ID_VIVIENDA));

        assertEquals("No se puede eliminar una vivienda con solicitudes.", e.getMessage());
        assertSame(fk, e.getCause());
    }

    @Test
    void unClienteNoPuedeEditarLaViviendaDeOtro() {
        when(viviendaDAO.buscarPorId(ID_VIVIENDA)).thenReturn(Optional.of(vivienda(ID_CLIENTE + 1)));

        assertThrows(AccessDeniedException.class,
            () -> service.editar(ID_VIVIENDA, "Casa", "Calle Sol 1", "41010", "Sevilla", null));

        verify(viviendaDAO, never()).actualizar(any());
    }

    @Test
    void unClienteNoPuedeEliminarLaViviendaDeOtro() {
        when(viviendaDAO.buscarPorId(ID_VIVIENDA)).thenReturn(Optional.of(vivienda(ID_CLIENTE + 1)));

        assertThrows(AccessDeniedException.class, () -> service.eliminar(ID_VIVIENDA));

        verify(viviendaDAO, never()).eliminar(ID_VIVIENDA);
    }

    @Test
    void editarUnaViviendaQueYaNoExisteNoLlegaAActualizar() {
        when(viviendaDAO.buscarPorId(ID_VIVIENDA)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
            () -> service.editar(ID_VIVIENDA, "Casa", "Calle Sol 1", "41010", "Sevilla", null));

        verify(viviendaDAO, never()).actualizar(any());
    }

    @Test
    void crearConCodigoPostalEnBlancoSeRechazaAntesDeTocarLaBase() {
        assertThrows(ValidationException.class,
            () -> service.crear("Casa", "Calle Sol 1", "   ", "Sevilla", null));

        verify(viviendaDAO, never()).insertar(any());
    }

    @Test
    void crearRecortaLosEspaciosYLaDejaEnNombreDelClienteDeLaSesion() {
        Vivienda v = service.crear("  Casa  ", " Calle Sol 1 ", " 41010 ", " Sevilla ", null);

        assertEquals("Casa", v.getAlias());
        assertEquals("41010", v.getCodigoPostal());
        assertEquals(ID_CLIENTE, v.getIdCliente());
        verify(viviendaDAO).insertar(v);
    }

    private static Vivienda vivienda(int idCliente) {
        Vivienda v = new Vivienda();
        v.setIdVivienda(ID_VIVIENDA);
        v.setIdCliente(idCliente);
        return v;
    }
}
