package com.localrepair.services;

import com.localrepair.dto.RangoFechasDTO;
import com.localrepair.enums.PeriodoDashboard;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;

// Cálculos de fechas y comparaciones de la analítica (RF-26). Sin base de datos, para poder probarlos.
final class PeriodosDashboard {
    static final int MESES_GRAFICO = 6;

    private PeriodosDashboard() {
    }

    // El tramo actual llega hasta el final de hoy.
    // 30 días: hoy y los 29 días anteriores. 6 meses: desde el día 1 del mes de hace 5 meses.
    static RangoFechasDTO rangoActual(PeriodoDashboard periodo, LocalDate hoy) {
        LocalDate desde = switch (periodo) {
            case ULTIMOS_30_DIAS -> hoy.minusDays(29);
            case ULTIMOS_6_MESES -> hoy.withDayOfMonth(1).minusMonths(MESES_GRAFICO - 1L);
        };
        return new RangoFechasDTO(desde.atStartOfDay(), hoy.plusDays(1).atStartOfDay());
    }

    // 30 días: los 30 días justo antes. 6 meses: el mismo tramo movido 6 meses atrás.
    // El fin se calcula desde hoy y no desde mañana. Así, con hoy 30/12 el tramo llega hasta el 30/06 incluido.
    static RangoFechasDTO rangoAnterior(PeriodoDashboard periodo, LocalDate hoy) {
        LocalDateTime desde = rangoActual(periodo, hoy).desde();
        return switch (periodo) {
            case ULTIMOS_30_DIAS -> new RangoFechasDTO(desde.minusDays(30), desde);
            case ULTIMOS_6_MESES -> new RangoFechasDTO(desde.minusMonths(6),
                hoy.minusMonths(6).plusDays(1).atStartOfDay());
        };
    }

    // Porcentaje de cambio con un decimal. Null si el periodo anterior es 0, para no dividir por cero.
    static Double variacionPorcentaje(BigDecimal actual, BigDecimal anterior) {
        if (anterior == null || anterior.signum() == 0) {
            return null;
        }
        BigDecimal ahora = actual == null ? BigDecimal.ZERO : actual;
        return ahora.subtract(anterior)
            .multiply(BigDecimal.valueOf(100))
            .divide(anterior, 1, RoundingMode.HALF_UP)
            .doubleValue();
    }

    static Double variacionPorcentaje(int actual, int anterior) {
        return variacionPorcentaje(BigDecimal.valueOf(actual), BigDecimal.valueOf(anterior));
    }

    // Diferencia en minutos entre dos tiempos medios. Null si alguno de los dos periodos no tiene obras.
    static Long diferenciaMinutos(double actualHoras, double anteriorHoras) {
        if (actualHoras <= 0 || anteriorHoras <= 0) {
            return null;
        }
        return Math.round((actualHoras - anteriorHoras) * 60);
    }

    // Los últimos meses en orden, del más antiguo al actual. Los meses sin cobros valen 0.
    static Map<YearMonth, BigDecimal> completarMeses(Map<YearMonth, BigDecimal> porMes, YearMonth mesActual) {
        Map<YearMonth, BigDecimal> meses = new LinkedHashMap<>();
        for (int i = MESES_GRAFICO - 1; i >= 0; i--) {
            YearMonth mes = mesActual.minusMonths(i);
            BigDecimal valor = porMes == null ? null : porMes.get(mes);
            meses.put(mes, valor == null ? BigDecimal.ZERO : valor);
        }
        return meses;
    }
}
