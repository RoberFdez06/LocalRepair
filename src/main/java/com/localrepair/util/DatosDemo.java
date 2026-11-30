package com.localrepair.util;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.CodigosVerificacionDTO;
import com.localrepair.dto.RegistroUsuarioDTO;
import com.localrepair.enums.EstadoValidacion;
import com.localrepair.enums.NivelUrgencia;
import com.localrepair.enums.RolUsuario;
import com.localrepair.models.AcreditacionProfesional;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.models.Vivienda;
import com.localrepair.repository.AcreditacionDAO;
import com.localrepair.repository.CategoriaDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.UsuarioDAO;
import com.localrepair.repository.ViviendaDAO;
import com.localrepair.repository.jdbc.AcreditacionDAOJdbc;
import com.localrepair.repository.jdbc.CategoriaDAOJdbc;
import com.localrepair.repository.jdbc.SolicitudDAOJdbc;
import com.localrepair.repository.jdbc.UsuarioDAOJdbc;
import com.localrepair.repository.jdbc.ViviendaDAOJdbc;
import com.localrepair.security.SessionManager;
import com.localrepair.services.AuthService;
import java.math.BigDecimal;
import java.util.logging.Logger;

// Datos de demostración: se ejecuta con "mvn -q exec:java -Dexec.args=--seed" (o desde App con --seed).
// Crea un administrador, 2 clientes con viviendas, 3 profesionales acreditados y algunas solicitudes.
// Todas las cuentas usan la misma contraseña de demo; los hashes BCrypt se generan aquí, no están en el SQL.
public final class DatosDemo {
    public static final String CLAVE_DEMO = "Demo1234!";
    private static final Logger LOG = LoggerConfig.getLogger(DatosDemo.class);

    private DatosDemo() {
    }

    public static void main(String[] args) {
        sembrar();
    }

    public static void sembrar() {
        if (!Database.probarConexion()) {
            throw new IllegalStateException("No hay conexión con MySQL. Levanta Docker y revisa config/config.properties.");
        }
        UsuarioDAO usuarioDAO = new UsuarioDAOJdbc();
        if (usuarioDAO.existeEmail("admin@localrepair.es")) {
            LOG.info("Los datos de demostración ya existen; no se vuelve a sembrar.");
            return;
        }
        AuthService auth = new AuthService();
        CategoriaDAO categoriaDAO = new CategoriaDAOJdbc();
        ViviendaDAO viviendaDAO = new ViviendaDAOJdbc();
        SolicitudDAO solicitudDAO = new SolicitudDAOJdbc();
        AcreditacionDAO acreditacionDAO = new AcreditacionDAOJdbc();

        int idAdmin = crearAdmin(usuarioDAO);

        // Los NIF son inventados, con la letra o el dígito de control correctos.
        Usuario roberto = registrar(auth, cliente("Roberto", "Fernández Ruiz", "cliente@localrepair.es",
            "11111111H", "600111222"));
        Usuario ana = registrar(auth, cliente("Ana", "Torres Gil", "cliente2@localrepair.es",
            "22222222J", "600333444"));
        Usuario juan = registrar(auth, profesional("Juan", "Pérez Soto", "profesional@localrepair.es",
            "33333333P", "611222333", "35.00", 25, "41749"));
        Usuario manuel = registrar(auth, profesional("Manuel", "Gómez Lara", "profesional2@localrepair.es",
            "X1234567L", "622333444", "40.00", 25, "41740"));
        Usuario sofia = registrar(auth, profesional("Sofía", "Ruiz Mena", "profesional3@localrepair.es",
            "B12345674", "633444555", "38.00", 30, "41710"));

        // Las acreditaciones se aprueban con el administrador de demo.
        acreditar(acreditacionDAO, categoriaDAO, juan.getIdUsuario(), "Fontanería", "FON-0001", idAdmin);
        acreditar(acreditacionDAO, categoriaDAO, manuel.getIdUsuario(), "Fontanería", "FON-0002", idAdmin);
        acreditar(acreditacionDAO, categoriaDAO, sofia.getIdUsuario(), "Electricidad", "ELE-0003", idAdmin);

        int casa = vivienda(viviendaDAO, roberto.getIdUsuario(), "Casa El Cuervo", "C/ Real 12", "41749", "El Cuervo de Sevilla");
        int piso = vivienda(viviendaDAO, roberto.getIdUsuario(), "Piso Lebrija", "Av. Sevilla 45", "41740", "Lebrija");
        int anaPiso = vivienda(viviendaDAO, ana.getIdUsuario(), "Piso Utrera", "C/ Larga 3", "41710", "Utrera");

        solicitud(solicitudDAO, categoriaDAO, roberto.getIdUsuario(), casa, "Fontanería", "Fuga de agua en baño principal",
            "Sale agua de forma continua bajo el lavabo. He cerrado la llave de paso. El suelo está mojado.",
            NivelUrgencia.EMERGENCIA);
        solicitud(solicitudDAO, categoriaDAO, roberto.getIdUsuario(), piso, "Electricidad", "Salta el diferencial al encender el horno",
            "Cada vez que enciendo el horno salta el diferencial de la cocina.", NivelUrgencia.URGENTE_24H);
        solicitud(solicitudDAO, categoriaDAO, ana.getIdUsuario(), anaPiso, "Fontanería", "Grifo de la cocina gotea",
            "El grifo monomando de la cocina gotea aunque esté cerrado.", NivelUrgencia.NORMAL);

        SessionManager.getInstance().cerrarSesion();
        LOG.info("Datos de demostración creados. Contraseña de todas las cuentas: ver README.");
    }

    private static int crearAdmin(UsuarioDAO usuarioDAO) {
        Usuario admin = new Usuario();
        admin.setNombre("Lucía");
        admin.setApellidos("Marín Vega");
        admin.setEmail("admin@localrepair.es");
        admin.setPasswordHash(BCrypt.withDefaults().hashToString(12, CLAVE_DEMO.toCharArray()));
        admin.setRol(RolUsuario.ADMINISTRADOR);
        admin.setActivo(true);
        return usuarioDAO.insertar(admin);
    }

    private static RegistroUsuarioDTO cliente(String nombre, String apellidos, String email, String nif,
                                              String telefono) {
        return new RegistroUsuarioDTO(nombre, apellidos, email, nif, CLAVE_DEMO, RolUsuario.CLIENTE, telefono, null,
            null, null, null);
    }

    private static RegistroUsuarioDTO profesional(String nombre, String apellidos, String email, String nif,
                                                  String telefono, String tarifa, int radio, String codigoPostal) {
        return new RegistroUsuarioDTO(nombre, apellidos, email, nif, CLAVE_DEMO, RolUsuario.PROFESIONAL, telefono,
            null, new BigDecimal(tarifa), radio, codigoPostal);
    }

    // Sigue los dos pasos del registro normal. Usa los códigos simulados que devuelve el primer paso,
    // así las cuentas de demo pasan por las mismas reglas que cualquier otra.
    private static Usuario registrar(AuthService auth, RegistroUsuarioDTO dto) {
        CodigosVerificacionDTO codigos = auth.iniciarRegistro(dto);
        return auth.confirmarRegistro(dto, codigos.codigoCorreo(), codigos.codigoSms());
    }

    private static void acreditar(AcreditacionDAO dao, CategoriaDAO categoriaDAO, int idProfesional,
                                  String categoria, String licencia, int idAdmin) {
        CategoriaServicio c = categoriaDAO.buscarPorNombre(categoria).orElseThrow();
        AcreditacionProfesional a = new AcreditacionProfesional();
        a.setIdProfesional(idProfesional);
        a.setIdCategoria(c.getIdCategoria());
        a.setNumeroLicencia(licencia);
        a.setDocumentoUrl("uploads/licencias/demo.pdf");
        int id = dao.insertar(a);
        dao.actualizarEstado(id, EstadoValidacion.VALIDADO, "Alta de demostración", idAdmin);
    }

    private static int vivienda(ViviendaDAO dao, int idCliente, String alias, String direccion, String cp,
                                String poblacion) {
        Vivienda v = new Vivienda();
        v.setIdCliente(idCliente);
        v.setAlias(alias);
        v.setDireccion(direccion);
        v.setCodigoPostal(cp);
        v.setPoblacion(poblacion);
        return dao.insertar(v);
    }

    private static void solicitud(SolicitudDAO dao, CategoriaDAO categoriaDAO, int idCliente, int idVivienda,
                                  String categoria, String titulo, String descripcion, NivelUrgencia urgencia) {
        SolicitudAveria s = new SolicitudAveria();
        s.setIdCliente(idCliente);
        s.setIdVivienda(idVivienda);
        s.setIdCategoria(categoriaDAO.buscarPorNombre(categoria).orElseThrow().getIdCategoria());
        s.setTitulo(titulo);
        s.setDescripcion(descripcion);
        s.setUrgencia(urgencia);
        dao.insertar(s);
    }
}
