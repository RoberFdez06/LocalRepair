package com.localrepair.services.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import com.localrepair.dto.TriajeResultadoDTO;
import com.localrepair.enums.NivelUrgencia;

class AIServiceClientMockTest {

    private final AsistenteIA asistente = new AIServiceClientMock(5);

    @Test
    void testTriajeFontaneriaEmergencia() {
        TriajeResultadoDTO resultado = asistente.triarAveria("Tengo una fuga de agua grave bajo el lavabo y se inunda todo");
        assertNotNull(resultado);
        assertEquals("Fontanería", resultado.categoria());
        assertEquals(NivelUrgencia.EMERGENCIA, resultado.urgencia());
    }

    @Test
    void testTriajeElectricidad() {
        TriajeResultadoDTO resultado = asistente.triarAveria("Salta el diferencial de la luz cada vez que pongo el horno");
        assertNotNull(resultado);
        assertEquals("Electricidad", resultado.categoria());
        assertEquals(NivelUrgencia.URGENTE_24H, resultado.urgencia());
    }

    @Test
    void testRedactarPresupuesto() {
        String propuesta = asistente.redactarPresupuesto("Cambiar llave de paso y latiguillo. 2 horas.");
        assertNotNull(propuesta);
        assertTrue(propuesta.contains("PROPUESTA DE INTERVENCIÓN TÉCNICA"));
        assertTrue(propuesta.contains("GARANTÍA"));
    }

    @Test
    void testServiBot() {
        String respuesta = asistente.consultarServiBot("¿Cuál es el plazo de garantía legal de la reparación?");
        assertNotNull(respuesta);
        assertTrue(respuesta.contains("6 meses"));
    }
}
