package com.localrepair.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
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
