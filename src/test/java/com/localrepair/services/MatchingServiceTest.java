package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import com.localrepair.dto.RecomendacionDTO;
import com.localrepair.models.Cita;
import com.localrepair.models.Profesional;
import com.localrepair.repository.CitaDAO;
import com.localrepair.repository.ProfesionalDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.ViviendaDAO;

class MatchingServiceTest {

    @Test
    void testRecomendacionTop3YPrioridadCercania() {
        Profesional pro1 = new Profesional();
        pro1.setIdUsuario(1);
        pro1.setNombre("Juan");
        pro1.setApellidos("Perez");
        pro1.setCodigoPostalBase("41749"); // Mismo CP que cliente
        pro1.setPuntuacionMedia(BigDecimal.valueOf(4.5));

        Profesional pro2 = new Profesional();
        pro2.setIdUsuario(2);
        pro2.setNombre("Carlos");
        pro2.setApellidos("Gomez");
        pro2.setCodigoPostalBase("28001"); // Otra provincia
        pro2.setPuntuacionMedia(BigDecimal.valueOf(4.9));

        ProfesionalDAO proDaoMock = new ProfesionalDAOFake(List.of(pro1, pro2));
        CitaDAO citaDaoMock = new CitaDAOFake();

        MatchingService matching = new MatchingService(proDaoMock, new SolicitudDAOFake(),
            new ViviendaDAOFake(), citaDaoMock);

        List<RecomendacionDTO> recs = matching.calcularRecomendaciones(1, "41749");
        assertFalse(recs.isEmpty());
        assertEquals(2, recs.size());
        // El profesional con mismo CP debe quedar en primer lugar por cercanía (40 pts de cercanía)
        assertEquals(1, recs.get(0).idProfesional());
        assertTrue(recs.get(0).puntuacionCalculada() > recs.get(1).puntuacionCalculada());
    }

    private static class ProfesionalDAOFake implements ProfesionalDAO {
        private final List<Profesional> lista;
        ProfesionalDAOFake(List<Profesional> l) { this.lista = l; }
        public List<Profesional> listarActivosAcreditadosEnCategoria(int idCategoria) { return lista; }
        public void insertar(Profesional p) {}
        public void insertar(Profesional p, java.sql.Connection c) {}
        public Optional<Profesional> buscarPorId(int id) { return Optional.empty(); }
        public boolean actualizar(Profesional p) { return true; }
        public List<Profesional> listar(com.localrepair.enums.EstadoCuenta e) { return lista; }
        public boolean actualizarEstadoCuenta(int id, com.localrepair.enums.EstadoCuenta e) { return true; }
        public boolean actualizarEstadoCuenta(int id, com.localrepair.enums.EstadoCuenta e, java.sql.Connection c) { return true; }
        public int congelarSiActiva(int id, java.sql.Connection c) { return 0; }
        public boolean decrementarCancelaciones(int id, java.sql.Connection c) { return true; }
        public boolean incrementarCancelaciones(int id) { return true; }
        public boolean incrementarCancelaciones(int id, java.sql.Connection c) { return true; }
        public boolean reiniciarCancelaciones(int id) { return true; }
        public boolean reiniciarCancelaciones(int id, java.sql.Connection c) { return true; }
        public boolean actualizarPuntuacionMedia(int id, BigDecimal p) { return true; }
        public boolean actualizarPuntuacionMedia(int id, BigDecimal p, java.sql.Connection c) { return true; }
        public boolean estaAcreditadoEnCategoria(int idProfesional, int idCategoria) { return true; }
    }

    private static class CitaDAOFake implements CitaDAO {
        public List<Cita> listarPorProfesionalEntre(int id, LocalDate d, LocalDate h) { return List.of(); }
        public java.util.Map<Integer, Integer> contarCitasPorProfesionalEntre(List<Integer> ids, LocalDate d, LocalDate h) { return java.util.Map.of(); }
        public boolean existeSolapamiento(int id, LocalDate f, java.time.LocalTime i, java.time.LocalTime fn, java.sql.Connection c) { return false; }
        public boolean existeSolapamientoExcluyendo(int id, LocalDate f, java.time.LocalTime i, java.time.LocalTime fn, int ex, java.sql.Connection c) { return false; }
        public int guardarConTransaccion(Cita c, java.sql.Connection con) { return 1; }
        public Optional<Cita> buscarPorId(int id) { return Optional.empty(); }
        public Optional<Cita> buscarPorPresupuesto(int id) { return Optional.empty(); }
        public Optional<Cita> buscarPorPresupuesto(int id, java.sql.Connection c) { return Optional.empty(); }
        public List<Cita> listarPorProfesional(int id, LocalDate f) { return List.of(); }
        public List<Cita> listarPorCliente(int id) { return List.of(); }
        public boolean actualizarEstado(int id, com.localrepair.enums.EstadoCita e) { return true; }
        public boolean actualizarEstado(int id, com.localrepair.enums.EstadoCita e, java.sql.Connection c) { return true; }
        public boolean actualizarFechaHora(int id, LocalDate f, java.time.LocalTime i, java.time.LocalTime fn, java.sql.Connection c) { return true; }
    }

    private static class SolicitudDAOFake extends com.localrepair.repository.jdbc.SolicitudDAOJdbc {}
    private static class ViviendaDAOFake extends com.localrepair.repository.jdbc.ViviendaDAOJdbc {}
}
