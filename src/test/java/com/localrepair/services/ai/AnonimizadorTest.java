package com.localrepair.services.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AnonimizadorTest {

    @Test
    void testAnonimizarEmailYTelefono() {
        String texto = "Hola soy Roberto, mi correo es roberto@example.com y mi móvil 600112233.";
        String anonimizado = Anonimizador.anonimizar(texto);

        assertFalse(anonimizado.contains("roberto@example.com"));
        assertFalse(anonimizado.contains("600112233"));
        assertTrue(anonimizado.contains("[EMAIL]"));
        assertTrue(anonimizado.contains("[TELEFONO]"));
    }

    @Test
    void testAnonimizarDireccionYDocumento() {
        String texto = "Vivo en Calle Real 14, piso 2B con DNI 12345678Z en CP 41749.";
        String anonimizado = Anonimizador.anonimizar(texto);

        assertFalse(anonimizado.contains("Calle Real 14"));
        assertFalse(anonimizado.contains("12345678Z"));
        assertFalse(anonimizado.contains("41749"));
        assertTrue(anonimizado.contains("[DOCUMENTO]"));
        assertTrue(anonimizado.contains("[CP]"));
    }

    @Test
    void testAnonimizarCif() {
        String texto = "Factura a la empresa B12345674, la otra es b-1234567-4 y la sede Q2826000H.";
        String anonimizado = Anonimizador.anonimizar(texto);

        assertFalse(anonimizado.contains("B12345674"));
        assertFalse(anonimizado.contains("1234567"));
        assertFalse(anonimizado.contains("Q2826000H"));
        assertTrue(anonimizado.contains("[DOCUMENTO]"));
    }

    @Test
    void testAnonimizarDniYNieConSeparadores() {
        String texto = "Mi DNI es 12345678-Z y mi NIE X-1234567-L.";
        String anonimizado = Anonimizador.anonimizar(texto);

        assertFalse(anonimizado.contains("12345678"));
        assertFalse(anonimizado.contains("1234567"));
        assertTrue(anonimizado.contains("[DOCUMENTO]"));
    }

    @Test
    void testNumerosEnFrasesNormalesNoSeTapan() {
        assertEquals("pague 12345678 y luego", Anonimizador.anonimizar("pague 12345678 y luego"));
        assertEquals("voy a 1234567 8 veces", Anonimizador.anonimizar("voy a 1234567 8 veces"));
    }

    // Un número de teléfono seguido de texto no es un documento.
    @Test
    void testTelefonoNoSeTomaComoDocumento() {
        String anonimizado = Anonimizador.anonimizar("Llámame al 600 112 233 y revisa la caldera.");

        assertTrue(anonimizado.contains("[TELEFONO]"));
        assertFalse(anonimizado.contains("[DOCUMENTO]"));
    }
}
