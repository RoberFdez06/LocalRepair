package com.localrepair.util;

import com.localrepair.exceptions.InvalidValueRangeException;
import com.localrepair.exceptions.ValidationException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class Validador {
    public static final BigDecimal TARIFA_MIN = new BigDecimal("0.01");
    public static final BigDecimal TARIFA_MAX = new BigDecimal("500.00");

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(?:\\.[\\w-]+){0,10}\\.[A-Za-z]{2,}$");
    private static final Pattern TELEFONO = Pattern.compile("^\\+?[0-9]{9,15}$");
    private static final Pattern DNI = Pattern.compile("^\\d{8}[A-Z]$");
    private static final Pattern NIE = Pattern.compile("^[XYZ]\\d{7}[A-Z]$");
    private static final Pattern CIF = Pattern.compile("^[ABCDEFGHJNPQRSUVW]\\d{7}[0-9A-J]$");
    // Tablas oficiales: la posición de cada letra es el resultado del cálculo de control.
    private static final String LETRAS_DNI = "TRWAGMYFPDXBNJZSQVHLCKE";
    private static final String LETRAS_CIF = "JABCDEFGHI";

    private Validador() {
    }

    // Sin espacios ni guiones y en mayúsculas: así se comprueba y así se guarda.
    public static String normalizarNif(String nif) {
        return nif == null ? "" : nif.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }

    // DNI, NIE o CIF con su letra o dígito de control correcto.
    public static boolean esNifValido(String nif) {
        String n = normalizarNif(nif);
        if (DNI.matcher(n).matches()) {
            return n.charAt(8) == letraDni(n.substring(0, 8));
        }
        if (NIE.matcher(n).matches()) {
            // En un NIE las letras X, Y y Z valen 0, 1 y 2.
            String numero = String.valueOf("XYZ".indexOf(n.charAt(0))) + n.substring(1, 8);
            return n.charAt(8) == letraDni(numero);
        }
        return CIF.matcher(n).matches() && tieneControlCif(n);
    }

    // Devuelve el NIF normalizado. Los mensajes no repiten el valor.
    public static String exigirNif(String nif) {
        String normalizado = normalizarNif(nif);
        exigirNoVacio("NIF", normalizado);
        if (!esNifValido(normalizado)) {
            throw new ValidationException("El NIF no es válido.", List.of("NIF"));
        }
        return normalizado;
    }

    private static char letraDni(String numero) {
        return LETRAS_DNI.charAt(Integer.parseInt(numero) % 23);
    }

    private static boolean tieneControlCif(String cif) {
        int suma = 0;
        for (int i = 1; i <= 7; i++) {
            int cifra = cif.charAt(i) - '0';
            if (i % 2 == 0) {
                suma += cifra;
            } else {
                // Las posiciones impares se doblan y se suman las cifras del resultado.
                suma += cifra * 2 / 10 + cifra * 2 % 10;
            }
        }
        int control = (10 - suma % 10) % 10;
        boolean digitoCorrecto = cif.charAt(8) == '0' + control;
        boolean letraCorrecta = cif.charAt(8) == LETRAS_CIF.charAt(control);
        // Según el tipo de entidad, el control es obligatoriamente dígito, letra o cualquiera de los dos.
        char tipo = cif.charAt(0);
        if ("ABEH".indexOf(tipo) >= 0) {
            return digitoCorrecto;
        }
        if ("NPQRSW".indexOf(tipo) >= 0) {
            return letraCorrecta;
        }
        return digitoCorrecto || letraCorrecta;
    }

    public static boolean esEmailValido(String email) {
        return email != null && EMAIL.matcher(email.trim()).matches();
    }

    public static boolean esTelefonoValido(String telefono) {
        return telefono != null && TELEFONO.matcher(telefono.replace(" ", "").trim()).matches();
    }

    public static void exigirNoVacio(String campo, String valor) {
        if (valor == null || valor.isBlank()) {
            throw new ValidationException("El campo \"" + campo + "\" es obligatorio.", List.of(campo));
        }
    }

    public static void exigirRango(String campo, BigDecimal valor, BigDecimal min, BigDecimal max) {
        if (valor == null) {
            throw new ValidationException("El campo \"" + campo + "\" es obligatorio.", List.of(campo));
        }
        if (valor.compareTo(min) < 0 || valor.compareTo(max) > 0) {
            throw new InvalidValueRangeException(
                "El campo \"" + campo + "\" debe estar entre " + min + " y " + max + ".");
        }
    }

    public static void exigirPositivo(String campo, BigDecimal valor) {
        if (valor == null) {
            throw new ValidationException("El campo \"" + campo + "\" es obligatorio.", List.of(campo));
        }
        if (valor.signum() <= 0) {
            throw new InvalidValueRangeException("El campo \"" + campo + "\" debe ser mayor que cero.");
        }
    }

    public static void exigirTarifaValida(BigDecimal tarifa) {
        exigirRango("tarifa por hora", tarifa, TARIFA_MIN, TARIFA_MAX);
    }

    public static final BigDecimal HORAS_MAX = new BigDecimal("999.99");
    public static final BigDecimal IMPORTE_MAX = new BigDecimal("999999.99");

    public static void exigirNoNegativo(String campo, BigDecimal valor) {
        if (valor == null) {
            throw new ValidationException("El campo \"" + campo + "\" es obligatorio.", List.of(campo));
        }
        if (valor.signum() < 0) {
            throw new InvalidValueRangeException("El campo \"" + campo + "\" no puede ser negativo.");
        }
    }

    // Horas > 0 y dentro de DECIMAL(5,2); materiales >= 0 y dentro de DECIMAL(8,2).
    public static void exigirDatosPresupuesto(BigDecimal horas, BigDecimal tarifa, BigDecimal materiales) {
        exigirPositivo("horas estimadas", horas);
        exigirRango("horas estimadas", horas, new BigDecimal("0.01"), HORAS_MAX);
        exigirTarifaValida(tarifa);
        exigirNoNegativo("coste de materiales", materiales);
        exigirRango("coste de materiales", materiales, BigDecimal.ZERO, IMPORTE_MAX);
        if (horas.multiply(tarifa).add(materiales).compareTo(IMPORTE_MAX) > 0) {
            throw new InvalidValueRangeException("El importe total supera el máximo permitido.");
        }
    }

    // Texto obligatorio y con un máximo de caracteres (por ejemplo, el motivo de una cancelación).
    public static void exigirTexto(String campo, String valor, int maximo) {
        exigirNoVacio(campo, valor);
        if (valor.trim().length() > maximo) {
            throw new ValidationException("El campo \"" + campo + "\" admite como máximo " + maximo + " caracteres.",
                List.of(campo));
        }
    }
}
