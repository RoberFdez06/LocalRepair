package com.localrepair.services;

import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.EntityNotFoundException;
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
import java.math.BigDecimal;
import java.util.List;
import java.util.logging.Logger;

// Consulta y edición del perfil propio (RF-03). El correo no se puede cambiar.
public class UsuarioService {
    private static final Logger LOG = LoggerConfig.getLogger(UsuarioService.class);
    // Mismos tamaños de columna que en el registro.
    private static final int NOMBRE_MAX = AuthService.NOMBRE_MAX;
    private static final int APELLIDOS_MAX = AuthService.APELLIDOS_MAX;
    private static final int DIRECCION_MAX = AuthService.DIRECCION_MAX;

    private final UsuarioDAO usuarioDAO;
    private final ClienteDAO clienteDAO;
    private final ProfesionalDAO profesionalDAO;

    public UsuarioService() {
        this(new UsuarioDAOJdbc(), new ClienteDAOJdbc(), new ProfesionalDAOJdbc());
    }

    public UsuarioService(UsuarioDAO usuarioDAO, ClienteDAO clienteDAO, ProfesionalDAO profesionalDAO) {
        this.usuarioDAO = usuarioDAO;
        this.clienteDAO = clienteDAO;
        this.profesionalDAO = profesionalDAO;
    }

    // Devuelve un Cliente, un Profesional o un Usuario (administrador) según el rol.
    public Usuario obtenerPerfil() {
        Usuario sesion = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL, RolUsuario.ADMINISTRADOR);
        int id = sesion.getIdUsuario();
        Usuario perfil = switch (sesion.getRol()) {
            case CLIENTE -> clienteDAO.buscarPorId(id).map(c -> (Usuario) c).orElse(null);
            case PROFESIONAL -> profesionalDAO.buscarPorId(id).map(p -> (Usuario) p).orElse(null);
            default -> usuarioDAO.buscarPorId(id).orElse(null);
        };
        if (perfil == null) {
            throw new EntityNotFoundException("Tu perfil ya no existe.");
        }
        return perfil;
    }

    // Los campos que no son del rol del usuario se ignoran (se puede pasar null).
    // Se hacen dos UPDATE seguidos (usuarios y luego clientes/profesionales) porque esos DAO no tienen
    // versión con Connection; todas las validaciones se hacen antes de escribir nada.
    public Usuario actualizarPerfil(String nombre, String apellidos, String telefono, String direccionPrincipal,
                                    BigDecimal tarifaHoraBase, Integer radioCoberturaKm, String codigoPostalBase) {
        Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL, RolUsuario.ADMINISTRADOR);
        Validador.exigirTexto("nombre", nombre, NOMBRE_MAX);
        Validador.exigirTexto("apellidos", apellidos, APELLIDOS_MAX);
        Usuario actual = obtenerPerfil();
        actual.setNombre(nombre.trim());
        actual.setApellidos(apellidos.trim());

        if (actual instanceof Cliente c) {
            Validador.exigirNoVacio("teléfono", telefono);
            if (!Validador.esTelefonoValido(telefono)) {
                throw new ValidationException("El teléfono solo puede tener números (9 a 15 dígitos).",
                    List.of("teléfono"));
            }
            if (direccionPrincipal != null && !direccionPrincipal.isBlank()) {
                Validador.exigirTexto("dirección principal", direccionPrincipal, DIRECCION_MAX);
            }
            c.setTelefono(telefono.replace(" ", "").trim());
            c.setDireccionPrincipal(direccionPrincipal);
        } else if (actual instanceof Profesional p) {
            Validador.exigirTarifaValida(tarifaHoraBase);
            if (radioCoberturaKm == null || radioCoberturaKm <= 0) {
                throw new ValidationException("El radio de cobertura debe ser mayor que cero.");
            }
            Validador.exigirNoVacio("código postal base", codigoPostalBase);
            p.setTarifaHoraBase(tarifaHoraBase);
            p.setRadioCoberturaKm(radioCoberturaKm);
            p.setCodigoPostalBase(codigoPostalBase.trim());
        }

        usuarioDAO.actualizarDatos(actual);
        if (actual instanceof Cliente c) {
            clienteDAO.actualizar(c);
        } else if (actual instanceof Profesional p) {
            profesionalDAO.actualizar(p);
        }
        // La sesión guarda el usuario: se refresca para que muestre los datos nuevos.
        SessionManager.getInstance().actualizarUsuario(actual);
        LOG.info("Perfil actualizado: usuario id " + actual.getIdUsuario());
        return actual;
    }
}
