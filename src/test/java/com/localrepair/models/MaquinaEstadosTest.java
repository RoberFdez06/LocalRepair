package com.localrepair.models;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.exceptions.InvalidStateTransitionException;

class MaquinaEstadosTest {

    @Test
    void testTransicionValidaFlujoPrincipal() {
        SolicitudAveria s = new SolicitudAveria();
        // Inicial es SOLICITUD_ABIERTA
        assertDoesNotThrow(() -> s.transicionarEstado(EstadoSolicitud.PRESUPUESTADA));
        assertDoesNotThrow(() -> s.transicionarEstado(EstadoSolicitud.CITA_CONFIRMADA));
        assertDoesNotThrow(() -> s.transicionarEstado(EstadoSolicitud.EN_CAMINO));
        assertDoesNotThrow(() -> s.transicionarEstado(EstadoSolicitud.EN_PROCESO));
        assertDoesNotThrow(() -> s.transicionarEstado(EstadoSolicitud.FINALIZADO));
        assertDoesNotThrow(() -> s.transicionarEstado(EstadoSolicitud.PAGADO));
    }

    @Test
    void testTransicionInvalidaLanzaExcepcion() {
        SolicitudAveria s = new SolicitudAveria();
        // De SOLICITUD_ABIERTA no se puede saltar directamente a FINALIZADO ni PAGADO
        assertThrows(InvalidStateTransitionException.class, () -> s.transicionarEstado(EstadoSolicitud.FINALIZADO));
        assertThrows(InvalidStateTransitionException.class, () -> s.transicionarEstado(EstadoSolicitud.PAGADO));
    }
}
