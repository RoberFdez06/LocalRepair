package com.localrepair.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.NivelUrgencia;

// Textos legibles que comparten las vistas y los avisos de los servicios.
class TextosEnumTest {

    @Test
    void fechasEnFormatoEspanol() {
        assertEquals("23/11/2026", TextosEnum.fecha(LocalDate.of(2026, 11, 23)));
        assertEquals("05/01/2027 09:30", TextosEnum.fechaHora(LocalDateTime.of(2027, 1, 5, 9, 30)));
        assertEquals("08:00", TextosEnum.hora(LocalTime.of(8, 0)));
        assertEquals("-", TextosEnum.fecha(null));
    }

    @Test
    void estadosSinCodigosInternos() {
        assertEquals("En camino", TextosEnum.solicitud(EstadoSolicitud.EN_CAMINO));
        assertEquals("Urgente 24 h", TextosEnum.urgencia(NivelUrgencia.URGENTE_24H));
        for (EstadoSolicitud e : EstadoSolicitud.values()) {
            assertFalse(TextosEnum.de(e).contains("_"), e.name());
        }
    }

    @Test
    void avisoDeCuentaCongeladaExplicaQueHacer() {
        String texto = TextosEnum.avisoCuentaNoActiva(EstadoCuenta.CONGELADO_REVISION, "no puedes emitir presupuestos");

        assertTrue(texto.startsWith("Tu cuenta está congelada en revisión: no puedes emitir presupuestos."));
        assertTrue(texto.contains("Puedes terminar las obras en curso."));
        assertEquals("Tu cuenta está bloqueada: no puedes explorar el marketplace.",
            TextosEnum.avisoCuentaNoActiva(EstadoCuenta.BLOQUEADO, "no puedes explorar el marketplace"));
    }
}
