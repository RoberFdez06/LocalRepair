package com.localrepair.services.ai;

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
}
