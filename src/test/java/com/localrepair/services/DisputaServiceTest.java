package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.localrepair.dto.DetalleDisputaDTO;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.InvalidStateTransitionException;
import com.localrepair.models.Usuario;
import com.localrepair.security.SessionManager;

// CU-24: detalle de la disputa que ve el administrador antes de decidir.
class DisputaServiceTest {

    private final Map<Integer, DetalleDisputaDTO> filas = new HashMap<>();
    private final List<Integer> consultas = new ArrayList<>();
    private DisputaService service;

    @BeforeEach
    void preparar() {
        sesion(RolUsuario.ADMINISTRADOR);
        service = new DisputaService(id -> {
            consultas.add(id);
            return Optional.ofNullable(filas.get(id));
        });
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
    }

    @Test
    void elAdministradorVeLosDatosYElMotivoSinPrefijo() {
        guardar(5, EstadoSolicitud.EN_DISPUTA, "Solicitud 5: La fuga sigue igual");

        DetalleDisputaDTO d = service.detalle(5);

        assertEquals("La fuga sigue igual", d.motivo());
        assertEquals("Fuga en el baño", d.descripcion());
        assertEquals("Ana López", d.cliente());
        assertEquals("Luis Pérez", d.profesional());
        assertEquals(new BigDecimal("120.00"), d.importeTotal());
        assertEquals(new BigDecimal("12.00"), d.comision());
        assertEquals(EstadoPago.EN_DISPUTA, d.estadoPago());
        assertEquals(new BigDecimal("54.00"), d.adelanto());
    }

    @Test
    void sinRegistroElMotivoEsNulo() {
        guardar(5, EstadoSolicitud.EN_DISPUTA, null);
        guardar(6, EstadoSolicitud.EN_DISPUTA, "Solicitud 6: ");

        assertNull(service.detalle(5).motivo());
        assertNull(service.detalle(6).motivo());
    }

    @Test
    void clienteYProfesionalNoPuedenVerlo() {
        guardar(5, EstadoSolicitud.EN_DISPUTA, "Solicitud 5: Motivo");

        for (RolUsuario rol : List.of(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL)) {
            sesion(rol);
            assertThrows(AccessDeniedException.class, () -> service.detalle(5));
        }
        SessionManager.getInstance().cerrarSesion();
        assertThrows(AccessDeniedException.class, () -> service.detalle(5));
        assertEquals(List.of(), consultas);
    }

    @Test
    void solicitudInexistente() {
        assertThrows(EntityNotFoundException.class, () -> service.detalle(99));
    }

    @Test
    void unaDisputaYaResueltaNoSeMuestra() {
        guardar(5, EstadoSolicitud.PAGADO, "Solicitud 5: Motivo");

        assertThrows(InvalidStateTransitionException.class, () -> service.detalle(5));
    }

    private void guardar(int id, EstadoSolicitud estado, String motivo) {
        filas.put(id, new DetalleDisputaDTO(id, estado, "Fuga en el baño", motivo, "Ana López", "Luis Pérez",
            new BigDecimal("120.00"), new BigDecimal("12.00"), EstadoPago.EN_DISPUTA, new BigDecimal("54.00")));
    }

    private void sesion(RolUsuario rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(1);
        u.setRol(rol);
        u.setActivo(true);
        SessionManager.getInstance().iniciarSesion(u);
    }
}
