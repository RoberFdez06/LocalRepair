package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.localrepair.dto.MetricasDashboardDTO;
import com.localrepair.dto.RangoFechasDTO;
import com.localrepair.enums.PeriodoDashboard;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.models.Usuario;
import com.localrepair.repository.DashboardDAO;
import com.localrepair.security.SessionManager;

// RF-26 y CU-25: periodos de la analítica, comparación con el periodo anterior y facturación por meses.
class AnaliticaDashboardTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 1);

    private DashboardFalso dao;
    private AdminService service;

    @BeforeEach
    void preparar() {
        dao = new DashboardFalso();
        service = new AdminService(new DaosFalsos.Usuarios(), dao, new DaosFalsos.AuditoriasAdmin());
        sesion(RolUsuario.ADMINISTRADOR);
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
    }

    // Periodos -------------------------------------------------------------

    @Test
    void treintaDiasIncluyeHoyYLos29DiasAnteriores() {
        RangoFechasDTO r = PeriodosDashboard.rangoActual(PeriodoDashboard.ULTIMOS_30_DIAS, HOY);

        assertEquals(LocalDateTime.of(2026, 11, 2, 0, 0), r.desde());
        assertEquals(LocalDateTime.of(2026, 12, 2, 0, 0), r.hasta());
    }

    @Test
    void treintaDiasAnterioresTerminanDondeEmpiezaElActual() {
        RangoFechasDTO r = PeriodosDashboard.rangoAnterior(PeriodoDashboard.ULTIMOS_30_DIAS, HOY);

        assertEquals(LocalDateTime.of(2026, 10, 3, 0, 0), r.desde());
        assertEquals(LocalDateTime.of(2026, 11, 2, 0, 0), r.hasta());
    }

    @Test
    void seisMesesEmpiezaElDiaUnoDelMesDeHaceCincoMeses() {
        RangoFechasDTO r = PeriodosDashboard.rangoActual(PeriodoDashboard.ULTIMOS_6_MESES,
            LocalDate.of(2026, 12, 15));

        assertEquals(LocalDateTime.of(2026, 7, 1, 0, 0), r.desde());
        assertEquals(LocalDateTime.of(2026, 12, 16, 0, 0), r.hasta());
    }

    @Test
    void seisMesesAnterioresEsElMismoTramoMovidoSeisMeses() {
        RangoFechasDTO r = PeriodosDashboard.rangoAnterior(PeriodoDashboard.ULTIMOS_6_MESES,
            LocalDate.of(2026, 12, 15));

        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), r.desde());
        assertEquals(LocalDateTime.of(2026, 6, 16, 0, 0), r.hasta());
    }

    // A final de mes el periodo anterior no debe perder el último día.
    @Test
    void seisMesesAnterioresNoPierdenElTreintaDeJunio() {
        RangoFechasDTO r = PeriodosDashboard.rangoAnterior(PeriodoDashboard.ULTIMOS_6_MESES,
            LocalDate.of(2026, 12, 30));

        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), r.desde());
        assertEquals(LocalDateTime.of(2026, 7, 1, 0, 0), r.hasta());
    }

    @Test
    void seisMesesAnterioresNoPierdenElVeintinueveDeFebreroBisiesto() {
        RangoFechasDTO r = PeriodosDashboard.rangoAnterior(PeriodoDashboard.ULTIMOS_6_MESES,
            LocalDate.of(2028, 8, 30));

        assertEquals(LocalDateTime.of(2027, 9, 1, 0, 0), r.desde());
        assertEquals(LocalDateTime.of(2028, 3, 1, 0, 0), r.hasta());
    }

    @Test
    void seisMesesCruzaElCambioDeAnio() {
        RangoFechasDTO actual = PeriodosDashboard.rangoActual(PeriodoDashboard.ULTIMOS_6_MESES,
            LocalDate.of(2027, 2, 10));
        RangoFechasDTO anterior = PeriodosDashboard.rangoAnterior(PeriodoDashboard.ULTIMOS_6_MESES,
            LocalDate.of(2027, 2, 10));

        assertEquals(LocalDateTime.of(2026, 9, 1, 0, 0), actual.desde());
        assertEquals(LocalDateTime.of(2026, 3, 1, 0, 0), anterior.desde());
        assertEquals(LocalDateTime.of(2026, 8, 11, 0, 0), anterior.hasta());
    }

    // Porcentajes ----------------------------------------------------------

    @Test
    void variacionPositivaConUnDecimal() {
        assertEquals(18.4, PeriodosDashboard.variacionPorcentaje(new BigDecimal("118.40"), new BigDecimal("100")));
    }

    @Test
    void variacionNegativa() {
        assertEquals(-25.0, PeriodosDashboard.variacionPorcentaje(30, 40));
    }

    @Test
    void sinDatosDelPeriodoAnteriorNoDivideEntreCero() {
        assertNull(PeriodosDashboard.variacionPorcentaje(new BigDecimal("50"), BigDecimal.ZERO));
        assertNull(PeriodosDashboard.variacionPorcentaje(5, 0));
    }

    @Test
    void diferenciaDeTiempoEnMinutos() {
        assertEquals(-6L, PeriodosDashboard.diferenciaMinutos(1.0, 1.1));
        assertNull(PeriodosDashboard.diferenciaMinutos(2.0, 0));
        assertNull(PeriodosDashboard.diferenciaMinutos(0, 2.0));
    }

    // Agrupación por meses -------------------------------------------------

    @Test
    void completaLosSeisMesesConCeroYEnOrden() {
        Map<YearMonth, BigDecimal> porMes = new HashMap<>();
        porMes.put(YearMonth.of(2026, 9), new BigDecimal("300.00"));
        porMes.put(YearMonth.of(2026, 12), new BigDecimal("75.50"));

        Map<YearMonth, BigDecimal> meses = PeriodosDashboard.completarMeses(porMes, YearMonth.of(2026, 12));

        assertEquals(List.of(YearMonth.of(2026, 7), YearMonth.of(2026, 8), YearMonth.of(2026, 9),
            YearMonth.of(2026, 10), YearMonth.of(2026, 11), YearMonth.of(2026, 12)), new ArrayList<>(meses.keySet()));
        assertEquals(BigDecimal.ZERO, meses.get(YearMonth.of(2026, 7)));
        assertEquals(new BigDecimal("300.00"), meses.get(YearMonth.of(2026, 9)));
        assertEquals(new BigDecimal("75.50"), meses.get(YearMonth.of(2026, 12)));
    }

    @Test
    void completarMesesCruzandoElCambioDeAnio() {
        Map<YearMonth, BigDecimal> porMes = Map.of(YearMonth.of(2026, 11), new BigDecimal("120.00"),
            YearMonth.of(2027, 2), new BigDecimal("80.00"));

        Map<YearMonth, BigDecimal> meses = PeriodosDashboard.completarMeses(porMes, YearMonth.of(2027, 2));

        assertEquals(List.of(YearMonth.of(2026, 9), YearMonth.of(2026, 10), YearMonth.of(2026, 11),
            YearMonth.of(2026, 12), YearMonth.of(2027, 1), YearMonth.of(2027, 2)), new ArrayList<>(meses.keySet()));
        assertEquals(new BigDecimal("120.00"), meses.get(YearMonth.of(2026, 11)));
        assertEquals(BigDecimal.ZERO, meses.get(YearMonth.of(2027, 1)));
        assertEquals(new BigDecimal("80.00"), meses.get(YearMonth.of(2027, 2)));
    }

    @Test
    void completarMesesConMapaVacioDaSeisCeros() {
        Map<YearMonth, BigDecimal> meses = PeriodosDashboard.completarMeses(Map.of(), YearMonth.of(2026, 12));

        assertEquals(6, meses.size());
        meses.values().forEach(v -> assertEquals(BigDecimal.ZERO, v));
    }

    // Servicio completo ----------------------------------------------------
    // Hoy es 01/12/2026. El tramo actual de 30 días empieza el 02/11/2026 y el anterior el 03/10/2026.

    @Test
    void metricasComparanConElPeriodoAnteriorDeTreintaDias() {
        LocalDateTime actual = LocalDateTime.of(2026, 11, 2, 0, 0);
        LocalDateTime anterior = LocalDateTime.of(2026, 10, 3, 0, 0);
        dao.facturacion.put(actual, new BigDecimal("1184.00"));
        dao.facturacion.put(anterior, new BigDecimal("1000.00"));
        dao.comisiones.put(actual, new BigDecimal("90.00"));
        dao.comisiones.put(anterior, new BigDecimal("120.00"));
        dao.averias.put(actual, 12);
        dao.tiempo.put(actual, 2.0);
        dao.tiempo.put(anterior, 3.0);

        MetricasDashboardDTO m = service.obtenerMetricas(PeriodoDashboard.ULTIMOS_30_DIAS, HOY);

        assertEquals(new BigDecimal("1184.00"), m.facturacion());
        assertEquals(18.4, m.variacionFacturacion());
        assertEquals(new BigDecimal("90.00"), m.comisiones());
        assertEquals(-25.0, m.variacionComisiones());
        assertEquals(12, m.averias());
        assertNull(m.variacionAverias());
        assertEquals(-60L, m.diferenciaTiempoMinutos());
    }

    @Test
    void periodoSinAveriasDaZonasVaciasYSinComparacion() {
        MetricasDashboardDTO m = service.obtenerMetricas(PeriodoDashboard.ULTIMOS_6_MESES, HOY);

        assertTrue(m.incidenciasPorZona().isEmpty());
        assertEquals(0, m.averias());
        assertNull(m.variacionAverias());
        assertNull(m.variacionFacturacion());
        assertNull(m.diferenciaTiempoMinutos());
        assertEquals(6, m.facturacionPorMes().size());
    }

    @Test
    void elGraficoSiempreUsaLosUltimosSeisMeses() {
        service.obtenerMetricas(PeriodoDashboard.ULTIMOS_30_DIAS, HOY);

        assertEquals(LocalDateTime.of(2026, 7, 1, 0, 0), dao.desdeGrafico);
        assertEquals(LocalDateTime.of(2026, 12, 2, 0, 0), dao.hastaGrafico);
    }

    @Test
    void soloElAdministradorVeLaAnalitica() {
        sesion(RolUsuario.CLIENTE);

        assertThrows(AccessDeniedException.class,
            () -> service.obtenerMetricas(PeriodoDashboard.ULTIMOS_6_MESES, HOY));
    }

    private void sesion(RolUsuario rol) {
        SessionManager.getInstance().cerrarSesion();
        Usuario u = new Usuario();
        u.setIdUsuario(1);
        u.setRol(rol);
        u.setActivo(true);
        SessionManager.getInstance().iniciarSesion(u);
    }

    // Devuelve los valores guardados según la fecha de inicio del tramo que se pide.
    // Las pruebas guardan esas fechas escritas a mano, no calculadas con el código que se prueba.
    private static class DashboardFalso implements DashboardDAO {
        final Map<LocalDateTime, BigDecimal> facturacion = new HashMap<>();
        final Map<LocalDateTime, BigDecimal> comisiones = new HashMap<>();
        final Map<LocalDateTime, Integer> averias = new HashMap<>();
        final Map<LocalDateTime, Double> tiempo = new HashMap<>();
        LocalDateTime desdeGrafico;
        LocalDateTime hastaGrafico;

        public Map<String, Integer> incidenciasPorZona(LocalDateTime desde, LocalDateTime hasta) {
            Integer total = averias.get(desde);
            return total == null ? Map.of() : Map.of("Utrera", total);
        }
        public int contarAverias(LocalDateTime desde, LocalDateTime hasta) {
            return averias.getOrDefault(desde, 0);
        }
        public BigDecimal facturacion(LocalDateTime desde, LocalDateTime hasta) {
            return facturacion.getOrDefault(desde, BigDecimal.ZERO);
        }
        public BigDecimal comisiones(LocalDateTime desde, LocalDateTime hasta) {
            return comisiones.getOrDefault(desde, BigDecimal.ZERO);
        }
        public double tiempoMedioResolucionHoras(LocalDateTime desde, LocalDateTime hasta) {
            return tiempo.getOrDefault(desde, 0.0);
        }
        public Map<YearMonth, BigDecimal> facturacionPorMes(LocalDateTime desde, LocalDateTime hasta) {
            desdeGrafico = desde;
            hastaGrafico = hasta;
            return Map.of();
        }
    }
}
