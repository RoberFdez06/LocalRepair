package com.localrepair.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import com.localrepair.exceptions.InvalidValueRangeException;
import com.localrepair.exceptions.ValidationException;

class ValidadorTest {

    @Test
    void testEmailValidoEInvalido() {
        assertTrue(Validador.esEmailValido("usuario@localrepair.es"));
        assertFalse(Validador.esEmailValido("correo-invalido"));
        assertFalse(Validador.esEmailValido(null));
    }

    @Test
    void testTelefonoValidoEInvalido() {
        assertTrue(Validador.esTelefonoValido("612345678"));
        assertFalse(Validador.esTelefonoValido("123"));
        assertFalse(Validador.esTelefonoValido("letras"));
    }

    @Test
    void testDniConSuLetra() {
        assertTrue(Validador.esNifValido("12345678Z"));
        assertTrue(Validador.esNifValido("11111111H"));
        assertFalse(Validador.esNifValido("12345678A"));
        assertFalse(Validador.esNifValido("1234567Z"));
        assertFalse(Validador.esNifValido("123456789Z"));
    }

    @Test
    void testNieConSuLetra() {
        assertTrue(Validador.esNifValido("X1234567L"));
        assertTrue(Validador.esNifValido("Y1234567X"));
        assertTrue(Validador.esNifValido("Z1234567R"));
        assertFalse(Validador.esNifValido("X1234567A"));
        // La misma letra no sirve con otra inicial.
        assertFalse(Validador.esNifValido("Y1234567L"));
        assertFalse(Validador.esNifValido("X123456L"));
    }

    @Test
    void testCifConSuControl() {
        assertTrue(Validador.esNifValido("B12345674"));
        assertTrue(Validador.esNifValido("Q2826000H"));
        // G admite el control como dígito o como letra.
        assertTrue(Validador.esNifValido("G12345674"));
        assertTrue(Validador.esNifValido("G1234567D"));
        assertFalse(Validador.esNifValido("B12345675"));
        // B exige dígito y Q exige letra.
        assertFalse(Validador.esNifValido("B1234567D"));
        assertFalse(Validador.esNifValido("Q28260008"));
        // Letra inicial que no corresponde a ningún tipo de entidad.
        assertFalse(Validador.esNifValido("I12345674"));
    }

    @Test
    void testNifSeNormalizaSinEspaciosNiGuionesYEnMayusculas() {
        assertEquals("12345678Z", Validador.exigirNif(" 12345678z "));
        assertEquals("X1234567L", Validador.exigirNif("x-1234567-l"));
        assertEquals("B12345674", Validador.exigirNif("b 1234 5674"));
    }

    @Test
    void testNifVacioOFalsoSeRechaza() {
        assertFalse(Validador.esNifValido(null));
        assertFalse(Validador.esNifValido(""));
        assertThrows(ValidationException.class, () -> Validador.exigirNif(null));
        assertThrows(ValidationException.class, () -> Validador.exigirNif("   "));
        assertThrows(ValidationException.class, () -> Validador.exigirNif("12345678A"));
        assertThrows(ValidationException.class, () -> Validador.exigirNif("sin nif"));
    }

    @Test
    void testCampoObligatorio() {
        assertDoesNotThrow(() -> Validador.exigirNoVacio("título", "Fuga en el baño"));
        assertThrows(ValidationException.class, () -> Validador.exigirNoVacio("título", "   "));
        assertThrows(ValidationException.class, () -> Validador.exigirNoVacio("título", null));
    }

    @Test
    void testTarifaEntreCentimoYQuinientos() {
        assertDoesNotThrow(() -> Validador.exigirTarifaValida(new BigDecimal("0.01")));
        assertDoesNotThrow(() -> Validador.exigirTarifaValida(new BigDecimal("500.00")));
        assertThrows(InvalidValueRangeException.class, () -> Validador.exigirTarifaValida(new BigDecimal("-50")));
        assertThrows(InvalidValueRangeException.class, () -> Validador.exigirTarifaValida(new BigDecimal("500.01")));
    }
}
