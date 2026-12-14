package com.localrepair.services.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.localrepair.dto.TriajeResultadoDTO;
import com.localrepair.enums.NivelUrgencia;
import com.localrepair.exceptions.AIServiceUnavailableException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

// RNF-14: una respuesta rara de la IA nunca debe romper la app, solo dejar seguir en modo manual.
class AIServiceClientTest {

    @Test
    void respuestaCorrectaSeConvierteEnTriaje() {
        TriajeResultadoDTO t = AIServiceClient.parsearTriaje(
            "{\"categoria\":\"Fontanería\",\"urgencia\":\"URGENTE_24H\",\"repuestos\":[\"Junta\",\"Latiguillo\"]}");

        assertEquals("Fontanería", t.categoria());
        assertEquals(NivelUrgencia.URGENTE_24H, t.urgencia());
        assertEquals(2, t.repuestos().size());
        assertTrue(t.usaIA());
    }

    @Test
    void sinRepuestosElArrayVacioEsValido() {
        TriajeResultadoDTO t = AIServiceClient.parsearTriaje(
            "{\"categoria\":\"Electricidad\",\"urgencia\":\"NORMAL\",\"repuestos\":[]}");

        assertTrue(t.repuestos().isEmpty());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        "   ",
        "null",
        "no es json {{",
        "[]",
        "{}",
        "{\"categoria\":\"Fontanería\",\"urgencia\":\"NORMAL\"}",
        "{\"urgencia\":\"NORMAL\",\"repuestos\":[]}",
        "{\"categoria\":\"Fontanería\",\"repuestos\":[]}",
        "{\"categoria\":\"Fontanería\",\"urgencia\":\"MUY_URGENTE\",\"repuestos\":[]}",
        "{\"categoria\":\"Fontanería\",\"urgencia\":\"NORMAL\",\"repuestos\":\"Junta\"}",
        "{\"categoria\":\"Fontanería\",\"urgencia\":\"NORMAL\",\"repuestos\":[{\"a\":1}]}",
        "{\"categoria\":\"Fontanería\",\"urgencia\":null,\"repuestos\":[]}"
    })
    void unaRespuestaIncompletaOMalformadaDejaSeguirEnModoManual(String cuerpo) {
        assertThrows(AIServiceUnavailableException.class, () -> AIServiceClient.parsearTriaje(cuerpo));
    }

    @Test
    void sinHttpsLaIANoSeUsaNiSeEnviaLaClave() {
        AIServiceClient http = new AIServiceClient("http://ia.example.com", "clave-de-prueba", 5);
        AIServiceClient vacia = new AIServiceClient(null, null, 5);

        assertThrows(AIServiceUnavailableException.class, () -> http.consultarServiBot("hola"));
        assertThrows(AIServiceUnavailableException.class, () -> vacia.redactarPresupuesto("notas"));
    }
}
