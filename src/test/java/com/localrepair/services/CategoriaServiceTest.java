package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.InvalidValueRangeException;
import com.localrepair.exceptions.ReferencedEntityException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Usuario;
import com.localrepair.repository.CategoriaDAO;
import com.localrepair.security.SessionManager;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

// CU-22 / RF-29: alta, edición y baja de categorías con su comisión (RN-03).
class CategoriaServiceTest {

    private final List<CategoriaServicio> guardadas = new ArrayList<>();
    private int acreditaciones;
    private boolean conSolicitudes;
    private CategoriaService service;

    @BeforeEach
    void preparar() {
        sesion(RolUsuario.ADMINISTRADOR);
        service = new CategoriaService(new CategoriaFalsa());
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
    }

    @Test
    void creaCategoriaValidaYRecortaElNombre() {
        CategoriaServicio c = service.crear("  Fontanería ", "Tuberías", new BigDecimal("12.5"), true);

        assertEquals("Fontanería", c.getNombreCategoria());
        assertEquals(new BigDecimal("12.50"), c.getPorcentajeComision());
        assertTrue(c.isRequiereLicencia());
        assertEquals(1, guardadas.size());
    }

    @Test
    void aceptaLosLimitesDelPorcentaje() {
        service.crear("Gratis", null, BigDecimal.ZERO, false);
        service.crear("Todo", "", new BigDecimal("100"), true);

        assertNull(guardadas.get(1).getDescripcion());
        assertEquals(2, guardadas.size());
    }

    @Test
    void rechazaComisionNegativaOMayorDe100() {
        service.crear("Existente", null, BigDecimal.TEN, true);
        assertThrows(InvalidValueRangeException.class,
            () -> service.crear("A", null, new BigDecimal("-0.01"), true));
        assertThrows(InvalidValueRangeException.class,
            () -> service.crear("B", null, new BigDecimal("100.01"), true));
        assertThrows(InvalidValueRangeException.class,
            () -> service.actualizar(1, "C", null, new BigDecimal("150"), true));
        assertEquals(1, guardadas.size());
    }

    @Test
    void rechazaComisionVacia() {
        assertThrows(ValidationException.class, () -> service.crear("A", null, null, true));
    }

    @Test
    void rechazaNombreVacioOMuyLargo() {
        assertThrows(ValidationException.class, () -> service.crear("   ", null, BigDecimal.TEN, true));
        assertThrows(ValidationException.class, () -> service.crear(null, null, BigDecimal.TEN, true));
        assertThrows(ValidationException.class,
            () -> service.crear("x".repeat(CategoriaService.MAX_NOMBRE + 1), null, BigDecimal.TEN, true));
        assertTrue(guardadas.isEmpty());
    }

    @Test
    void rechazaNombreDuplicadoAlCrearYAlEditar() {
        service.crear("Electricidad", null, BigDecimal.TEN, true);
        CategoriaServicio otra = service.crear("Cerrajería", null, BigDecimal.TEN, true);

        assertThrows(DuplicateKeyException.class, () -> service.crear("Electricidad", null, BigDecimal.TEN, true));
        assertThrows(DuplicateKeyException.class,
            () -> service.actualizar(otra.getIdCategoria(), "Electricidad", null, BigDecimal.TEN, true));
        // Guardar con su propio nombre no es un duplicado.
        service.actualizar(otra.getIdCategoria(), "Cerrajería", "Cerraduras", new BigDecimal("8"), false);
        assertEquals("Cerraduras", guardadas.get(1).getDescripcion());
    }

    @Test
    void noBorraUnaCategoriaConAcreditaciones() {
        CategoriaServicio c = service.crear("Gas", null, BigDecimal.TEN, true);
        acreditaciones = 2;

        ValidationException e = assertThrows(ValidationException.class, () -> service.eliminar(c.getIdCategoria()));

        assertTrue(e.getMessage().contains("acreditaciones"));
        assertEquals(1, guardadas.size());
    }

    @Test
    void noBorraUnaCategoriaConSolicitudes() {
        CategoriaServicio c = service.crear("Pintura", null, BigDecimal.TEN, false);
        conSolicitudes = true;

        ValidationException e = assertThrows(ValidationException.class, () -> service.eliminar(c.getIdCategoria()));

        assertTrue(e.getMessage().contains("solicitudes"));
        assertEquals(1, guardadas.size());
    }

    @Test
    void borraUnaCategoriaSinDatosAsociados() {
        CategoriaServicio c = service.crear("Pintura", null, BigDecimal.TEN, false);

        service.eliminar(c.getIdCategoria());

        assertTrue(guardadas.isEmpty());
    }

    @Test
    void soloElAdministradorModificaCategorias() {
        for (RolUsuario rol : new RolUsuario[] {RolUsuario.CLIENTE, RolUsuario.PROFESIONAL}) {
            sesion(rol);
            assertThrows(AccessDeniedException.class, () -> service.crear("X", null, BigDecimal.TEN, true));
            assertThrows(AccessDeniedException.class, () -> service.actualizar(1, "X", null, BigDecimal.TEN, true));
            assertThrows(AccessDeniedException.class, () -> service.eliminar(1));
        }
        assertTrue(guardadas.isEmpty());
    }

    private void sesion(RolUsuario rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(1);
        u.setRol(rol);
        u.setActivo(true);
        SessionManager.getInstance().iniciarSesion(u);
    }

    private class CategoriaFalsa implements CategoriaDAO {
        public int insertar(CategoriaServicio c) {
            c.setIdCategoria(guardadas.size() + 1);
            guardadas.add(c);
            return c.getIdCategoria();
        }
        public boolean actualizar(CategoriaServicio c) { return true; }
        public boolean eliminarSinAcreditaciones(int id) {
            if (acreditaciones > 0) {
                return false;
            }
            if (conSolicitudes) {
                throw new ReferencedEntityException("con solicitudes");
            }
            return guardadas.removeIf(c -> c.getIdCategoria() == id);
        }
        public Optional<CategoriaServicio> buscarPorId(int id) {
            return guardadas.stream().filter(c -> c.getIdCategoria() == id).findFirst();
        }
        public Optional<CategoriaServicio> buscarPorNombre(String nombre) {
            return guardadas.stream().filter(c -> c.getNombreCategoria().equalsIgnoreCase(nombre)).findFirst();
        }
        public List<CategoriaServicio> listar() { return List.copyOf(guardadas); }
    }
}
