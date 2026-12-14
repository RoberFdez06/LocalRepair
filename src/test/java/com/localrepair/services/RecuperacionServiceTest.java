package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import at.favre.lib.crypto.bcrypt.BCrypt;
import com.localrepair.dto.CodigoRecuperacionDTO;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.TokenRecuperacion;
import com.localrepair.models.Usuario;

// Recuperación de contraseña con token temporal (CU-03, RF-33): token caducado, reutilizado o inventado.
class RecuperacionServiceTest {

    private static final int ID_USUARIO = 1;
    private static final String EMAIL = "ana@test.com";
    private static final String TOKEN = "AbCd2345";

    private DaosFalsos.Usuarios usuarioDAO;
    private DaosFalsos.Tokens tokenDAO;
    private Usuario usuario;
    private RecuperacionService service;

    @BeforeEach
    void preparar() {
        usuarioDAO = new DaosFalsos.Usuarios();
        tokenDAO = new DaosFalsos.Tokens();
        usuario = new Usuario();
        usuario.setIdUsuario(ID_USUARIO);
        usuario.setEmail(EMAIL);
        usuario.setRol(RolUsuario.CLIENTE);
        usuario.setActivo(true);
        usuarioDAO.poner(usuario);
        service = new RecuperacionService(usuarioDAO, tokenDAO);
    }

    @Test
    void tokenValidoCambiaLaPasswordYQuedaUsado() {
        TokenRecuperacion t = token(TOKEN, LocalDateTime.now().plusMinutes(30));

        service.restablecer(" ANA@test.com ", " " + TOKEN + " ", "NuevaClave1");

        String hash = usuarioDAO.passwordsActualizadas.get(ID_USUARIO);
        assertTrue(BCrypt.verifyer().verify("NuevaClave1".toCharArray(), hash).verified);
        assertTrue(t.isUsado());
    }

    @Test
    void tokenReutilizadoSeRechaza() {
        token(TOKEN, LocalDateTime.now().plusMinutes(30));
        service.restablecer(EMAIL, TOKEN, "NuevaClave1");
        usuarioDAO.passwordsActualizadas.clear();

        assertThrows(ValidationException.class, () -> service.restablecer(EMAIL, TOKEN, "OtraClave22"));
        assertTrue(usuarioDAO.passwordsActualizadas.isEmpty());
    }

    @Test
    void tokenCaducadoSeRechaza() {
        token(TOKEN, LocalDateTime.now().minusMinutes(1));

        assertThrows(ValidationException.class, () -> service.restablecer(EMAIL, TOKEN, "NuevaClave1"));
        assertTrue(usuarioDAO.passwordsActualizadas.isEmpty());
    }

    @Test
    void tokenInventadoSeRechaza() {
        token(TOKEN, LocalDateTime.now().plusMinutes(30));

        assertThrows(ValidationException.class, () -> service.restablecer(EMAIL, "ZZZZ9999", "NuevaClave1"));
        assertThrows(ValidationException.class, () -> service.restablecer(EMAIL, "x".repeat(200), "NuevaClave1"));
        assertThrows(ValidationException.class, () -> service.restablecer(EMAIL, "' OR '1'='1", "NuevaClave1"));
        assertTrue(usuarioDAO.passwordsActualizadas.isEmpty());
    }

    @Test
    void tokenDeOtroUsuarioNoSirve() {
        Usuario otro = new Usuario();
        otro.setIdUsuario(2);
        otro.setEmail("luis@test.com");
        otro.setActivo(true);
        usuarioDAO.poner(otro);
        token(TOKEN, LocalDateTime.now().plusMinutes(30));

        assertThrows(ValidationException.class, () -> service.restablecer("luis@test.com", TOKEN, "NuevaClave1"));
    }

    @Test
    void correoInexistenteDaElMismoMensajeQueUnTokenMalo() {
        token(TOKEN, LocalDateTime.now().plusMinutes(30));

        ValidationException sinCorreo = assertThrows(ValidationException.class,
            () -> service.restablecer("nadie@test.com", TOKEN, "NuevaClave1"));
        ValidationException tokenMalo = assertThrows(ValidationException.class,
            () -> service.restablecer(EMAIL, "ZZZZ9999", "NuevaClave1"));

        assertEquals(sinCorreo.getMessage(), tokenMalo.getMessage());
    }

    @Test
    void camposVaciosOPasswordNuevaCorta() {
        token(TOKEN, LocalDateTime.now().plusMinutes(30));

        assertThrows(ValidationException.class, () -> service.restablecer("", TOKEN, "NuevaClave1"));
        assertThrows(ValidationException.class, () -> service.restablecer(EMAIL, " ", "NuevaClave1"));
        assertThrows(ValidationException.class, () -> service.restablecer(EMAIL, null, "NuevaClave1"));
        assertThrows(ValidationException.class, () -> service.restablecer(EMAIL, TOKEN, "corta"));
        assertThrows(ValidationException.class, () -> service.restablecer(EMAIL, TOKEN, null));
        // Un intento fallido por la contraseña no gasta el token.
        assertFalse(tokenDAO.filas.get(0).isUsado());
    }

    @Test
    void solicitarConCorreoInexistenteOInactivoAvisaYNoCreaToken() {
        usuario.setActivo(false);

        ValidationException inactivo = assertThrows(ValidationException.class,
            () -> service.solicitarRecuperacion(EMAIL));
        ValidationException inexistente = assertThrows(ValidationException.class,
            () -> service.solicitarRecuperacion("nadie@test.com"));

        assertEquals(RecuperacionService.MSG_SIN_CUENTA, inactivo.getMessage());
        assertEquals(inactivo.getMessage(), inexistente.getMessage());
        assertEquals(java.util.List.of("correo"), inexistente.getCampos());
        assertTrue(tokenDAO.filas.isEmpty());
    }

    @Test
    void elCodigoDevueltoSirveParaRestablecerYNoSaleEnTexto() {
        CodigoRecuperacionDTO enviado = service.solicitarRecuperacion(" ANA@test.com ");

        assertEquals(EMAIL, enviado.email());
        assertEquals(RecuperacionService.MINUTOS_VALIDEZ, enviado.minutosValidez());
        assertFalse(enviado.toString().contains(enviado.codigo()));
        service.restablecer(EMAIL, enviado.codigo(), "NuevaClave1");
        assertTrue(tokenDAO.filas.get(0).isUsado());
    }

    @Test
    void solicitarConCorreoVacio() {
        assertThrows(ValidationException.class, () -> service.solicitarRecuperacion(""));
        assertThrows(ValidationException.class, () -> service.solicitarRecuperacion(null));
    }

    @Test
    void elTokenSeGuardaConHashYCaducaEnMediaHora() {
        // Escribe el correo simulado en logs/correo_simulado.txt (carpeta ignorada por git).
        service.solicitarRecuperacion(EMAIL);

        TokenRecuperacion t = tokenDAO.filas.get(0);
        assertTrue(t.getTokenHash().startsWith("$2"));
        assertEquals(60, t.getTokenHash().length());
        LocalDateTime esperada = LocalDateTime.now().plusMinutes(30);
        assertTrue(Math.abs(java.time.Duration.between(esperada.atZone(java.time.ZoneId.systemDefault()), t.getFechaExpiracion().atZone(java.time.ZoneId.systemDefault())).toSeconds()) < 5);
    }

    private TokenRecuperacion token(String texto, LocalDateTime expira) {
        TokenRecuperacion t = new TokenRecuperacion();
        t.setIdUsuario(ID_USUARIO);
        t.setTokenHash(BCrypt.withDefaults().hashToString(4, texto.toCharArray()));
        t.setFechaExpiracion(expira);
        tokenDAO.insertar(t);
        return t;
    }
}
