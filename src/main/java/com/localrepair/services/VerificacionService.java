package com.localrepair.services;

import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.CodigosVerificacionDTO;
import com.localrepair.exceptions.ValidationException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

// Verificación simulada de correo y teléfono al crear una cuenta (RF-01, RF-33, CU-01).
// Los códigos solo viven en memoria. Es una app de escritorio con un solo usuario a la vez,
// así que basta con guardar una verificación pendiente. Pedir códigos nuevos borra los anteriores.
public class VerificacionService {
    private static final Logger LOG = LoggerConfig.getLogger(VerificacionService.class);

    static final int MINUTOS_VALIDEZ = 10;
    static final int MAX_INTENTOS = 3;
    private static final int CIFRAS = 6;

    static final String CAMPO_CORREO = "codigoCorreo";
    static final String CAMPO_SMS = "codigoSms";
    // Los códigos ya no sirven: caducados, intentos agotados, datos cambiados o sin pedir.
    // La vista lo usa para saber que hay que pedir códigos nuevos.
    static final String CAMPO_VERIFICACION = "verificacion";

    private final Clock reloj;
    private final SecureRandom random = new SecureRandom();
    private Pendiente pendiente;

    // Datos de la verificación en curso. No guarda la contraseña ni el resto del formulario.
    private static final class Pendiente {
        private final String email;
        private final String telefono;
        private final String codigoCorreo;
        private final String codigoSms;
        private final Instant caduca;
        private int fallos;

        private Pendiente(String email, String telefono, String codigoCorreo, String codigoSms, Instant caduca) {
            this.email = email;
            this.telefono = telefono;
            this.codigoCorreo = codigoCorreo;
            this.codigoSms = codigoSms;
            this.caduca = caduca;
        }
    }

    public VerificacionService() {
        this(Clock.systemDefaultZone());
    }

    // El reloj se puede cambiar en las pruebas para simular que pasa el tiempo.
    public VerificacionService(Clock reloj) {
        this.reloj = reloj;
    }

    // Crea dos códigos nuevos para ese correo y teléfono. Los anteriores dejan de valer.
    public synchronized CodigosVerificacionDTO generar(String email, String telefono) {
        String codigoCorreo = nuevoCodigo();
        String codigoSms = nuevoCodigo();
        Instant caduca = reloj.instant().plus(Duration.ofMinutes(MINUTOS_VALIDEZ));
        pendiente = new Pendiente(email, telefono, codigoCorreo, codigoSms, caduca);
        LOG.info("Códigos de verificación generados para un registro pendiente");
        return new CodigosVerificacionDTO(email, telefono, codigoCorreo, codigoSms, MINUTOS_VALIDEZ);
    }

    // Lanza ValidationException si los códigos no sirven. Si son correctos no hace nada:
    // la verificación se borra con descartar() cuando la cuenta ya está creada.
    public synchronized void comprobar(String email, String telefono, String codigoCorreo, String codigoSms) {
        if (pendiente == null) {
            throw new ValidationException("Primero pide los códigos de verificación.",
                List.of(CAMPO_VERIFICACION));
        }
        if (!pendiente.email.equals(email) || !pendiente.telefono.equals(telefono)) {
            pendiente = null;
            throw new ValidationException("Has cambiado el correo o el teléfono. Pide códigos nuevos.",
                List.of(CAMPO_VERIFICACION));
        }
        if (!reloj.instant().isBefore(pendiente.caduca)) {
            pendiente = null;
            throw new ValidationException("Los códigos han caducado. Pide códigos nuevos.",
                List.of(CAMPO_VERIFICACION));
        }
        if (codigoCorreo == null || codigoCorreo.isBlank() || codigoSms == null || codigoSms.isBlank()) {
            throw new ValidationException("Escribe los dos códigos.", List.of(CAMPO_CORREO, CAMPO_SMS));
        }
        boolean correoBien = iguales(pendiente.codigoCorreo, codigoCorreo.trim());
        boolean smsBien = iguales(pendiente.codigoSms, codigoSms.trim());
        if (correoBien && smsBien) {
            return;
        }
        pendiente.fallos++;
        LOG.warning("Código de verificación incorrecto. Intento " + pendiente.fallos + " de " + MAX_INTENTOS);
        String cual;
        List<String> campos;
        if (correoBien) {
            cual = "El código del SMS no es correcto.";
            campos = List.of(CAMPO_SMS);
        } else if (smsBien) {
            cual = "El código del correo no es correcto.";
            campos = List.of(CAMPO_CORREO);
        } else {
            cual = "Los dos códigos no son correctos.";
            campos = List.of(CAMPO_CORREO, CAMPO_SMS);
        }
        int quedan = MAX_INTENTOS - pendiente.fallos;
        if (quedan <= 0) {
            pendiente = null;
            List<String> conVerificacion = new ArrayList<>(campos);
            conVerificacion.add(CAMPO_VERIFICACION);
            throw new ValidationException(cual + " Has agotado los intentos. Pide códigos nuevos.", conVerificacion);
        }
        throw new ValidationException(cual + " Te quedan " + quedan + (quedan == 1 ? " intento." : " intentos."),
            campos);
    }

    public synchronized void descartar() {
        pendiente = null;
    }

    private String nuevoCodigo() {
        StringBuilder sb = new StringBuilder(CIFRAS);
        for (int i = 0; i < CIFRAS; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    // Compara en tiempo constante para no dar pistas por lo que tarda.
    private static boolean iguales(String esperado, String recibido) {
        return MessageDigest.isEqual(esperado.getBytes(StandardCharsets.UTF_8),
            recibido.getBytes(StandardCharsets.UTF_8));
    }
}
