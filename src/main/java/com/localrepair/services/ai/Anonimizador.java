package com.localrepair.services.ai;

import java.util.regex.Pattern;

// Limpieza de datos personales identificables (PII) antes de enviar texto a modelos externos o auditoría (RNF-02).
public final class Anonimizador {

    private static final Pattern PATRON_EMAIL = Pattern.compile(
        "[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");

    private static final Pattern PATRON_TELEFONO = Pattern.compile(
        "(?:\\+34|0034)?[\\s.-]?[6789]\\d{2}[\\s.-]?\\d{3}[\\s.-]?\\d{3}");

    private static final Pattern PATRON_DNI_NIE = Pattern.compile(
        "\\b[XYZxyz]?\\d{7,8}[A-Za-z]\\b");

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
        limpio = PATRON_TELEFONO.matcher(limpio).replaceAll("[TELEFONO]");
        limpio = PATRON_DNI_NIE.matcher(limpio).replaceAll("[DOCUMENTO]");
        limpio = PATRON_DIRECCION.matcher(limpio).replaceAll("[DIRECCION]");
        limpio = PATRON_CP.matcher(limpio).replaceAll("[CP]");
        return limpio;
    }
}
