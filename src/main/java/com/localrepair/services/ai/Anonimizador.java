package com.localrepair.services.ai;

import java.util.regex.Pattern;

// Limpieza de datos personales identificables (PII) antes de enviar texto a modelos externos o auditoría (RNF-02).
public final class Anonimizador {

    private static final Pattern PATRON_EMAIL = Pattern.compile(
        "[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");

    private static final Pattern PATRON_TELEFONO = Pattern.compile(
        "(?:\\+34|0034)?[\\s.-]?[6789]\\d{2}[\\s.-]?\\d{3}[\\s.-]?\\d{3}");

    // DNI y NIE, juntos o con guion. Con espacios se taparían frases normales.
    private static final Pattern PATRON_DNI_NIE = Pattern.compile(
        "\\b(?:\\d{8}|[XYZxyz]-?\\d{7})-?[A-Za-z]\\b|\\b\\d{7}[A-Za-z]\\b");

    // CIF: letra de entidad, 7 números y control (dígito o letra).
    private static final Pattern PATRON_CIF = Pattern.compile(
        "(?i)\\b[ABCDEFGHJNPQRSUVW]-?\\d{7}-?[0-9A-J]\\b");

    private static final Pattern PATRON_DIRECCION = Pattern.compile(
        "(?i)\\b(c\\/|calle|avenida|avda\\.?|plaza|paseo|carretera)\\s+[^,\\n.]{3,40}");

    private static final Pattern PATRON_CP = Pattern.compile(
        "\\b(0[1-9]|[1-4]\\d|5[0-2])\\d{3}\\b");

    private Anonimizador() {
    }

    public static String anonimizar(String texto) {
        if (texto == null || texto.isBlank()) {
            return "";
        }
        String limpio = texto;
        limpio = PATRON_EMAIL.matcher(limpio).replaceAll("[EMAIL]");
        // Los documentos van antes que el teléfono: sus números se pueden confundir con uno.
        limpio = PATRON_DNI_NIE.matcher(limpio).replaceAll("[DOCUMENTO]");
        limpio = PATRON_CIF.matcher(limpio).replaceAll("[DOCUMENTO]");
        limpio = PATRON_TELEFONO.matcher(limpio).replaceAll("[TELEFONO]");
        limpio = PATRON_DIRECCION.matcher(limpio).replaceAll("[DIRECCION]");
        limpio = PATRON_CP.matcher(limpio).replaceAll("[CP]");
        return limpio;
    }
}
