package com.localrepair.services;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.CodigoRecuperacionDTO;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.TokenRecuperacion;
import com.localrepair.models.Usuario;
import com.localrepair.repository.TokenRecuperacionDAO;
import com.localrepair.repository.UsuarioDAO;
import com.localrepair.repository.jdbc.TokenRecuperacionDAOJdbc;
import com.localrepair.repository.jdbc.UsuarioDAOJdbc;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

// Recuperación de contraseña con token temporal (RF-33, CU-03). Ambos métodos son públicos: el usuario
// que olvidó su contraseña no tiene sesión.
public class RecuperacionService {
    private static final Logger LOG = LoggerConfig.getLogger(RecuperacionService.class);

    static final String MSG_SIN_CUENTA = "No hay ninguna cuenta activa con ese correo.";
    static final int MINUTOS_VALIDEZ = 30;
    private static final String MSG_TOKEN_INVALIDO = "El código no es válido o ha caducado.";
    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
    private static final int LONGITUD_TOKEN = 8;
    private static final int COSTE_BCRYPT_TOKEN = 10;
    private static final Path CORREO_SIMULADO = Path.of("logs", "correo_simulado.txt");

    private final UsuarioDAO usuarioDAO;
    private final TokenRecuperacionDAO tokenDAO;
    private final SecureRandom random = new SecureRandom();

    public RecuperacionService() {
        this(new UsuarioDAOJdbc(), new TokenRecuperacionDAOJdbc());
    }

    public RecuperacionService(UsuarioDAO usuarioDAO, TokenRecuperacionDAO tokenDAO) {
        this.usuarioDAO = usuarioDAO;
        this.tokenDAO = tokenDAO;
    }

    // Si el correo no tiene cuenta activa se avisa y no se genera nada. Esto revela si un correo
    // tiene cuenta. Se acepta porque es una demostración (ver CAMBIOS_V2.md, sección 9).
    // Devuelve el código para enseñarlo en la ventana que imita el correo.
    public CodigoRecuperacionDTO solicitarRecuperacion(String email) {
        if (email == null || email.isBlank()) {
            throw new ValidationException("Introduce tu correo electrónico.");
        }
        Usuario usuario = usuarioDAO.buscarPorEmail(email.trim().toLowerCase()).orElse(null);
        if (usuario == null || !usuario.isActivo()) {
            LOG.info("Recuperación solicitada para un correo no registrado o inactivo");
            throw new ValidationException(MSG_SIN_CUENTA, List.of("correo"));
        }
        String token = generarToken();
        TokenRecuperacion t = new TokenRecuperacion();
        t.setIdUsuario(usuario.getIdUsuario());
        t.setTokenHash(BCrypt.withDefaults().hashToString(COSTE_BCRYPT_TOKEN, token.toCharArray()));
        t.setFechaExpiracion(LocalDateTime.now().plusMinutes(MINUTOS_VALIDEZ));
        tokenDAO.insertar(t);
        enviarCorreoSimulado(usuario.getEmail(), token);
        LOG.info("Token de recuperación generado para usuario id " + usuario.getIdUsuario());
        return new CodigoRecuperacionDTO(usuario.getEmail(), token, MINUTOS_VALIDEZ);
    }

    public void restablecer(String email, String token, String nuevaPassword) {
        if (email == null || email.isBlank() || token == null || token.isBlank()) {
            throw new ValidationException("Introduce el correo y el código recibido.");
        }
        AuthService.validarPassword(nuevaPassword);
        Usuario usuario = usuarioDAO.buscarPorEmail(email.trim().toLowerCase()).orElse(null);
        if (usuario == null) {
            throw new ValidationException(MSG_TOKEN_INVALIDO);
        }
        // Un código más largo que el límite de BCrypt no puede ser válido (y la librería lo rechazaría).
        if (AuthService.excedeLimite(token.trim())) {
            throw new ValidationException(MSG_TOKEN_INVALIDO);
        }
        TokenRecuperacion valido = null;
        for (TokenRecuperacion t : tokenDAO.buscarVigentesPorUsuario(usuario.getIdUsuario())) {
            if (BCrypt.verifyer().verify(token.trim().toCharArray(), t.getTokenHash()).verified) {
                valido = t;
                break;
            }
        }
        if (valido == null) {
            LOG.warning("Restablecimiento rechazado: código inválido, usuario id " + usuario.getIdUsuario());
            throw new ValidationException(MSG_TOKEN_INVALIDO);
        }
        // El hash se calcula antes de tocar la BD: si falla, el token sigue sin usar.
        // Los DAO no tienen versión con Connection: se marca el token como usado antes de cambiar la
        // contraseña, así un fallo a mitad nunca deja un token reutilizable (el usuario pediría otro).
        String hash = BCrypt.withDefaults().hashToString(AuthService.COSTE_BCRYPT, nuevaPassword.toCharArray());
        tokenDAO.marcarUsado(valido.getIdToken());
        usuarioDAO.actualizarPassword(usuario.getIdUsuario(), hash);
        LOG.info("Contraseña restablecida: usuario id " + usuario.getIdUsuario());
    }

    private String generarToken() {
        StringBuilder sb = new StringBuilder(LONGITUD_TOKEN);
        for (int i = 0; i < LONGITUD_TOKEN; i++) {
            sb.append(ALFABETO.charAt(random.nextInt(ALFABETO.length())));
        }
        return sb.toString();
    }

    // SIMULACIÓN de demostración: la aplicación no envía correo real. El token se escribe en
    // logs/correo_simulado.txt para poder probar el flujo; nunca en localrepair.log. Una versión
    // real sustituiría este método por un envío SMTP.
    private void enviarCorreoSimulado(String destino, String token) {
        String texto = LocalDateTime.now() + " | Para: " + destino + " | Código de recuperación: " + token
            + " (válido " + MINUTOS_VALIDEZ + " minutos)" + System.lineSeparator();
        try {
            Files.createDirectories(CORREO_SIMULADO.getParent());
            Files.writeString(CORREO_SIMULADO, texto, StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                StandardOpenOption.APPEND);
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "No se pudo escribir el correo simulado");
            throw new LocalRepairException("No se pudo enviar el correo de recuperación.", e);
        }
    }
}
