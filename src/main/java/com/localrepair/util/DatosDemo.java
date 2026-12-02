package com.localrepair.util;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.localrepair.config.AppConfig;
import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.CodigosVerificacionDTO;
import com.localrepair.dto.RegistroUsuarioDTO;
import com.localrepair.enums.EstadoCita;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.EstadoValidacion;
import com.localrepair.enums.NivelUrgencia;
import com.localrepair.enums.RolUsuario;
import com.localrepair.models.AcreditacionProfesional;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Cita;
import com.localrepair.models.Pago;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.Profesional;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.models.Vivienda;
import com.localrepair.repository.AcreditacionDAO;
import com.localrepair.repository.CategoriaDAO;
import com.localrepair.repository.CitaDAO;
import com.localrepair.repository.HistoricoDemoDAO;
import com.localrepair.repository.ProfesionalDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.UsuarioDAO;
import com.localrepair.repository.ViviendaDAO;
import com.localrepair.repository.jdbc.AcreditacionDAOJdbc;
import com.localrepair.repository.jdbc.AdjuntoDAOJdbc;
import com.localrepair.repository.jdbc.CategoriaDAOJdbc;
import com.localrepair.repository.jdbc.CitaDAOJdbc;
import com.localrepair.repository.jdbc.HistoricoDemoDAOJdbc;
import com.localrepair.repository.jdbc.ProfesionalDAOJdbc;
import com.localrepair.repository.jdbc.SolicitudDAOJdbc;
import com.localrepair.repository.jdbc.UsuarioDAOJdbc;
import com.localrepair.repository.jdbc.ViviendaDAOJdbc;
import com.localrepair.security.SessionManager;
import com.localrepair.services.AuthService;
import com.localrepair.services.SolicitudService;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

// Datos de demostración: se ejecuta con "mvn -q exec:java -Dexec.args=--seed" (o desde App con --seed).
// Crea un administrador, 2 clientes con viviendas, 3 profesionales acreditados y algunas solicitudes.
// Además crea una tercera clienta con trabajos ya pagados en meses pasados para la analítica.
// Luego añade las cuentas de CatalogoDemo: un técnico de cada categoría en las zonas 417 y 410 y
// 4 clientes con 2 averías abiertas cada uno.
// Al final pone en cada avería de demo sus fotos de ejemplo.
// Todas las cuentas usan la misma contraseña de demo; los hashes BCrypt se generan aquí, no están en el SQL.
public final class DatosDemo {
    public static final String CLAVE_DEMO = "Demo1234!";
    private static final Logger LOG = LoggerConfig.getLogger(DatosDemo.class);
    private static final String EMAIL_CLIENTE = "cliente@localrepair.es";
    private static final String EMAIL_CLIENTE2 = "cliente2@localrepair.es";
    private static final String EMAIL_HISTORICO = "cliente3@localrepair.es";

    // Una avería abierta de los datos básicos.
    private record Abierta(String email, String categoria, String titulo, String descripcion,
                           NivelUrgencia urgencia) {
    }

    private static final Abierta FUGA_BANO = new Abierta(EMAIL_CLIENTE, "Fontanería",
        "Fuga de agua en baño principal",
        "Sale agua de forma continua bajo el lavabo. He cerrado la llave de paso. El suelo está mojado.",
        NivelUrgencia.EMERGENCIA);
    private static final Abierta DIFERENCIAL_HORNO = new Abierta(EMAIL_CLIENTE, "Electricidad",
        "Salta el diferencial al encender el horno",
        "Cada vez que enciendo el horno salta el diferencial de la cocina.", NivelUrgencia.URGENTE_24H);
    private static final Abierta GRIFO_COCINA = new Abierta(EMAIL_CLIENTE2, "Fontanería",
        "Grifo de la cocina gotea", "El grifo monomando de la cocina gotea aunque esté cerrado.",
        NivelUrgencia.NORMAL);

    // Un trabajo antiguo. diasAtras es el día de la obra contado desde hoy y diasEspera los días que pasan
    // desde que se publica hasta la obra. casa es la posición de la vivienda en viviendasDeCarmen.
    // Cada trabajo cae en un día distinto, así un técnico nunca tiene dos citas a la vez (RN-02).
    private record Trabajo(int diasAtras, int diasEspera, String tecnico, int casa, String categoria,
                           String titulo, String horas, String materiales, NivelUrgencia urgencia,
                           boolean tarde) {
    }

    // Juan y Manuel solo hacen Fontanería y Sofía solo Electricidad, que es donde están validados (RN-01).
    // Cada uno trabaja en viviendas de su zona: las casas 0 a 4 son de la zona 417 y la 5 y la 6 de Sevilla (410).
    // Cubren los últimos 6 meses y los 6 anteriores, para que la analítica pueda comparar.
    private static final List<Trabajo> TRABAJOS = List.of(
        new Trabajo(2, 1, "juan", 0, "Fontanería", "Cambio de cisterna del baño", "2.5", "95.00",
            NivelUrgencia.NORMAL, false),
        new Trabajo(6, 2, "sofia", 1, "Electricidad", "Enchufes de la cocina sin corriente", "2", "35.00",
            NivelUrgencia.URGENTE_24H, false),
        new Trabajo(11, 1, "manuel", 5, "Fontanería", "Atasco en el fregadero", "1.5", "20.00",
            NivelUrgencia.URGENTE_24H, true),
        new Trabajo(16, 3, "sofia", 0, "Electricidad", "Cambio del cuadro eléctrico", "4", "180.00",
            NivelUrgencia.NORMAL, false),
        new Trabajo(22, 2, "juan", 3, "Fontanería", "Fuga en la toma de la lavadora", "2", "45.00",
            NivelUrgencia.URGENTE_24H, false),
        new Trabajo(27, 4, "manuel", 6, "Fontanería", "Cambio del grifo del lavabo", "1.5", "60.00",
            NivelUrgencia.NORMAL, false),
        new Trabajo(35, 3, "sofia", 4, "Electricidad", "Instalación de lámparas en el salón", "3", "40.00",
            NivelUrgencia.NORMAL, true),
        new Trabajo(43, 2, "juan", 1, "Fontanería", "Termo eléctrico que pierde agua", "3", "150.00",
            NivelUrgencia.URGENTE_24H, false),
        new Trabajo(52, 4, "manuel", 5, "Fontanería", "Revisión de las bajantes", "2", "30.00",
            NivelUrgencia.NORMAL, false),
        new Trabajo(61, 3, "sofia", 0, "Electricidad", "Diferencial que salta cuando llueve", "2.5", "25.00",
            NivelUrgencia.URGENTE_24H, false),
        new Trabajo(74, 2, "juan", 2, "Fontanería", "Cambio de la llave de paso", "1.5", "40.00",
            NivelUrgencia.NORMAL, true),
        new Trabajo(88, 4, "sofia", 3, "Electricidad", "Punto de luz en la terraza", "2", "55.00",
            NivelUrgencia.NORMAL, false),
        new Trabajo(101, 3, "manuel", 6, "Fontanería", "Fuga bajo el plato de ducha", "3.5", "110.00",
            NivelUrgencia.EMERGENCIA, false),
        new Trabajo(116, 2, "juan", 4, "Fontanería", "Cambio del sifón de la cocina", "1", "18.00",
            NivelUrgencia.NORMAL, false),
        new Trabajo(129, 3, "sofia", 1, "Electricidad", "Toma de tierra en el garaje", "3", "70.00",
            NivelUrgencia.NORMAL, true),
        new Trabajo(143, 4, "manuel", 5, "Fontanería", "Cisterna que no carga", "1.5", "35.00",
            NivelUrgencia.NORMAL, false),
        new Trabajo(190, 5, "juan", 0, "Fontanería", "Tubería rota en el patio", "3", "85.00",
            NivelUrgencia.URGENTE_24H, false),
        new Trabajo(212, 4, "sofia", 1, "Electricidad", "Cambio de enchufes del dormitorio", "2", "30.00",
            NivelUrgencia.NORMAL, false),
        new Trabajo(236, 6, "manuel", 6, "Fontanería", "Grifo de la bañera que gotea", "1.5", "45.00",
            NivelUrgencia.NORMAL, true),
        new Trabajo(259, 5, "sofia", 0, "Electricidad", "Luces del pasillo que parpadean", "2", "20.00",
            NivelUrgencia.NORMAL, false),
        new Trabajo(283, 4, "juan", 2, "Fontanería", "Atasco en el inodoro", "1.5", "15.00",
            NivelUrgencia.URGENTE_24H, false),
        new Trabajo(307, 6, "manuel", 5, "Fontanería", "Cambio del calentador de gas", "4", "160.00",
            NivelUrgencia.NORMAL, false),
        new Trabajo(325, 5, "sofia", 4, "Electricidad", "Revisión de la instalación eléctrica", "3", "0.00",
            NivelUrgencia.NORMAL, false));

    private DatosDemo() {
    }

    public static void main(String[] args) {
        sembrar();
    }

    // Cada parte se siembra solo si falta. Así en una base ya creada se pueden añadir los trabajos antiguos
    // volviendo a lanzar --seed, sin duplicar lo que ya hay.
    public static void sembrar() {
        if (!Database.probarConexion()) {
            throw new IllegalStateException("No hay conexión con MySQL. Levanta Docker y revisa config/config.properties.");
        }
        UsuarioDAO usuarioDAO = new UsuarioDAOJdbc();
        AuthService auth = new AuthService();
        if (usuarioDAO.existeEmail("admin@localrepair.es")) {
            LOG.info("Los datos básicos de demostración ya existen; no se vuelven a sembrar.");
        } else {
            sembrarBase(usuarioDAO, auth);
        }
        sembrarAmpliacion(usuarioDAO, auth);
        sembrarHistorico(usuarioDAO, auth);
        sembrarFotos(usuarioDAO);
        SessionManager.getInstance().cerrarSesion();
    }

    // Las averías que crea esta clase. Sirve para ponerles fotos sin tocar ninguna otra.
    static List<FotosDemo.AveriaDemo> averiasDemo() {
        List<FotosDemo.AveriaDemo> averias = new ArrayList<>();
        for (Abierta a : List.of(FUGA_BANO, DIFERENCIAL_HORNO, GRIFO_COCINA)) {
            averias.add(new FotosDemo.AveriaDemo(a.email(), a.categoria(), a.titulo(), a.descripcion()));
        }
        for (Trabajo t : TRABAJOS) {
            averias.add(new FotosDemo.AveriaDemo(EMAIL_HISTORICO, t.categoria(), t.titulo(), descripcionDe(t)));
        }
        for (CatalogoDemo.Cliente c : CatalogoDemo.CLIENTES_NUEVOS) {
            for (CatalogoDemo.Averia a : c.averias()) {
                averias.add(new FotosDemo.AveriaDemo(c.email(), a.categoria(), a.titulo(), a.descripcion()));
            }
        }
        return averias;
    }

    // Cuentas de CatalogoDemo. Cada una se crea solo si su correo no existe, así funciona también en una base
    // que ya tenía la demo antigua: basta con volver a lanzar --seed.
    private static void sembrarAmpliacion(UsuarioDAO usuarioDAO, AuthService auth) {
        Optional<Usuario> admin = usuarioDAO.buscarPorEmail("admin@localrepair.es");
        if (admin.isEmpty()) {
            LOG.warning("Falta el administrador de demostración; no se crean las cuentas nuevas.");
            return;
        }
        CategoriaDAO categoriaDAO = new CategoriaDAOJdbc();
        AcreditacionDAO acreditacionDAO = new AcreditacionDAOJdbc();
        ViviendaDAO viviendaDAO = new ViviendaDAOJdbc();
        SolicitudDAO solicitudDAO = new SolicitudDAOJdbc();
        int creadas = 0;
        for (CatalogoDemo.Tecnico t : CatalogoDemo.TECNICOS_NUEVOS) {
            if (usuarioDAO.existeEmail(t.email())) {
                continue;
            }
            Usuario u = registrar(auth, profesional(t.nombre(), t.apellidos(), t.email(), t.nif(), t.telefono(),
                t.tarifa(), t.radioKm(), t.codigoPostal()));
            acreditar(acreditacionDAO, categoriaDAO, u.getIdUsuario(), t.categoria(), t.licencia(),
                admin.get().getIdUsuario());
            creadas++;
        }
        for (CatalogoDemo.Cliente c : CatalogoDemo.CLIENTES_NUEVOS) {
            if (usuarioDAO.existeEmail(c.email())) {
                continue;
            }
            Usuario u = registrar(auth, cliente(c.nombre(), c.apellidos(), c.email(), c.nif(), c.telefono()));
            int casa = vivienda(viviendaDAO, u.getIdUsuario(), c.aliasVivienda(), c.direccion(), c.codigoPostal(),
                c.poblacion());
            for (CatalogoDemo.Averia a : c.averias()) {
                solicitud(solicitudDAO, categoriaDAO, u.getIdUsuario(), casa,
                    new Abierta(c.email(), a.categoria(), a.titulo(), a.descripcion(), a.urgencia()));
            }
            creadas++;
        }
        if (creadas > 0) {
            LOG.info("Cuentas de demostración nuevas creadas: " + creadas);
        }
    }

    // Va al final: si una foto falla, el resto de la demo ya está creado.
    private static void sembrarFotos(UsuarioDAO usuarioDAO) {
        SolicitudDAO solicitudDAO = new SolicitudDAOJdbc();
        FotosDemo fotos = new FotosDemo(
            email -> usuarioDAO.buscarPorEmail(email)
                .map(u -> solicitudDAO.listarPorCliente(u.getIdUsuario()))
                .orElse(List.of()),
            new AdjuntoDAOJdbc(),
            Path.of(AppConfig.getUploadsDir(), SolicitudService.CARPETA_ADJUNTOS),
            origen -> FileManager.guardar(origen, SolicitudService.CARPETA_ADJUNTOS));
        int fallos = fotos.completar(averiasDemo());
        if (fallos > 0) {
            LOG.warning("Faltan fotos de ejemplo en " + fallos + " averías. Lanza --seed otra vez.");
        }
    }

    private static void sembrarBase(UsuarioDAO usuarioDAO, AuthService auth) {
        CategoriaDAO categoriaDAO = new CategoriaDAOJdbc();
        ViviendaDAO viviendaDAO = new ViviendaDAOJdbc();
        SolicitudDAO solicitudDAO = new SolicitudDAOJdbc();
        AcreditacionDAO acreditacionDAO = new AcreditacionDAOJdbc();

        int idAdmin = crearAdmin(usuarioDAO);

        // Los NIF son inventados, con la letra o el dígito de control correctos.
        Usuario roberto = registrar(auth, cliente("Roberto", "Fernández Ruiz", EMAIL_CLIENTE,
            "11111111H", "600111222"));
        Usuario ana = registrar(auth, cliente("Ana", "Torres Gil", EMAIL_CLIENTE2,
            "22222222J", "600333444"));
        Usuario juan = registrar(auth, profesional("Juan", "Pérez Soto", "profesional@localrepair.es",
            "33333333P", "611222333", "35.00", 25, "41749"));
        // Manuel trabaja en Sevilla capital (zona 410). Juan y Sofía en el Bajo Guadalquivir (zona 417).
        // Así el filtro por zona se nota: Manuel no ve las averías de Roberto y Juan no ve la de Ana.
        Usuario manuel = registrar(auth, profesional("Manuel", "Gómez Lara", "profesional2@localrepair.es",
            "X1234567L", "622333444", "40.00", 25, "41010"));
        Usuario sofia = registrar(auth, profesional("Sofía", "Ruiz Mena", "profesional3@localrepair.es",
            "B12345674", "633444555", "38.00", 30, "41710"));

        // Las acreditaciones se aprueban con el administrador de demo.
        acreditar(acreditacionDAO, categoriaDAO, juan.getIdUsuario(), "Fontanería", "FON-0001", idAdmin);
        acreditar(acreditacionDAO, categoriaDAO, manuel.getIdUsuario(), "Fontanería", "FON-0002", idAdmin);
        acreditar(acreditacionDAO, categoriaDAO, sofia.getIdUsuario(), "Electricidad", "ELE-0003", idAdmin);

        int casa = vivienda(viviendaDAO, roberto.getIdUsuario(), "Casa El Cuervo", "C/ Real 12", "41749", "El Cuervo de Sevilla");
        int piso = vivienda(viviendaDAO, roberto.getIdUsuario(), "Piso Lebrija", "Av. Sevilla 45", "41740", "Lebrija");
        int anaPiso = vivienda(viviendaDAO, ana.getIdUsuario(), "Piso Triana", "C/ Pagés del Corro 3", "41010", "Sevilla");

        solicitud(solicitudDAO, categoriaDAO, roberto.getIdUsuario(), casa, FUGA_BANO);
        solicitud(solicitudDAO, categoriaDAO, roberto.getIdUsuario(), piso, DIFERENCIAL_HORNO);
        solicitud(solicitudDAO, categoriaDAO, ana.getIdUsuario(), anaPiso, GRIFO_COCINA);

        LOG.info("Datos de demostración creados. Contraseña de todas las cuentas: ver README.");
    }

    // Trabajos ya terminados y pagados en meses pasados, para que la analítica (RF-26) tenga historia.
    // Los hace una gestora de inmuebles con viviendas en varias poblaciones. Así no cambian las solicitudes
    // abiertas, la agenda de hoy ni las viviendas de los otros clientes.
    // La marca de que ya están hechos es que Carmen tenga solicitudes. Todos los trabajos se guardan en una
    // sola transacción, así que si algo falla no queda ninguno y otro --seed lo vuelve a intentar.
    // Carmen y sus viviendas se reutilizan si ya existen.
    private static void sembrarHistorico(UsuarioDAO usuarioDAO, AuthService auth) {
        SolicitudDAO solicitudDAO = new SolicitudDAOJdbc();
        Optional<Usuario> carmen = usuarioDAO.buscarPorEmail(EMAIL_HISTORICO);
        if (carmen.isPresent() && !solicitudDAO.listarPorCliente(carmen.get().getIdUsuario()).isEmpty()) {
            LOG.info("Los trabajos antiguos de demostración ya existen; no se vuelven a sembrar.");
            return;
        }
        Map<String, Integer> tecnicos = new HashMap<>();
        for (String[] t : new String[][] {{"juan", "profesional@localrepair.es"},
            {"manuel", "profesional2@localrepair.es"}, {"sofia", "profesional3@localrepair.es"}}) {
            Optional<Usuario> u = usuarioDAO.buscarPorEmail(t[1]);
            if (u.isEmpty()) {
                LOG.warning("Falta un profesional de demostración; no se crean los trabajos antiguos.");
                return;
            }
            tecnicos.put(t[0], u.get().getIdUsuario());
        }
        ViviendaDAO viviendaDAO = new ViviendaDAOJdbc();
        CategoriaDAO categoriaDAO = new CategoriaDAOJdbc();
        ProfesionalDAO profesionalDAO = new ProfesionalDAOJdbc();
        CitaDAO citaDAO = new CitaDAOJdbc();
        HistoricoDemoDAO historicoDAO = new HistoricoDemoDAOJdbc();

        int idCarmen = carmen.isPresent() ? carmen.get().getIdUsuario()
            : registrar(auth, cliente("Carmen", "Díaz Romero", EMAIL_HISTORICO, "44444444A", "600555666"))
                .getIdUsuario();
        int[] casas = viviendasDeCarmen(viviendaDAO, idCarmen);

        LocalDate hoy = LocalDate.now();
        List<HistoricoDemoDAO.TrabajoTerminado> trabajos = new ArrayList<>();
        for (Trabajo t : TRABAJOS) {
            int idPro = tecnicos.get(t.tecnico());
            Optional<CategoriaServicio> categoria = categoriaDAO.buscarPorNombre(t.categoria());
            if (categoria.isEmpty()) {
                LOG.warning("Falta una categoría de demostración; no se crean los trabajos antiguos.");
                return;
            }
            LocalDate dia = hoy.minusDays(t.diasAtras());
            // RN-01: solo técnicos validados en la categoría. RN-02: nada de citas el mismo día.
            if (!profesionalDAO.estaAcreditadoEnCategoria(idPro, categoria.get().getIdCategoria())
                || !citaDAO.listarPorProfesional(idPro, dia).isEmpty()) {
                continue;
            }
            Profesional pro = profesionalDAO.buscarPorId(idPro).orElseThrow();
            trabajos.add(trabajoTerminado(t, idCarmen, casas[t.casa()], categoria.get(), idPro,
                pro.getTarifaHoraBase(), dia));
        }
        if (trabajos.isEmpty()) {
            LOG.warning("Ningún técnico de demostración está acreditado; no se crean los trabajos antiguos.");
            return;
        }
        historicoDAO.insertarTrabajosTerminados(trabajos);
        LOG.info("Trabajos antiguos de demostración creados: " + trabajos.size());
    }

    // Viviendas de Carmen: usa las que ya tiene por su alias y crea las que falten.
    private static int[] viviendasDeCarmen(ViviendaDAO dao, int idCarmen) {
        String[][] datos = {
            {"Local Utrera", "C/ Rodrigo Caro 8", "41710", "Utrera"},
            {"Piso Lebrija Centro", "C/ Corredera 21", "41740", "Lebrija"},
            {"Casa Los Palacios", "Av. de Utrera 14", "41720", "Los Palacios y Villafranca"},
            {"Piso El Cuervo", "C/ Arcos 5", "41749", "El Cuervo de Sevilla"},
            {"Casa Las Cabezas", "C/ Sevilla 30", "41730", "Las Cabezas de San Juan"},
            {"Piso Nervión", "C/ Luis Montoto 50", "41005", "Sevilla"},
            {"Casa Los Remedios", "C/ Asunción 22", "41011", "Sevilla"}
        };
        List<Vivienda> existentes = dao.listarPorCliente(idCarmen);
        int[] ids = new int[datos.length];
        for (int i = 0; i < datos.length; i++) {
            String alias = datos[i][0];
            Optional<Vivienda> ya = existentes.stream().filter(v -> alias.equals(v.getAlias())).findFirst();
            ids[i] = ya.isPresent() ? ya.get().getIdVivienda()
                : vivienda(dao, idCarmen, alias, datos[i][1], datos[i][2], datos[i][3]);
        }
        return ids;
    }

    private static String descripcionDe(Trabajo t) {
        return t.titulo() + ". Reparación ya terminada y pagada.";
    }

    // Fechas en el orden real: se publica, se presupuesta, se paga al reservar, se hace la obra
    // con el adelanto al empezar y al día siguiente el cliente da el trabajo por bueno.
    private static HistoricoDemoDAO.TrabajoTerminado trabajoTerminado(Trabajo t, int idCliente, int idVivienda,
                                                                    CategoriaServicio categoria, int idPro,
                                                                    BigDecimal tarifa, LocalDate dia) {
        LocalTime inicio = t.tarde() ? LocalTime.of(16, 0) : LocalTime.of(9, 0);
        LocalDateTime publicada = dia.minusDays(t.diasEspera()).atTime(9, 0).plusMinutes(t.diasAtras() % 50);
        LocalDateTime emitido = publicada.plusHours(3);
        LocalDateTime pagado = emitido.plusHours(5);
        LocalDateTime adelanto = dia.atTime(inicio).plusMinutes(30);
        LocalDateTime cerrada = dia.plusDays(1).atTime(12, 0);

        SolicitudAveria s = new SolicitudAveria();
        s.setIdCliente(idCliente);
        s.setIdVivienda(idVivienda);
        s.setIdCategoria(categoria.getIdCategoria());
        s.setTitulo(t.titulo());
        s.setDescripcion(descripcionDe(t));
        s.setUrgencia(t.urgencia());
        s.setEstado(EstadoSolicitud.PAGADO);
        s.setFechaCreacion(publicada);
        s.setFechaActualizacion(cerrada);

        // RN-03 con la tarifa del técnico y la comisión de la categoría. RN-05: caduca a las 72 horas.
        Presupuesto p = new Presupuesto();
        p.setIdProfesional(idPro);
        p.setHorasEstimadas(new BigDecimal(t.horas()));
        p.setTarifaHoraAplicada(tarifa);
        p.setCosteMateriales(new BigDecimal(t.materiales()));
        p.calcularTotales(categoria.getPorcentajeComision());
        p.setEstado(EstadoPresupuesto.ACEPTADO);
        p.setFechaEmision(emitido);
        p.setFechaCaducidad(emitido.plusHours(72));

        Cita c = new Cita();
        c.setIdProfesional(idPro);
        c.setIdCliente(idCliente);
        c.setFechaIntervencion(dia);
        c.setHoraInicio(inicio);
        c.setHoraFin(inicio.plusHours(2));
        c.setEstado(EstadoCita.COMPLETADA);

        // Pago en dos partes: adelanto de la mitad del neto al empezar y el resto al liberar.
        Pago g = new Pago();
        g.setImporteBruto(p.getImporteTotal());
        g.setComisionRetenida(p.getComisionPlataforma());
        g.setImporteNetoProfesional(p.getImporteTotal().subtract(p.getComisionPlataforma()));
        g.setEstado(EstadoPago.LIBERADO);
        g.setImporteAdelanto(g.calcularAdelanto());
        g.setFechaAdelanto(adelanto);
        g.setFechaPago(pagado);

        return new HistoricoDemoDAO.TrabajoTerminado(s, p, c, g);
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
                                  Abierta abierta) {
        SolicitudAveria s = new SolicitudAveria();
        s.setIdCliente(idCliente);
        s.setIdVivienda(idVivienda);
        s.setIdCategoria(categoriaDAO.buscarPorNombre(abierta.categoria()).orElseThrow().getIdCategoria());
        s.setTitulo(abierta.titulo());
        s.setDescripcion(abierta.descripcion());
        s.setUrgencia(abierta.urgencia());
        dao.insertar(s);
    }
}
