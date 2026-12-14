package com.localrepair.services;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.CodigosVerificacionDTO;
import com.localrepair.dto.RegistroUsuarioDTO;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.Cliente;
import com.localrepair.models.Profesional;
import com.localrepair.models.Usuario;
import com.localrepair.repository.ClienteDAO;
import com.localrepair.repository.ProfesionalDAO;
import com.localrepair.repository.UsuarioDAO;
import com.localrepair.repository.jdbc.ClienteDAOJdbc;
import com.localrepair.repository.jdbc.ProfesionalDAOJdbc;
import com.localrepair.repository.jdbc.UsuarioDAOJdbc;
import com.localrepair.security.Rbac;
import com.localrepair.security.SessionManager;
import com.localrepair.util.Validador;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

// Registro con verificación simulada, inicio y cierre de sesión (RF-01, RF-02, RF-33, CU-01, CU-02).
// Contraseñas siempre con BCrypt (RNF-01).
public class AuthService {
    private static final Logger LOG = LoggerConfig.getLogger(AuthService.class);

    static final int PASSWORD_MIN = 8;
    // BCrypt solo usa los primeros 72 bytes y la librería rechaza contraseñas más largas.
    static final int PASSWORD_MAX_BYTES = 71;
    static final int COSTE_BCRYPT = 12;
    // Límite de intentos fallidos por correo: frena la fuerza bruta sobre las contraseñas.
    static final int MAX_INTENTOS_LOGIN = 5;
    static final int MINUTOS_BLOQUEO_LOGIN = 5;
    private static final String MSG_LOGIN = "Correo o contraseña incorrectos.";
    private static final String MSG_EMAIL_FORMATO = "El correo electrónico no tiene un formato válido.";
    // Tamaños de columna del DDL del v1.
    static final int NOMBRE_MAX = 100;
    static final int APELLIDOS_MAX = 100;
    static final int EMAIL_MAX = 150;
    static final int DIRECCION_MAX = 255;
    static final int CODIGO_POSTAL_MAX = 10;
    private static final String MSG_DUPLICADO = "Ya existe una cuenta con ese correo. Prueba a recuperar la contraseña.";
    private static final String MSG_NIF_DUPLICADO = "Ya existe una cuenta con ese NIF. Prueba a recuperar la contraseña.";

    private final UsuarioDAO usuarioDAO;
    private final ClienteDAO clienteDAO;
    private final ProfesionalDAO profesionalDAO;
    private final VerificacionService verificacion;
    private final Clock reloj;
    // Fallos de login por correo normalizado. Solo en memoria: se vacía al cerrar la app.
    private final Map<String, FalloLogin> fallosLogin = new ConcurrentHashMap<>();

    private static final class FalloLogin {
        int intentos;
        Instant bloqueadoHasta;
    }

    // Datos ya validados y normalizados que se repiten en los dos pasos del registro.
    private record DatosRegistro(String email, String nif, String telefono) {
    }

    public AuthService() {
        this(new UsuarioDAOJdbc(), new ClienteDAOJdbc(), new ProfesionalDAOJdbc());
    }

    public AuthService(UsuarioDAO usuarioDAO, ClienteDAO clienteDAO, ProfesionalDAO profesionalDAO) {
        this(usuarioDAO, clienteDAO, profesionalDAO, new VerificacionService());
    }

    public AuthService(UsuarioDAO usuarioDAO, ClienteDAO clienteDAO, ProfesionalDAO profesionalDAO,
                       VerificacionService verificacion) {
        this(usuarioDAO, clienteDAO, profesionalDAO, verificacion, Clock.systemDefaultZone());
    }

    public AuthService(UsuarioDAO usuarioDAO, ClienteDAO clienteDAO, ProfesionalDAO profesionalDAO,
                       VerificacionService verificacion, Clock reloj) {
        this.reloj = reloj;
        this.usuarioDAO = usuarioDAO;
        this.clienteDAO = clienteDAO;
        this.profesionalDAO = profesionalDAO;
        this.verificacion = verificacion;
    }

    // Paso 1 del registro. Valida todo, incluido correo y NIF repetidos, y genera los dos códigos
    // simulados. No inserta nada. Llamarlo otra vez sirve para reenviar: los códigos viejos dejan de valer.
    // Público: aún no hay sesión. El rol ADMINISTRADOR no se puede crear desde aquí.
    public CodigosVerificacionDTO iniciarRegistro(RegistroUsuarioDTO dto) {
        DatosRegistro datos = validarRegistro(dto);
        return verificacion.generar(datos.email(), datos.telefono());
    }

    // Paso 2 del registro. Vuelve a validar, comprueba los dos códigos y solo entonces crea la cuenta.
    // Es la única forma de crear una cuenta de cliente o profesional.
    public Usuario confirmarRegistro(RegistroUsuarioDTO dto, String codigoCorreo, String codigoSms) {
        DatosRegistro datos = validarRegistro(dto);
        verificacion.comprobar(datos.email(), datos.telefono(), codigoCorreo, codigoSms);
        Usuario usuario = crearCuenta(dto, datos);
        verificacion.descartar();
        return usuario;
    }

    private DatosRegistro validarRegistro(RegistroUsuarioDTO dto) {
        if (dto == null) {
            throw new ValidationException("Faltan los datos del registro.");
        }
        // Longitudes máximas según el DDL del v1 (usuarios, clientes y profesionales).
        Validador.exigirTexto("nombre", dto.nombre(), NOMBRE_MAX);
        Validador.exigirTexto("apellidos", dto.apellidos(), APELLIDOS_MAX);
        Validador.exigirTexto("correo electrónico", dto.email(), EMAIL_MAX);
        if (!Validador.esEmailValido(dto.email())) {
            throw new ValidationException(MSG_EMAIL_FORMATO);
        }
        // Obligatorio para clientes y profesionales. Se guarda normalizado.
        String nif = Validador.exigirNif(dto.nif());
        validarPassword(dto.password());
        if (dto.rol() != RolUsuario.CLIENTE && dto.rol() != RolUsuario.PROFESIONAL) {
            throw new ValidationException("Solo se puede registrar un cliente o un profesional.");
        }
        // Cliente y profesional dan teléfono. Recibe el código del SMS simulado.
        Validador.exigirNoVacio("teléfono", dto.telefono());
        if (!Validador.esTelefonoValido(dto.telefono())) {
            throw new ValidationException("El teléfono solo puede tener números (9 a 15 dígitos).");
        }
        if (dto.rol() == RolUsuario.CLIENTE) {
            // La dirección principal es opcional, pero si viene no puede pasar de VARCHAR(255).
            if (dto.direccionPrincipal() != null && dto.direccionPrincipal().trim().length() > DIRECCION_MAX) {
                throw new ValidationException("El campo \"dirección principal\" admite como máximo "
                    + DIRECCION_MAX + " caracteres.");
            }
        } else {
            Validador.exigirTarifaValida(dto.tarifaHoraBase());
            if (dto.radioCoberturaKm() == null || dto.radioCoberturaKm() <= 0) {
                throw new ValidationException("El radio de cobertura debe ser mayor que cero.");
            }
            Validador.exigirTexto("código postal base", dto.codigoPostalBase(), CODIGO_POSTAL_MAX);
        }

        String email = dto.email().trim().toLowerCase();
        if (usuarioDAO.existeEmail(email)) {
            throw new DuplicateKeyException(MSG_DUPLICADO);
        }
        if (usuarioDAO.existeNif(nif)) {
            throw new DuplicateKeyException(MSG_NIF_DUPLICADO);
        }
        return new DatosRegistro(email, nif, dto.telefono().replace(" ", "").trim());
    }

    // Guarda la cuenta. Solo se llama desde confirmarRegistro, con los códigos ya comprobados.
    private Usuario crearCuenta(RegistroUsuarioDTO dto, DatosRegistro datos) {
        String nif = datos.nif();
        Usuario usuario;
        if (dto.rol() == RolUsuario.CLIENTE) {
            Cliente cliente = new Cliente();
            cliente.setTelefono(datos.telefono());
            cliente.setDireccionPrincipal(dto.direccionPrincipal());
            usuario = cliente;
        } else {
            Profesional p = new Profesional();
            p.setTarifaHoraBase(dto.tarifaHoraBase());
            p.setRadioCoberturaKm(dto.radioCoberturaKm());
            p.setCodigoPostalBase(dto.codigoPostalBase().trim());
            p.setTelefono(datos.telefono());
            usuario = p;
        }
        usuario.setNombre(dto.nombre().trim());
        usuario.setApellidos(dto.apellidos().trim());
        usuario.setEmail(datos.email());
        usuario.setNif(nif);
        usuario.setPasswordHash(BCrypt.withDefaults().hashToString(COSTE_BCRYPT, dto.password().toCharArray()));
        usuario.setRol(dto.rol());
        usuario.setActivo(true);

        // Usuario y cliente/profesional se guardan juntos o no se guarda nada.
        Connection conn = TransaccionUtil.abrir();
        try {
            usuarioDAO.insertar(usuario, conn);
            if (usuario instanceof Cliente c) {
                clienteDAO.insertar(c, conn);
            } else {
                profesionalDAO.insertar((Profesional) usuario, conn);
            }
            TransaccionUtil.commit(conn);
        } catch (DuplicateKeyException e) {
            TransaccionUtil.rollback(conn);
            throw new DuplicateKeyException(mensajeDuplicado(nif), e);
        } catch (LocalRepairException e) {
            TransaccionUtil.rollback(conn);
            throw e;
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(conn);
            LOG.log(Level.SEVERE, "Error al registrar usuario: " + e.getClass().getSimpleName());
            throw new LocalRepairException("No se pudo completar el registro.", e);
        } finally {
            TransaccionUtil.cerrar(conn);
        }
        LOG.info("Usuario registrado: id " + usuario.getIdUsuario() + ", rol " + usuario.getRol());
        return usuario;
    }

    // El UNIQUE puede saltar por el correo o por el NIF: se mira si el NIF ya está guardado.
    // Si esa consulta falla se avisa del correo, para no tapar el error original.
    private String mensajeDuplicado(String nif) {
        try {
            return usuarioDAO.existeNif(nif) ? MSG_NIF_DUPLICADO : MSG_DUPLICADO;
        } catch (RuntimeException e) {
            LOG.warning("No se pudo comprobar el NIF repetido: " + e.getClass().getSimpleName());
            return MSG_DUPLICADO;
        }
    }

    // Público. Mismo mensaje si el correo no existe o la contraseña falla, para no dar pistas.
    public Usuario login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            throw new ValidationException("Introduce el correo y la contraseña.");
        }
        // Sección 1.8: el formato se valida antes de llegar al DAO. Solo habla del formato,
        // no dice si la cuenta existe.
        if (!Validador.esEmailValido(email)) {
            throw new ValidationException(MSG_EMAIL_FORMATO);
        }
        String clave = email.trim().toLowerCase();
        exigirNoBloqueado(clave);
        Usuario usuario = usuarioDAO.buscarPorEmail(clave).orElse(null);
        if (usuario == null) {
            LOG.warning("Login fallido: correo no registrado");
            registrarFallo(clave);
            throw new AccessDeniedException(MSG_LOGIN);
        }
        // Una contraseña más larga que el límite nunca pudo registrarse: se trata como incorrecta.
        if (excedeLimite(password)) {
            LOG.warning("Login fallido: contraseña demasiado larga, usuario id " + usuario.getIdUsuario());
            registrarFallo(clave);
            throw new AccessDeniedException(MSG_LOGIN);
        }
        boolean correcta = BCrypt.verifyer().verify(password.toCharArray(), usuario.getPasswordHash()).verified;
        if (!correcta) {
            LOG.warning("Login fallido: contraseña incorrecta, usuario id " + usuario.getIdUsuario());
            registrarFallo(clave);
            throw new AccessDeniedException(MSG_LOGIN);
        }
        fallosLogin.remove(clave);
        if (!usuario.isActivo()) {
            LOG.warning("Login rechazado: usuario id " + usuario.getIdUsuario() + " inactivo");
            throw new AccessDeniedException("Tu cuenta está desactivada. Contacta con el administrador.");
        }

        Usuario completo = cargarCompleto(usuario);
        if (completo instanceof Profesional p && p.getEstadoCuenta() == EstadoCuenta.BLOQUEADO) {
            LOG.warning("Login rechazado: profesional id " + p.getIdUsuario() + " bloqueado");
            throw new AccessDeniedException("Tu cuenta está bloqueada. Contacta con el administrador.");
        }
        // Un profesional CONGELADO_REVISION puede entrar; los servicios limitan lo que puede hacer.
        // La cuenta está activa en la BD, así que ya no puede seguir marcada como suspendida en memoria.
        SessionManager.getInstance().quitarSuspendido(completo.getIdUsuario());
        SessionManager.getInstance().iniciarSesion(completo);
        return completo;
    }

    // Se mira antes de consultar la base: un correo bloqueado no revela si existe ni cuesta una consulta.
    private void exigirNoBloqueado(String clave) {
        FalloLogin f = fallosLogin.get(clave);
        if (f == null || f.bloqueadoHasta == null) {
            return;
        }
        Instant ahora = reloj.instant();
        if (ahora.isBefore(f.bloqueadoHasta)) {
            long minutos = Math.max(1, java.time.Duration.between(ahora, f.bloqueadoHasta).plusSeconds(59).toMinutes());
            LOG.warning("Login rechazado: demasiados intentos fallidos");
            throw new AccessDeniedException("Demasiados intentos fallidos. Inténtalo de nuevo en " + minutos
                + (minutos == 1 ? " minuto." : " minutos."));
        }
        fallosLogin.remove(clave);
    }

    private void registrarFallo(String clave) {
        fallosLogin.compute(clave, (k, f) -> {
            FalloLogin nuevo = f == null ? new FalloLogin() : f;
            nuevo.intentos++;
            if (nuevo.intentos >= MAX_INTENTOS_LOGIN) {
                nuevo.bloqueadoHasta = reloj.instant().plus(java.time.Duration.ofMinutes(MINUTOS_BLOQUEO_LOGIN));
            }
            return nuevo;
        });
    }

    public void logout() {
        SessionManager.getInstance().cerrarSesion();
    }

    public void cambiarPassword(String actual, String nueva) {
        Usuario sesion = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL, RolUsuario.ADMINISTRADOR);
        if (actual == null || actual.isEmpty()) {
            throw new ValidationException("Introduce la contraseña actual.", List.of("actual"));
        }
        try {
            validarPassword(nueva);
        } catch (ValidationException e) {
            throw new ValidationException(e.getMessage(), List.of("nueva"));
        }
        Usuario usuario = usuarioDAO.buscarPorId(sesion.getIdUsuario())
            .orElseThrow(() -> new EntityNotFoundException("El usuario ya no existe."));
        if (excedeLimite(actual)
            || !BCrypt.verifyer().verify(actual.toCharArray(), usuario.getPasswordHash()).verified) {
            LOG.warning("Cambio de contraseña rechazado: actual incorrecta, usuario id " + usuario.getIdUsuario());
            throw new ValidationException("La contraseña actual no es correcta.", List.of("actual"));
        }
        if (nueva.equals(actual)) {
            throw new ValidationException("La contraseña nueva debe ser distinta de la actual.", List.of("nueva"));
        }
        String hash = BCrypt.withDefaults().hashToString(COSTE_BCRYPT, nueva.toCharArray());
        usuarioDAO.actualizarPassword(usuario.getIdUsuario(), hash);
        LOG.info("Contraseña cambiada: usuario id " + usuario.getIdUsuario());
    }

    static void validarPassword(String password) {
        if (password == null || password.length() < PASSWORD_MIN) {
            throw new ValidationException("La contraseña debe tener al menos " + PASSWORD_MIN + " caracteres.");
        }
        if (excedeLimite(password)) {
            throw new ValidationException("La contraseña es demasiado larga (máximo " + PASSWORD_MAX_BYTES
                + " bytes; las letras con tilde y los símbolos ocupan más de uno).");
        }
    }

    // true si el texto ocupa más bytes UTF-8 de los que BCrypt admite.
    static boolean excedeLimite(String texto) {
        return texto.getBytes(StandardCharsets.UTF_8).length > PASSWORD_MAX_BYTES;
    }

    private Usuario cargarCompleto(Usuario usuario) {
        return switch (usuario.getRol()) {
            case CLIENTE -> clienteDAO.buscarPorId(usuario.getIdUsuario()).map(c -> (Usuario) c).orElse(usuario);
            case PROFESIONAL -> profesionalDAO.buscarPorId(usuario.getIdUsuario()).map(p -> (Usuario) p)
                .orElse(usuario);
            default -> usuario;
        };
    }
}
