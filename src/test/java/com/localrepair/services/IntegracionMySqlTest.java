package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.localrepair.config.AppConfig;
import com.localrepair.enums.RolUsuario;
import com.localrepair.enums.TipoOperacionIA;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.models.AuditoriaIA;
import com.localrepair.models.Usuario;
import com.localrepair.repository.jdbc.AuditoriaIADAOJdbc;
import com.localrepair.repository.jdbc.UsuarioDAOJdbc;
import com.localrepair.security.SessionManager;
import com.localrepair.services.ai.AIServiceClientMock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

// Prueba de integración: servicios y DAO JDBC reales contra MySQL real, en la base aparte localrepair_test.
// No toca nunca localrepair_db: si la URL no apunta a la base de pruebas, la clase entera se salta.
// Se lanza con: mvn test -Pintegracion (MySQL de docker/ en marcha). Ver docs/entrega-v3/.
@Tag("integracion")
class IntegracionMySqlTest {

    private static final String BASE_PRUEBAS = "localrepair_test";
    private static boolean preparada;

    private final UsuarioDAOJdbc usuarios = new UsuarioDAOJdbc();
    private final AuditoriaIADAOJdbc auditorias = new AuditoriaIADAOJdbc();
    private AsistenteService asistente;

    @BeforeAll
    static void crearBaseDePruebas() throws Exception {
        String url = AppConfig.getDbUrl();
        assumeTrue(url.contains("/" + BASE_PRUEBAS),
            "La URL no apunta a " + BASE_PRUEBAS + ": se salta para no tocar datos reales.");
        String urlRoot = url.replace("/" + BASE_PRUEBAS, "/");
        String claveRoot = System.getenv().getOrDefault("MYSQL_ROOT_PASSWORD", "root_dev");
        try (Connection root = DriverManager.getConnection(urlRoot, "root", claveRoot);
             Statement st = root.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + BASE_PRUEBAS);
            st.execute("CREATE DATABASE " + BASE_PRUEBAS + " CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            st.execute("GRANT ALL ON " + BASE_PRUEBAS + ".* TO '" + AppConfig.getDbUser() + "'@'%'");
        }
        try (Connection c = DriverManager.getConnection(url, AppConfig.getDbUser(), AppConfig.getDbPassword());
             Statement st = c.createStatement()) {
            for (String sql : sentencias(Path.of("db/schema/01_schema.sql"))) {
                st.execute(sql);
            }
            for (String sql : sentencias(Path.of("db/seeds/01_categorias.sql"))) {
                st.execute(sql);
            }
        }
        preparada = true;
    }

    @AfterAll
    static void borrarBaseDePruebas() throws Exception {
        if (!preparada) {
            return;
        }
        String urlRoot = AppConfig.getDbUrl().replace("/" + BASE_PRUEBAS, "/");
        String claveRoot = System.getenv().getOrDefault("MYSQL_ROOT_PASSWORD", "root_dev");
        try (Connection root = DriverManager.getConnection(urlRoot, "root", claveRoot);
             Statement st = root.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + BASE_PRUEBAS);
        }
    }

    @BeforeEach
    void preparar() throws Exception {
        try (Connection c = com.localrepair.config.Database.getConnection(); Statement st = c.createStatement()) {
            st.execute("DELETE FROM auditoria_ia");
            st.execute("DELETE FROM usuarios");
        }
        asistente = new AsistenteService(new AIServiceClientMock(), new AuditoriaIAService(auditorias));
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
    }

    @Test
    void laTasaDeAceptacionSeCalculaEnMySqlSegunLasDecisiones() {
        Usuario cliente = crearCliente("ana@test.es");
        iniciarSesion(cliente);

        asistente.triarAveria("el grifo de la cocina gotea");
        asistente.registrarDecision(TipoOperacionIA.TRIAJE, true);
        asistente.triarAveria("hay una fuga de agua en el baño");
        asistente.registrarDecision(TipoOperacionIA.TRIAJE, false);
        asistente.triarAveria("se ha ido la luz en el salón");

        // Tres sugerencias: una aceptada, una descartada y una sin decidir. Solo una cuenta como aceptada.
        assertEquals(100.0 / 3, auditorias.tasaAceptacion(), 0.01);
    }

    @Test
    void laDecisionSoloMarcaLaUltimaFilaDelUsuarioEnMySql() {
        Usuario ana = crearCliente("ana@test.es");
        Usuario luis = crearCliente("luis@test.es");
        iniciarSesion(ana);
        asistente.triarAveria("primera de Ana");
        asistente.triarAveria("segunda de Ana");
        iniciarSesion(luis);
        asistente.triarAveria("de Luis");

        iniciarSesion(ana);
        asistente.registrarDecision(TipoOperacionIA.TRIAJE, true);

        List<AuditoriaIA> filas = auditorias.listar(10);
        assertEquals(3, filas.size());
        long aceptadas = filas.stream().filter(AuditoriaIA::isAceptadoPorUsuario).count();
        assertEquals(1, aceptadas);
        AuditoriaIA marcada = filas.stream().filter(AuditoriaIA::isAceptadoPorUsuario).findFirst().orElseThrow();
        assertEquals(ana.getIdUsuario(), marcada.getIdUsuario());
        assertFalse(auditorias.marcarUltima(ana.getIdUsuario(), TipoOperacionIA.SERVIBOT, true));
    }

    @Test
    void dosUsuariosConElMismoCorreoSeRechazanPorLaClaveUnicaDeMySql() {
        crearCliente("repetido@test.es");

        assertThrows(DuplicateKeyException.class, () -> crearCliente("repetido@test.es"));
        assertTrue(usuarios.existeEmail("repetido@test.es"));
    }

    @Test
    void laAuditoriaGuardaElTextoConAcentosYNoElTextoDelUsuario() throws Exception {
        Usuario cliente = crearCliente("ana@test.es");
        iniciarSesion(cliente);

        asistente.triarAveria("Mi teléfono es 600112233 y el grifo pierde agua");

        try (Connection c = com.localrepair.config.Database.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT prompt_anonimizado, respuesta_ia FROM auditoria_ia")) {
            assertTrue(rs.next());
            assertFalse(rs.getString(1).contains("600112233"));
            assertTrue(rs.getString(2).contains("Fontanería"));
        }
    }

    private Usuario crearCliente(String email) {
        Usuario u = new Usuario();
        u.setNombre("Test");
        u.setApellidos("Prueba");
        u.setEmail(email);
        u.setPasswordHash("$2a$12$hashDePruebaQueNoEsUnaClaveReal000000000000000000000000");
        u.setRol(RolUsuario.CLIENTE);
        u.setActivo(true);
        usuarios.insertar(u);
        return u;
    }

    private static void iniciarSesion(Usuario u) {
        SessionManager.getInstance().iniciarSesion(u);
    }

    // Parte el script en sentencias: quita los comentarios de línea y corta por «;» al final de línea.
    private static List<String> sentencias(Path script) throws Exception {
        StringBuilder sb = new StringBuilder();
        for (String linea : Files.readAllLines(script)) {
            if (!linea.trim().startsWith("--")) {
                sb.append(linea).append('\n');
            }
        }
        return java.util.Arrays.stream(sb.toString().split(";\\s*\\n"))
            .map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}
