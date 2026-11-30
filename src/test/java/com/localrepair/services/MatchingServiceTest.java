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
import com.localrepair.dto.TrabajoProfesionalDTO;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.models.Cita;
import com.localrepair.models.Profesional;
import com.localrepair.repository.CitaDAO;
import com.localrepair.repository.ProfesionalDAO;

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

        MatchingService matching = new MatchingService(proDaoMock, new DaosFalsos.Solicitudes(),
            new ViviendaDAOFake(), citaDaoMock);

        List<RecomendacionDTO> recs = matching.calcularRecomendaciones(1, "41749");
        assertFalse(recs.isEmpty());
        assertEquals(2, recs.size());
        // El profesional con mismo CP debe quedar en primer lugar por cercanía (40 pts de cercanía)
        assertEquals(1, recs.get(0).idProfesional());
        assertTrue(recs.get(0).puntuacionCalculada() > recs.get(1).puntuacionCalculada());
    }

    // Tasa de éxito. El profesional de prueba tiene el resto fijo: mismo CP (40), media 5 (30) y agenda
    // libre (20), así que la puntuación final es 90 más los puntos de éxito.
    private static final int ID_PRO = 7;
    private static final double BASE_SIN_EXITO = 90.0;

    private final DaosFalsos.Solicitudes solicitudes = new DaosFalsos.Solicitudes();
    private int siguienteSolicitud = 1;

    private void trabajo(EstadoSolicitud estado, boolean canceladaPorCliente, boolean proInjustificada) {
        solicitudes.trabajos.add(new TrabajoProfesionalDTO(ID_PRO, siguienteSolicitud++, estado,
            canceladaPorCliente, proInjustificada));
    }

    private RecomendacionDTO recomendar() {
        Profesional pro = new Profesional();
        pro.setIdUsuario(ID_PRO);
        pro.setNombre("Ana");
        pro.setApellidos("Ruiz");
        pro.setCodigoPostalBase("41749");
        pro.setPuntuacionMedia(new BigDecimal("5.0"));
        MatchingService matching = new MatchingService(new ProfesionalDAOFake(List.of(pro)), solicitudes,
            new ViviendaDAOFake(), new CitaDAOFake());
        List<RecomendacionDTO> recs = matching.calcularRecomendaciones(1, "41749");
        assertEquals(1, recs.size());
        return recs.get(0);
    }

    @Test
    void sinTrabajosCerradosDaCincoPuntos() {
        assertEquals(BASE_SIN_EXITO + 5.0, recomendar().puntuacionCalculada());
    }

    @Test
    void obrasAbiertasOEnDisputaNoCuentan() {
        trabajo(EstadoSolicitud.CITA_CONFIRMADA, false, false);
        trabajo(EstadoSolicitud.EN_PROCESO, false, false);
        trabajo(EstadoSolicitud.EN_DISPUTA, false, false);
        assertEquals(BASE_SIN_EXITO + 5.0, recomendar().puntuacionCalculada());
    }

    @Test
    void todoTerminadoBienDaDiezPuntos() {
        trabajo(EstadoSolicitud.PAGADO, false, false);
        trabajo(EstadoSolicitud.PAGADO, false, false);
        trabajo(EstadoSolicitud.FINALIZADO, false, false);
        RecomendacionDTO rec = recomendar();
        assertEquals(BASE_SIN_EXITO + 10.0, rec.puntuacionCalculada());
        assertTrue(rec.motivo().contains("Éxito"));
    }

    @Test
    void cancelacionInjustificadaDelProfesionalResta() {
        trabajo(EstadoSolicitud.PAGADO, false, false);
        trabajo(EstadoSolicitud.FINALIZADO, false, false);
        trabajo(EstadoSolicitud.CANCELADO_PRO, false, true);
        // 2 de 3: 6,67 puntos, y el total se redondea a un decimal.
        RecomendacionDTO rec = recomendar();
        assertEquals(96.7, rec.puntuacionCalculada());
        // Las cuatro cifras con el mismo formato y coma decimal.
        assertEquals("Cercanía: 40,0 pts | Reputación: 30,0 pts | Disponibilidad: 20,0 pts | Éxito: 6,7 pts",
            rec.motivo());
    }

    @Test
    void cancelacionJustificadaDelProfesionalNoResta() {
        trabajo(EstadoSolicitud.PAGADO, false, false);
        trabajo(EstadoSolicitud.CANCELADO_PRO, false, false);
        assertEquals(BASE_SIN_EXITO + 10.0, recomendar().puntuacionCalculada());
    }

    @Test
    void cancelacionDelClienteNoResta() {
        trabajo(EstadoSolicitud.PAGADO, false, false);
        trabajo(EstadoSolicitud.CANCELADO_CLIENTE, true, false);
        assertEquals(BASE_SIN_EXITO + 10.0, recomendar().puntuacionCalculada());
    }

    @Test
    void disputaPerdidaResta() {
        trabajo(EstadoSolicitud.PAGADO, false, false);
        trabajo(EstadoSolicitud.PAGADO, false, false);
        trabajo(EstadoSolicitud.PAGADO, false, false);
        // Reembolsada por el administrador: CANCELADO_CLIENTE sin cancelación del cliente.
        trabajo(EstadoSolicitud.CANCELADO_CLIENTE, false, false);
        assertEquals(BASE_SIN_EXITO + 7.5, recomendar().puntuacionCalculada());
    }

    @Test
    void disputaGanadaCuentaComoBien() {
        // Liberada por el administrador: acaba en PAGADO como cualquier obra pagada.
        trabajo(EstadoSolicitud.PAGADO, false, false);
        assertEquals(BASE_SIN_EXITO + 10.0, recomendar().puntuacionCalculada());
    }

    @Test
    void soloCuentanLosTrabajosDeCadaProfesional() {
        solicitudes.trabajos.add(new TrabajoProfesionalDTO(ID_PRO + 1, 99, EstadoSolicitud.CANCELADO_PRO, false, true));
        trabajo(EstadoSolicitud.PAGADO, false, false);
        assertEquals(BASE_SIN_EXITO + 10.0, recomendar().puntuacionCalculada());
    }

    @Test
    void formulaDePuntosDeExito() {
        assertEquals(5.0, MatchingService.puntosExito(0, 0));
        assertEquals(10.0, MatchingService.puntosExito(4, 0));
        assertEquals(0.0, MatchingService.puntosExito(0, 2));
        assertEquals(2.5, MatchingService.puntosExito(1, 3));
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

    private static class ViviendaDAOFake extends com.localrepair.repository.jdbc.ViviendaDAOJdbc {}
}
