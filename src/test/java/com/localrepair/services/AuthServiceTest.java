package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import at.favre.lib.crypto.bcrypt.BCrypt;
import com.localrepair.dto.CodigosVerificacionDTO;
import com.localrepair.dto.RegistroUsuarioDTO;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.InvalidValueRangeException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.Cliente;
import com.localrepair.models.Profesional;
import com.localrepair.models.Usuario;
import com.localrepair.security.SessionManager;

// Casos límite de registro con verificación simulada, inicio de sesión y cambio de contraseña
// (CU-01, CU-02, RF-33, RNF-01, sección 1.8).
class AuthServiceTest {

    private static final String PASSWORD = "Secreta123";
    private static final String NIF = "12345678Z";
    // Coste bajo solo para preparar los datos rápido; BCrypt verifica cualquier coste.
    private static String hashPassword;

    private ConexionFalsa conexion;
    private DaosFalsos.Usuarios usuarioDAO;
    private DaosFalsos.Clientes clienteDAO;
    private DaosFalsos.Profesionales profesionalDAO;
    private RelojFalso reloj;
    private AuthService service;

    @BeforeAll
    static void prepararHash() {
        hashPassword = BCrypt.withDefaults().hashToString(4, PASSWORD.toCharArray());
    }

    @BeforeEach
    void preparar() {
        conexion = new ConexionFalsa();
        conexion.instalar();
        usuarioDAO = new DaosFalsos.Usuarios();
        clienteDAO = new DaosFalsos.Clientes();
        profesionalDAO = new DaosFalsos.Profesionales();
        reloj = new RelojFalso();
        service = new AuthService(usuarioDAO, clienteDAO, profesionalDAO, new VerificacionService(reloj), reloj);
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
        ConexionFalsa.restaurar();
    }

    // Login: campos vacíos ----------------------------------------------------

    @Test
    void loginConEmailVacioONuloPideLosDatos() {
        assertThrows(ValidationException.class, () -> service.login("", PASSWORD));
        assertThrows(ValidationException.class, () -> service.login("   ", PASSWORD));
        assertThrows(ValidationException.class, () -> service.login(null, PASSWORD));
        assertTrue(usuarioDAO.emailsConsultados.isEmpty());
    }

    @Test
    void loginConPasswordVaciaONulaPideLosDatos() {
        assertThrows(ValidationException.class, () -> service.login("ana@test.com", ""));
        assertThrows(ValidationException.class, () -> service.login("ana@test.com", null));
        assertTrue(usuarioDAO.emailsConsultados.isEmpty());
    }

    // Login: límite de intentos fallidos (auditoría de seguridad, hallazgo de fuerza bruta) ------------

    @Test
    void trasCincoFallosElSextoIntentoSeRechazaAunqueLaClaveSeaCorrecta() {
        cliente(1, "ana@test.com", true);
        for (int i = 0; i < AuthService.MAX_INTENTOS_LOGIN; i++) {
            assertThrows(AccessDeniedException.class, () -> service.login("ana@test.com", "mal-puesta-1"));
        }

        AccessDeniedException e = assertThrows(AccessDeniedException.class,
            () -> service.login("ana@test.com", PASSWORD));

        assertTrue(e.getMessage().contains("Demasiados intentos"), e.getMessage());
        assertFalse(SessionManager.getInstance().haySesion());
    }

    @Test
    void cuatroFallosSeguidosNoBloquean() {
        cliente(1, "ana@test.com", true);
        for (int i = 0; i < AuthService.MAX_INTENTOS_LOGIN - 1; i++) {
            assertThrows(AccessDeniedException.class, () -> service.login("ana@test.com", "mal-puesta-1"));
        }

        assertNotNull(service.login("ana@test.com", PASSWORD));
    }

    @Test
    void elBloqueoSeLevantaCuandoPasaElTiempo() {
        cliente(1, "ana@test.com", true);
        for (int i = 0; i < AuthService.MAX_INTENTOS_LOGIN; i++) {
            assertThrows(AccessDeniedException.class, () -> service.login("ana@test.com", "mal-puesta-1"));
        }
        reloj.avanzar(java.time.Duration.ofMinutes(AuthService.MINUTOS_BLOQUEO_LOGIN).plusSeconds(1));

        assertNotNull(service.login("ana@test.com", PASSWORD));
    }

    @Test
    void unLoginCorrectoReiniciaElContadorDeFallos() {
        cliente(1, "ana@test.com", true);
        for (int i = 0; i < AuthService.MAX_INTENTOS_LOGIN - 1; i++) {
            assertThrows(AccessDeniedException.class, () -> service.login("ana@test.com", "mal-puesta-1"));
        }
        service.login("ana@test.com", PASSWORD);
        SessionManager.getInstance().cerrarSesion();
        for (int i = 0; i < AuthService.MAX_INTENTOS_LOGIN - 1; i++) {
            assertThrows(AccessDeniedException.class, () -> service.login("ana@test.com", "mal-puesta-1"));
        }

        assertNotNull(service.login("ana@test.com", PASSWORD));
    }

    @Test
    void elBloqueoEsPorCorreoYNoAfectaAOtraPersona() {
        cliente(1, "ana@test.com", true);
        cliente(2, "luis@test.com", true);
        for (int i = 0; i < AuthService.MAX_INTENTOS_LOGIN; i++) {
            assertThrows(AccessDeniedException.class, () -> service.login("ana@test.com", "mal-puesta-1"));
        }

        assertNotNull(service.login("luis@test.com", PASSWORD));
    }

    @Test
    void unCorreoQueNoExisteSeLimitaIgualYNoDelataQueNoEstaRegistrado() {
        for (int i = 0; i < AuthService.MAX_INTENTOS_LOGIN; i++) {
            assertThrows(AccessDeniedException.class, () -> service.login("nadie@test.com", PASSWORD));
        }

        AccessDeniedException e = assertThrows(AccessDeniedException.class,
            () -> service.login("nadie@test.com", PASSWORD));

        assertTrue(e.getMessage().contains("Demasiados intentos"), e.getMessage());
    }

    @Test
    void elCorreoSeNormalizaAntesDeContarLosFallos() {
        cliente(1, "ana@test.com", true);
        for (int i = 0; i < AuthService.MAX_INTENTOS_LOGIN; i++) {
            assertThrows(AccessDeniedException.class, () -> service.login("  ANA@Test.com ", "mal-puesta-1"));
        }

        assertThrows(AccessDeniedException.class, () -> service.login("ana@test.com", PASSWORD));
    }

    // Login: credenciales -----------------------------------------------------

    @Test
    void loginCorrectoIniciaSesionConElPerfilCompleto() {
        cliente(1, "ana@test.com", true);
        Cliente completo = new Cliente();
        completo.setIdUsuario(1);
        completo.setRol(RolUsuario.CLIENTE);
        completo.setTelefono("600111222");
        clienteDAO.filas.put(1, completo);

        Usuario u = service.login("ana@test.com", PASSWORD);

        assertSame(completo, u);
        assertSame(completo, SessionManager.getInstance().getUsuarioActual());
    }

    @Test
    void usuarioInexistenteYPasswordErroneaDanElMismoMensaje() {
        cliente(1, "ana@test.com", true);

        AccessDeniedException noExiste = assertThrows(AccessDeniedException.class,
            () -> service.login("nadie@test.com", PASSWORD));
        AccessDeniedException malPassword = assertThrows(AccessDeniedException.class,
            () -> service.login("ana@test.com", "OtraClave99"));

        assertEquals(noExiste.getMessage(), malPassword.getMessage());
        assertFalse(SessionManager.getInstance().haySesion());
    }

    @Test
    void passwordConMayusculaDistintaNoEntra() {
        cliente(1, "ana@test.com", true);

        assertThrows(AccessDeniedException.class, () -> service.login("ana@test.com", PASSWORD.toLowerCase()));
    }

    @Test
    void passwordMasLargaQueElLimiteSeTrataComoIncorrecta() {
        cliente(1, "ana@test.com", true);

        assertThrows(AccessDeniedException.class, () -> service.login("ana@test.com", "x".repeat(500)));
        assertFalse(SessionManager.getInstance().haySesion());
    }

    @Test
    void emailConEspaciosYMayusculasSeNormalizaAlEntrar() {
        cliente(1, "ana@test.com", true);

        service.login("  ANA@Test.Com  ", PASSWORD);

        assertEquals("ana@test.com", usuarioDAO.emailsConsultados.get(0));
        assertTrue(SessionManager.getInstance().haySesion());
    }

    @Test
    void cuentaInactivaNoEntra() {
        cliente(1, "ana@test.com", false);

        AccessDeniedException e = assertThrows(AccessDeniedException.class,
            () -> service.login("ana@test.com", PASSWORD));
        assertTrue(e.getMessage().contains("desactivada"));
        assertFalse(SessionManager.getInstance().haySesion());
    }

    @Test
    void cuentaInactivaConPasswordErroneaNoRevelaQueEstaInactiva() {
        cliente(1, "ana@test.com", false);

        AccessDeniedException e = assertThrows(AccessDeniedException.class,
            () -> service.login("ana@test.com", "OtraClave99"));
        assertFalse(e.getMessage().contains("desactivada"));
    }

    @Test
    void profesionalBloqueadoNoEntra() {
        profesional(2, "pro@test.com", EstadoCuenta.BLOQUEADO);

        AccessDeniedException e = assertThrows(AccessDeniedException.class,
            () -> service.login("pro@test.com", PASSWORD));
        assertTrue(e.getMessage().contains("bloqueada"));
        assertFalse(SessionManager.getInstance().haySesion());
    }

    @Test
    void profesionalCongeladoSiEntraYLosServiciosLeLimitan() {
        // Comportamiento actual: un CONGELADO_REVISION inicia sesión (RN-04 lo limita en los servicios).
        profesional(2, "pro@test.com", EstadoCuenta.CONGELADO_REVISION);

        Usuario u = service.login("pro@test.com", PASSWORD);

        assertEquals(EstadoCuenta.CONGELADO_REVISION, ((Profesional) u).getEstadoCuenta());
        assertTrue(SessionManager.getInstance().haySesion());
    }

    @Test
    void loginQuitaLaMarcaDeSuspendidoDeUnaSesionAnterior() {
        cliente(1, "ana@test.com", true);
        SessionManager.getInstance().marcarSuspendido(1);

        service.login("ana@test.com", PASSWORD);

        assertFalse(SessionManager.getInstance().estaSuspendido(1));
    }

    // Login: formato e inyección --------------------------------------------

    @Test
    void loginConEmailMalFormadoSeRechazaPorValidacion() {
        // Sección 1.8: el formato del correo se valida con regex antes de llegar al DAO.
        assertThrows(ValidationException.class, () -> service.login("ana-sin-arroba", PASSWORD));
        assertTrue(usuarioDAO.emailsConsultados.isEmpty());
    }

    @Test
    void loginConInyeccionSqlSeRechazaPorValidacion() {
        // PreparedStatement ya evita la inyección, pero la sección 1.8 pide pararla en la validación.
        assertThrows(ValidationException.class, () -> service.login("' OR '1'='1", "' OR '1'='1"));
        assertTrue(usuarioDAO.emailsConsultados.isEmpty());
        assertFalse(SessionManager.getInstance().haySesion());
    }

    @Test
    void loginConInyeccionSqlNuncaAbreSesion() {
        cliente(1, "ana@test.com", true);

        assertThrows(LocalRepairException.class, () -> service.login("ana@test.com' --", "x"));
        assertThrows(LocalRepairException.class, () -> service.login("' OR '1'='1", "' OR '1'='1"));
        assertFalse(SessionManager.getInstance().haySesion());
    }

    @Test
    void logoutCierraLaSesion() {
        cliente(1, "ana@test.com", true);
        service.login("ana@test.com", PASSWORD);

        service.logout();

        assertFalse(SessionManager.getInstance().haySesion());
        // Sin sesión, cualquier operación protegida se deniega.
        assertThrows(AccessDeniedException.class, () -> service.cambiarPassword(PASSWORD, "NuevaClave1"));
    }

    // Registro --------------------------------------------------------------

    @Test
    void registroDeClienteGuardaHashBCryptYNuncaTextoPlano() {
        Usuario u = registrar(registroCliente("ana@test.com", "600111222"));

        assertNotEquals(PASSWORD, u.getPasswordHash());
        assertFalse(u.getPasswordHash().contains(PASSWORD));
        assertTrue(u.getPasswordHash().startsWith("$2"));
        assertTrue(BCrypt.verifyer().verify(PASSWORD.toCharArray(), u.getPasswordHash()).verified);
        assertEquals(1, usuarioDAO.insertados.size());
        assertEquals(1, clienteDAO.insertados.size());
        assertEquals(1, conexion.commits);
        assertTrue(conexion.cerrada);
    }

    @Test
    void registroNoEscribeLaPasswordAlConvertirElDtoATexto() {
        String texto = registroCliente("ana@test.com", "600111222").toString();

        assertFalse(texto.contains(PASSWORD));
    }

    @Test
    void registroNormalizaEspaciosYMayusculasDelEmail() {
        Usuario u = registrar(registroCliente("  Ana@TEST.com ", "600111222"));

        assertEquals("ana@test.com", u.getEmail());
        assertEquals("ana@test.com", usuarioDAO.emailsConsultados.get(0));
    }

    @Test
    void registroConEmailDuplicadoLanzaDuplicateKey() {
        cliente(1, "ana@test.com", true);

        DuplicateKeyException e = assertThrows(DuplicateKeyException.class,
            () -> registrar(registroCliente("ANA@test.com", "600111222")));
        assertTrue(e.getMessage().contains("recuperar la contraseña"));
        assertTrue(usuarioDAO.insertados.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void duplicadoDetectadoPorLaBaseDeDatosHaceRollback() {
        // Dos registros a la vez: existeEmail dice que no, pero el UNIQUE salta al insertar.
        usuarioDAO.fallarAlInsertar = new DuplicateKeyException("Duplicate entry");

        assertThrows(DuplicateKeyException.class,
            () -> registrar(registroCliente("ana@test.com", "600111222")));
        assertEquals(0, conexion.commits);
        assertTrue(conexion.rollbacks >= 1);
        assertTrue(conexion.cerrada);
    }

    @Test
    void fallaElInsertDelClienteYNoQuedaUsuarioAMedias() {
        clienteDAO.fallarAlInsertar = new IllegalStateException("fallo de red");

        assertThrows(LocalRepairException.class,
            () -> registrar(registroCliente("ana@test.com", "600111222")));
        assertEquals(0, conexion.commits);
        assertTrue(conexion.rollbacks >= 1);
    }

    @Test
    void registroConEmailVacioOMalFormado() {
        assertThrows(ValidationException.class, () -> registrar(registroCliente("", "600111222")));
        assertThrows(ValidationException.class, () -> registrar(registroCliente("ana@", "600111222")));
        assertThrows(ValidationException.class, () -> registrar(registroCliente("ana@test", "600111222")));
        assertThrows(ValidationException.class,
            () -> registrar(registroCliente("ana @test.com", "600111222")));
        assertTrue(usuarioDAO.emailsConsultados.isEmpty());
    }

    @Test
    void registroConInyeccionSqlEnElEmailSeRechazaPorValidacion() {
        assertThrows(ValidationException.class,
            () -> registrar(registroCliente("' OR '1'='1", "600111222")));
        assertThrows(ValidationException.class,
            () -> registrar(registroCliente("a@b.com'; DROP TABLE usuarios; --", "600111222")));
        assertTrue(usuarioDAO.emailsConsultados.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void registroConTelefonoConLetrasOCorto() {
        assertThrows(ValidationException.class, () -> registrar(registroCliente("ana@test.com", "6001ABC22")));
        assertThrows(ValidationException.class, () -> registrar(registroCliente("ana@test.com", "12345")));
        assertThrows(ValidationException.class, () -> registrar(registroCliente("ana@test.com", "")));
        assertTrue(usuarioDAO.insertados.isEmpty());
    }

    @Test
    void telefonoConEspaciosYPrefijoEsValido() {
        Usuario u = registrar(registroCliente("ana@test.com", "+34 600 11 22 33"));

        assertEquals("+34600112233", ((Cliente) u).getTelefono());
    }

    @Test
    void registroConPasswordCortaVaciaODemasiadoLarga() {
        assertThrows(ValidationException.class, () -> registrar(conPassword("1234567")));
        assertThrows(ValidationException.class, () -> registrar(conPassword("")));
        assertThrows(ValidationException.class, () -> registrar(conPassword(null)));
        assertThrows(ValidationException.class, () -> registrar(conPassword("a".repeat(72))));
        // 36 letras con tilde ocupan 72 bytes en UTF-8: también se rechaza.
        assertThrows(ValidationException.class, () -> registrar(conPassword("á".repeat(36))));
        assertTrue(usuarioDAO.insertados.isEmpty());
    }

    @Test
    void registroConRolAdministradorONuloSeRechaza() {
        RegistroUsuarioDTO admin = new RegistroUsuarioDTO("Ana", "López", "ana@test.com", NIF, PASSWORD,
            RolUsuario.ADMINISTRADOR, "600111222", null, null, null, null);
        RegistroUsuarioDTO sinRol = new RegistroUsuarioDTO("Ana", "López", "ana@test.com", NIF, PASSWORD,
            null, "600111222", null, null, null, null);

        assertThrows(ValidationException.class, () -> registrar(admin));
        assertThrows(ValidationException.class, () -> registrar(sinRol));
        assertTrue(usuarioDAO.insertados.isEmpty());
    }

    @Test
    void registroNuloONombreVacio() {
        assertThrows(ValidationException.class, () -> registrar(null));
        RegistroUsuarioDTO sinNombre = new RegistroUsuarioDTO("  ", "López", "ana@test.com", NIF, PASSWORD,
            RolUsuario.CLIENTE, "600111222", null, null, null, null);
        assertThrows(ValidationException.class, () -> registrar(sinNombre));
    }

    @Test
    void registroConTextosMasLargosQueLasColumnas() {
        // Longitudes del DDL: nombre VARCHAR(100), apellidos (100) y email (150).
        RegistroUsuarioDTO nombreLargo = new RegistroUsuarioDTO("N".repeat(101), "López", "ana@test.com",
            NIF, PASSWORD, RolUsuario.CLIENTE, "600111222", null, null, null, null);
        // 159 caracteres con formato válido.
        RegistroUsuarioDTO correoLargo = registroCliente("a".repeat(150) + "@test.com", "600111222");

        assertThrows(ValidationException.class, () -> registrar(nombreLargo));
        assertThrows(ValidationException.class, () -> registrar(correoLargo));
        assertTrue(usuarioDAO.insertados.isEmpty());
    }

    @Test
    void registroDeProfesionalConTarifaRadioOCodigoPostalFueraDeRango() {
        assertThrows(InvalidValueRangeException.class,
            () -> registrar(registroProfesional(new BigDecimal("0.00"), 10, "28001")));
        assertThrows(InvalidValueRangeException.class,
            () -> registrar(registroProfesional(new BigDecimal("-50"), 10, "28001")));
        assertThrows(InvalidValueRangeException.class,
            () -> registrar(registroProfesional(new BigDecimal("500.01"), 10, "28001")));
        assertThrows(ValidationException.class,
            () -> registrar(registroProfesional(null, 10, "28001")));
        assertThrows(ValidationException.class,
            () -> registrar(registroProfesional(new BigDecimal("40"), 0, "28001")));
        assertThrows(ValidationException.class,
            () -> registrar(registroProfesional(new BigDecimal("40"), null, "28001")));
        assertThrows(ValidationException.class,
            () -> registrar(registroProfesional(new BigDecimal("40"), 10, " ")));
        assertTrue(usuarioDAO.insertados.isEmpty());
    }

    @Test
    void registroDeProfesionalEnLosLimitesDeTarifa() {
        registrar(registroProfesional(new BigDecimal("0.01"), 10, "28001"));

        assertEquals(1, profesionalDAO.insertados.size());
    }

    // Registro: NIF -----------------------------------------------------------

    @Test
    void registroGuardaElNifNormalizado() {
        Usuario u = registrar(conNif(" 12345678-z "));

        assertEquals("12345678Z", u.getNif());
    }

    @Test
    void registroDeProfesionalTambienGuardaElNif() {
        Usuario u = registrar(registroProfesional(new BigDecimal("40"), 10, "28001"));

        assertEquals("X1234567L", u.getNif());
    }

    @Test
    void registroNoEscribeElNifAlConvertirElDtoATexto() {
        assertFalse(conNif(NIF).toString().contains(NIF));
    }

    @Test
    void registroSinNifSeRechaza() {
        for (String vacio : new String[] {null, "", "   ", " - "}) {
            ValidationException e = assertThrows(ValidationException.class,
                () -> registrar(conNif(vacio)));
            assertTrue(e.getMessage().contains("NIF"));
        }
        assertTrue(usuarioDAO.insertados.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void registroConNifFalsoSeRechaza() {
        // Forma correcta con letra o dígito de control equivocados, y textos sin forma de NIF.
        for (String falso : new String[] {"12345678A", "X1234567A", "B12345670", "1234", "' OR '1'='1"}) {
            ValidationException e = assertThrows(ValidationException.class,
                () -> registrar(conNif(falso)));
            assertEquals("El NIF no es válido.", e.getMessage());
        }
        assertTrue(usuarioDAO.insertados.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void registroConNifRepetidoLanzaDuplicateKey() {
        cliente(1, "otra@test.com", true).setNif(NIF);

        DuplicateKeyException e = assertThrows(DuplicateKeyException.class,
            () -> registrar(conNif("12345678-z")));
        assertTrue(e.getMessage().contains("ese NIF"));
        assertTrue(e.getMessage().contains("recuperar la contraseña"));
        assertTrue(usuarioDAO.insertados.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void nifRepetidoDetectadoPorLaBaseDeDatosSeDistingueDelEmail() {
        // Otro registro con el mismo NIF entra entre la comprobación y el insert.
        Usuario otra = new Usuario();
        otra.setEmail("otra@test.com");
        otra.setNif(NIF);
        usuarioDAO.cuentaSimultanea = otra;

        DuplicateKeyException e = assertThrows(DuplicateKeyException.class,
            () -> registrar(conNif(NIF)));
        assertTrue(e.getMessage().contains("ese NIF"));
        assertEquals(0, conexion.commits);
        assertTrue(conexion.rollbacks >= 1);
        assertTrue(conexion.cerrada);
    }

    @Test
    void falloAlRevisarElNifNoTapaElDuplicado() {
        Usuario otra = new Usuario();
        otra.setEmail("otra@test.com");
        otra.setNif(NIF);
        usuarioDAO.cuentaSimultanea = otra;
        usuarioDAO.fallarAlRevisarNif = new IllegalStateException("sin conexion");

        DuplicateKeyException e = assertThrows(DuplicateKeyException.class,
            () -> registrar(conNif(NIF)));
        assertTrue(e.getMessage().contains("ese correo"));
        assertTrue(conexion.rollbacks >= 1);
        assertTrue(conexion.cerrada);
    }

    @Test
    void emailRepetidoNoSeAnunciaComoNifRepetido() {
        cliente(1, "ana@test.com", true).setNif("11111111H");

        DuplicateKeyException e = assertThrows(DuplicateKeyException.class,
            () -> registrar(conNif(NIF)));
        assertFalse(e.getMessage().contains("NIF"));
    }

    @Test
    void administradorSinNifSigueEntrandoYNoBloqueaRegistros() {
        Usuario admin = cliente(1, "admin@test.com", true);
        admin.setRol(RolUsuario.ADMINISTRADOR);

        Usuario u = service.login("admin@test.com", PASSWORD);

        assertNull(u.getNif());
        assertEquals(RolUsuario.ADMINISTRADOR, u.getRol());
        service.logout();
        registrar(conNif(NIF));
        assertEquals(1, usuarioDAO.insertados.size());
    }

    // Registro: verificación simulada de correo y teléfono -------------------

    @Test
    void codigosCorrectosCreanLaCuentaYAntesNoSeGuardaNada() {
        RegistroUsuarioDTO dto = registroCliente("ana@test.com", "600111222");

        CodigosVerificacionDTO codigos = service.iniciarRegistro(dto);

        assertTrue(usuarioDAO.insertados.isEmpty());
        assertEquals(0, conexion.abiertas);
        assertTrue(codigos.codigoCorreo().matches("\\d{6}"));
        assertTrue(codigos.codigoSms().matches("\\d{6}"));
        assertEquals("600111222", codigos.telefono());
        assertEquals(10, codigos.minutosValidez());

        service.confirmarRegistro(dto, " " + codigos.codigoCorreo() + " ", codigos.codigoSms());

        assertEquals(1, usuarioDAO.insertados.size());
        assertEquals(1, conexion.commits);
    }

    @Test
    void codigoIncorrectoNoCreaLaCuenta() {
        RegistroUsuarioDTO dto = registroCliente("ana@test.com", "600111222");
        CodigosVerificacionDTO codigos = service.iniciarRegistro(dto);

        ValidationException malCorreo = assertThrows(ValidationException.class,
            () -> service.confirmarRegistro(dto, otroCodigo(codigos.codigoCorreo()), codigos.codigoSms()));
        ValidationException malSms = assertThrows(ValidationException.class,
            () -> service.confirmarRegistro(dto, codigos.codigoCorreo(), otroCodigo(codigos.codigoSms())));

        // Aún quedan intentos: no se pide reenviar.
        assertEquals(java.util.List.of("codigoCorreo"), malCorreo.getCampos());
        assertTrue(malCorreo.getMessage().contains("2 intentos"));
        assertEquals(java.util.List.of("codigoSms"), malSms.getCampos());
        assertTrue(malSms.getMessage().contains("1 intento."));
        assertTrue(usuarioDAO.insertados.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void codigosVaciosNoGastanIntentos() {
        RegistroUsuarioDTO dto = registroCliente("ana@test.com", "600111222");
        CodigosVerificacionDTO codigos = service.iniciarRegistro(dto);

        for (int i = 0; i < 5; i++) {
            assertThrows(ValidationException.class, () -> service.confirmarRegistro(dto, " ", null));
        }
        service.confirmarRegistro(dto, codigos.codigoCorreo(), codigos.codigoSms());

        assertEquals(1, usuarioDAO.insertados.size());
    }

    @Test
    void codigosCaducadosNoSirven() {
        RegistroUsuarioDTO dto = registroCliente("ana@test.com", "600111222");
        CodigosVerificacionDTO codigos = service.iniciarRegistro(dto);
        reloj.avanzar(java.time.Duration.ofMinutes(9).plusSeconds(59));
        // Justo antes de los 10 minutos todavía valen: se comprueba con un fallo que no gasta el código.
        assertThrows(ValidationException.class,
            () -> service.confirmarRegistro(dto, otroCodigo(codigos.codigoCorreo()), codigos.codigoSms()));
        reloj.avanzar(java.time.Duration.ofSeconds(1));

        ValidationException e = assertThrows(ValidationException.class,
            () -> service.confirmarRegistro(dto, codigos.codigoCorreo(), codigos.codigoSms()));

        assertTrue(e.getMessage().contains("caducado"));
        assertEquals(java.util.List.of("verificacion"), e.getCampos());
        assertTrue(usuarioDAO.insertados.isEmpty());
    }

    @Test
    void tresIntentosFallidosObliganAPedirCodigosNuevos() {
        RegistroUsuarioDTO dto = registroCliente("ana@test.com", "600111222");
        CodigosVerificacionDTO codigos = service.iniciarRegistro(dto);
        String malo = otroCodigo(codigos.codigoCorreo());

        assertThrows(ValidationException.class, () -> service.confirmarRegistro(dto, malo, codigos.codigoSms()));
        assertThrows(ValidationException.class, () -> service.confirmarRegistro(dto, malo, codigos.codigoSms()));
        ValidationException tercero = assertThrows(ValidationException.class,
            () -> service.confirmarRegistro(dto, malo, codigos.codigoSms()));
        assertTrue(tercero.getMessage().contains("agotado"));
        assertEquals(java.util.List.of("codigoCorreo", "verificacion"), tercero.getCampos());

        // Ni los códigos buenos sirven ya.
        assertThrows(ValidationException.class,
            () -> service.confirmarRegistro(dto, codigos.codigoCorreo(), codigos.codigoSms()));
        assertTrue(usuarioDAO.insertados.isEmpty());

        CodigosVerificacionDTO nuevos = service.iniciarRegistro(dto);
        service.confirmarRegistro(dto, nuevos.codigoCorreo(), nuevos.codigoSms());
        assertEquals(1, usuarioDAO.insertados.size());
    }

    @Test
    void reenviarInvalidaLosCodigosAnteriores() {
        RegistroUsuarioDTO dto = registroCliente("ana@test.com", "600111222");
        CodigosVerificacionDTO primeros = service.iniciarRegistro(dto);
        CodigosVerificacionDTO segundos = service.iniciarRegistro(dto);
        // Muy improbable, pero si coinciden la prueba no demuestra nada.
        org.junit.jupiter.api.Assumptions.assumeFalse(primeros.codigoCorreo().equals(segundos.codigoCorreo())
            && primeros.codigoSms().equals(segundos.codigoSms()));

        assertThrows(ValidationException.class,
            () -> service.confirmarRegistro(dto, primeros.codigoCorreo(), primeros.codigoSms()));
        service.confirmarRegistro(dto, segundos.codigoCorreo(), segundos.codigoSms());

        assertEquals(1, usuarioDAO.insertados.size());
    }

    @Test
    void cambiarElCorreoInvalidaLosCodigos() {
        RegistroUsuarioDTO dto = registroCliente("ana@test.com", "600111222");
        CodigosVerificacionDTO codigos = service.iniciarRegistro(dto);
        RegistroUsuarioDTO otroCorreo = registroCliente("otra@test.com", "600111222");

        ValidationException e = assertThrows(ValidationException.class,
            () -> service.confirmarRegistro(otroCorreo, codigos.codigoCorreo(), codigos.codigoSms()));
        assertTrue(e.getMessage().contains("Pide códigos nuevos"));
        assertEquals(java.util.List.of("verificacion"), e.getCampos());
        // Volver al correo de antes tampoco sirve: hay que pedir códigos nuevos.
        assertThrows(ValidationException.class,
            () -> service.confirmarRegistro(dto, codigos.codigoCorreo(), codigos.codigoSms()));
        assertTrue(usuarioDAO.insertados.isEmpty());
    }

    @Test
    void cambiarElTelefonoInvalidaLosCodigos() {
        RegistroUsuarioDTO dto = registroCliente("ana@test.com", "600111222");
        CodigosVerificacionDTO codigos = service.iniciarRegistro(dto);
        RegistroUsuarioDTO otroTelefono = registroCliente("ana@test.com", "600999888");

        assertThrows(ValidationException.class,
            () -> service.confirmarRegistro(otroTelefono, codigos.codigoCorreo(), codigos.codigoSms()));
        assertThrows(ValidationException.class,
            () -> service.confirmarRegistro(dto, codigos.codigoCorreo(), codigos.codigoSms()));
        assertTrue(usuarioDAO.insertados.isEmpty());
    }

    @Test
    void mismoTelefonoConEspaciosSigueSiendoElMismo() {
        RegistroUsuarioDTO dto = registroCliente("ana@test.com", "600111222");
        CodigosVerificacionDTO codigos = service.iniciarRegistro(dto);

        service.confirmarRegistro(registroCliente(" ANA@test.com", "600 111 222"), codigos.codigoCorreo(),
            codigos.codigoSms());

        assertEquals(1, usuarioDAO.insertados.size());
    }

    @Test
    void registrarSinVerificacionEsImposible() {
        RegistroUsuarioDTO dto = registroCliente("ana@test.com", "600111222");

        // No queda ningún método público que cree la cuenta solo con los datos.
        assertThrows(NoSuchMethodException.class,
            () -> AuthService.class.getMethod("registrar", RegistroUsuarioDTO.class));
        ValidationException e = assertThrows(ValidationException.class,
            () -> service.confirmarRegistro(dto, "123456", "123456"));
        assertTrue(e.getMessage().contains("Primero pide"));
        assertEquals(java.util.List.of("verificacion"), e.getCampos());
        assertThrows(ValidationException.class, () -> service.confirmarRegistro(dto, null, null));
        assertTrue(usuarioDAO.insertados.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void losCodigosNoSeReutilizanTrasCrearLaCuenta() {
        RegistroUsuarioDTO dto = registroCliente("ana@test.com", "600111222");
        CodigosVerificacionDTO codigos = service.iniciarRegistro(dto);
        service.confirmarRegistro(dto, codigos.codigoCorreo(), codigos.codigoSms());
        usuarioDAO.porEmail.clear();

        assertThrows(ValidationException.class,
            () -> service.confirmarRegistro(dto, codigos.codigoCorreo(), codigos.codigoSms()));
        assertEquals(1, usuarioDAO.insertados.size());
    }

    @Test
    void alConfirmarSeVuelveAValidarElCorreoRepetido() {
        RegistroUsuarioDTO dto = registroCliente("ana@test.com", "600111222");
        CodigosVerificacionDTO codigos = service.iniciarRegistro(dto);
        // Otra cuenta con ese correo aparece mientras se verifica.
        cliente(9, "ana@test.com", true);

        assertThrows(DuplicateKeyException.class,
            () -> service.confirmarRegistro(dto, codigos.codigoCorreo(), codigos.codigoSms()));
        assertTrue(usuarioDAO.insertados.isEmpty());
    }

    @Test
    void elDtoDeCodigosNoLosEscribeEnTexto() {
        CodigosVerificacionDTO codigos = service.iniciarRegistro(registroCliente("ana@test.com", "600111222"));

        String texto = codigos.toString();

        assertFalse(texto.contains(codigos.codigoCorreo()));
        assertFalse(texto.contains(codigos.codigoSms()));
    }

    @Test
    void telefonoObligatorioParaElTecnico() {
        for (String malo : new String[] {null, "", "   ", "6001ABC22", "12345"}) {
            RegistroUsuarioDTO dto = new RegistroUsuarioDTO("Luis", "Pérez", "luis@test.com", "X1234567L",
                PASSWORD, RolUsuario.PROFESIONAL, malo, null, new BigDecimal("40"), 10, "28001");
            ValidationException e = assertThrows(ValidationException.class, () -> service.iniciarRegistro(dto));
            assertTrue(e.getMessage().contains("teléfono"));
        }
        assertTrue(usuarioDAO.insertados.isEmpty());
    }

    @Test
    void elTelefonoDelTecnicoSeGuardaNormalizado() {
        RegistroUsuarioDTO dto = new RegistroUsuarioDTO("Luis", "Pérez", "luis@test.com", "X1234567L", PASSWORD,
            RolUsuario.PROFESIONAL, "+34 611 22 23 33", null, new BigDecimal("40"), 10, "28001");

        Usuario u = registrar(dto);

        assertEquals("+34611222333", ((Profesional) u).getTelefono());
        assertEquals(1, profesionalDAO.insertados.size());
    }

    // Cambio de contraseña ----------------------------------------------------

    @Test
    void cambiarPasswordConLaActualErroneaSeDeniega() {
        Usuario u = cliente(1, "ana@test.com", true);
        SessionManager.getInstance().iniciarSesion(u);

        var actualMal = assertThrows(ValidationException.class,
            () -> service.cambiarPassword("Incorrecta1", "NuevaClave1"));
        assertTrue(actualMal.getCampos().contains("actual"));
        assertThrows(ValidationException.class, () -> service.cambiarPassword("", "NuevaClave1"));
        var corta = assertThrows(ValidationException.class, () -> service.cambiarPassword(PASSWORD, "corta"));
        assertTrue(corta.getCampos().contains("nueva"));
        assertTrue(usuarioDAO.passwordsActualizadas.isEmpty());
    }

    @Test
    void cambiarPasswordIgualALaActualSeRechaza() {
        Usuario u = cliente(1, "ana@test.com", true);
        SessionManager.getInstance().iniciarSesion(u);

        var e = assertThrows(ValidationException.class, () -> service.cambiarPassword(PASSWORD, PASSWORD));

        assertEquals("La contraseña nueva debe ser distinta de la actual.", e.getMessage());
        assertTrue(e.getCampos().contains("nueva"));
        assertTrue(usuarioDAO.passwordsActualizadas.isEmpty());
    }

    @Test
    void cambiarPasswordGuardaUnHashNuevo() {
        Usuario u = cliente(1, "ana@test.com", true);
        SessionManager.getInstance().iniciarSesion(u);

        service.cambiarPassword(PASSWORD, "NuevaClave1");

        String hash = usuarioDAO.passwordsActualizadas.get(1);
        assertTrue(BCrypt.verifyer().verify("NuevaClave1".toCharArray(), hash).verified);
    }

    // Ayudas ----------------------------------------------------------------

    // Registro completo: pide los códigos y los usa, como hace la pantalla.
    private Usuario registrar(RegistroUsuarioDTO dto) {
        CodigosVerificacionDTO codigos = service.iniciarRegistro(dto);
        return service.confirmarRegistro(dto, codigos.codigoCorreo(), codigos.codigoSms());
    }

    // Un código de 6 cifras distinto del dado.
    private static String otroCodigo(String codigo) {
        return codigo.equals("000000") ? "111111" : "000000";
    }

    // Reloj que solo avanza cuando la prueba lo pide.
    private static final class RelojFalso extends java.time.Clock {
        private java.time.Instant ahora = java.time.Instant.parse("2026-11-30T10:00:00Z");

        void avanzar(java.time.Duration tiempo) {
            ahora = ahora.plus(tiempo);
        }

        @Override
        public java.time.ZoneId getZone() {
            return java.time.ZoneOffset.UTC;
        }

        @Override
        public java.time.Clock withZone(java.time.ZoneId zona) {
            return this;
        }

        @Override
        public java.time.Instant instant() {
            return ahora;
        }
    }

    private Usuario cliente(int id, String email, boolean activo) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setEmail(email);
        u.setPasswordHash(hashPassword);
        u.setRol(RolUsuario.CLIENTE);
        u.setActivo(activo);
        usuarioDAO.poner(u);
        return u;
    }

    private void profesional(int id, String email, EstadoCuenta estado) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setEmail(email);
        u.setPasswordHash(hashPassword);
        u.setRol(RolUsuario.PROFESIONAL);
        u.setActivo(true);
        usuarioDAO.poner(u);
        Profesional p = new Profesional();
        p.setIdUsuario(id);
        p.setRol(RolUsuario.PROFESIONAL);
        p.setEstadoCuenta(estado);
        profesionalDAO.poner(p);
    }

    private RegistroUsuarioDTO registroCliente(String email, String telefono) {
        return new RegistroUsuarioDTO("Ana", "López", email, NIF, PASSWORD, RolUsuario.CLIENTE, telefono,
            "Calle Mayor 1", null, null, null);
    }

    private RegistroUsuarioDTO conPassword(String password) {
        return new RegistroUsuarioDTO("Ana", "López", "ana@test.com", NIF, password, RolUsuario.CLIENTE, "600111222",
            null, null, null, null);
    }

    private RegistroUsuarioDTO conNif(String nif) {
        return new RegistroUsuarioDTO("Ana", "López", "ana@test.com", nif, PASSWORD, RolUsuario.CLIENTE, "600111222",
            null, null, null, null);
    }

    private RegistroUsuarioDTO registroProfesional(BigDecimal tarifa, Integer radio, String cp) {
        return new RegistroUsuarioDTO("Luis", "Pérez", "luis@test.com", "X1234567L", PASSWORD,
            RolUsuario.PROFESIONAL, "611222333", null, tarifa, radio, cp);
    }
}
