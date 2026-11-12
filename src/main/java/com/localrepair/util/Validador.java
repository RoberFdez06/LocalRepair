package com.localrepair.util;

import com.localrepair.exceptions.InvalidValueRangeException;
import com.localrepair.exceptions.ValidationException;
import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Pattern;

public final class Validador {
    public static final BigDecimal TARIFA_MIN = new BigDecimal("0.01");
    public static final BigDecimal TARIFA_MAX = new BigDecimal("500.00");

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)*\\.[A-Za-z]{2,}$");
    private static final Pattern TELEFONO = Pattern.compile("^\\+?[0-9]{9,15}$");

    private Validador() {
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
