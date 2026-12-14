package com.localrepair.services;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.AppConfig;
import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.FiltroMarketplaceDTO;
import com.localrepair.dto.HistorialViviendaDTO;
import com.localrepair.dto.ResumenMarketplaceDTO;
import com.localrepair.dto.TriajeResultadoDTO;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AIServiceUnavailableException;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.AccountFrozenException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.AdjuntoSolicitud;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Profesional;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.models.Vivienda;
import com.localrepair.repository.AdjuntoDAO;
import com.localrepair.repository.CategoriaDAO;
import com.localrepair.repository.PresupuestoDAO;
import com.localrepair.repository.ProfesionalDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.ViviendaDAO;
import com.localrepair.repository.jdbc.AdjuntoDAOJdbc;
import com.localrepair.repository.jdbc.CategoriaDAOJdbc;
import com.localrepair.repository.jdbc.PresupuestoDAOJdbc;
import com.localrepair.repository.jdbc.ProfesionalDAOJdbc;
import com.localrepair.repository.jdbc.SolicitudDAOJdbc;
import com.localrepair.repository.jdbc.ViviendaDAOJdbc;
import com.localrepair.security.Rbac;
import com.localrepair.services.ai.AsistenteIA;
import com.localrepair.services.ai.AIServiceFactory;
import com.localrepair.util.FileManager;
import com.localrepair.util.TextosEnum;
import com.localrepair.util.Validador;

// Solicitudes de avería (CU-05, RF-05), marketplace (RF-13) y libro técnico de la vivienda (RF-09).
public class SolicitudService {

    private static final Logger LOG = LoggerConfig.getLogger(SolicitudService.class);
    public static final String CARPETA_ADJUNTOS = "averias";
    static final int LONGITUD_PREFIJO_ZONA = 3;
    public static final int MIN_FOTOS = 2;

    private final SolicitudDAO solicitudDAO;
    private final ViviendaDAO viviendaDAO;
    private final CategoriaDAO categoriaDAO;
    private final AdjuntoDAO adjuntoDAO;
    private final ProfesionalDAO profesionalDAO;
    private final PresupuestoDAO presupuestoDAO;
    private final NotificacionService notificacionService;
    private final AsistenteService asistenteService;

    public SolicitudService() {
        this(new SolicitudDAOJdbc(), new ViviendaDAOJdbc(), new CategoriaDAOJdbc(), new AdjuntoDAOJdbc(),
            new ProfesionalDAOJdbc(), new PresupuestoDAOJdbc(), new NotificacionService(), AIServiceFactory.crearSegunConfig());
    }

    public SolicitudService(SolicitudDAO solicitudDAO, ViviendaDAO viviendaDAO, CategoriaDAO categoriaDAO,
                            AdjuntoDAO adjuntoDAO, ProfesionalDAO profesionalDAO, PresupuestoDAO presupuestoDAO,
                            NotificacionService notificacionService, AsistenteIA asistente) {
        this.solicitudDAO = solicitudDAO;
        this.viviendaDAO = viviendaDAO;
        this.categoriaDAO = categoriaDAO;
        this.adjuntoDAO = adjuntoDAO;
        this.profesionalDAO = profesionalDAO;
        this.presupuestoDAO = presupuestoDAO;
        this.notificacionService = notificacionService;
        this.asistenteService = new AsistenteService(asistente);
    }

    // CU-05: publica la avería con sus adjuntos en una sola transacción.
    public SolicitudAveria registrarSolicitud(SolicitudAveria s, List<Path> adjuntos) {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        validarDatos(s);
        // E-01: sin viviendas no se puede publicar.
        if (viviendaDAO.listarPorCliente(cliente.getIdUsuario()).isEmpty()) {
            throw new ValidationException("Debes registrar una vivienda antes");
        }
        Vivienda vivienda = viviendaDAO.buscarPorId(s.getIdVivienda())
            .orElseThrow(() -> new EntityNotFoundException("La vivienda seleccionada no existe."));
        Rbac.exigirPropietario(cliente, vivienda.getIdCliente());
        CategoriaServicio categoria = categoriaDAO.buscarPorId(s.getIdCategoria())
            .orElseThrow(() -> new EntityNotFoundException("La categoría seleccionada no existe."));

        List<Path> archivos = adjuntos == null ? List.of() : adjuntos;
        // E-02: se validan todos antes de guardar nada.
        for (Path p : archivos) {
            FileManager.validar(p);
        }
        exigirFotosMinimas(archivos);

        s.setIdCliente(cliente.getIdUsuario());
        s.setEstado(EstadoSolicitud.SOLICITUD_ABIERTA);
        List<Profesional> destinatarios = profesionalesANotificar(categoria, vivienda);

        List<String> copiados = new ArrayList<>();
        Connection c = TransaccionUtil.abrir();
        try {
            solicitudDAO.insertar(s, c);
            for (Path p : archivos) {
                String ruta = FileManager.guardar(p, CARPETA_ADJUNTOS);
                copiados.add(ruta);
                AdjuntoSolicitud a = new AdjuntoSolicitud();
                a.setIdSolicitud(s.getIdSolicitud());
                a.setRutaArchivo(ruta);
                a.setNombreOriginal(p.getFileName().toString());
                adjuntoDAO.insertar(a, c);
            }
            for (Profesional pro : destinatarios) {
                notificacionService.notificar(pro.getIdUsuario(), "Nueva avería en tu zona y categoría",
                    "Se ha publicado la avería \"" + s.getTitulo() + "\" (" + categoria.getNombreCategoria()
                        + ", urgencia " + TextosEnum.urgencia(s.getUrgencia()).toLowerCase() + ").", c);
            }
            TransaccionUtil.commit(c);
        } catch (RuntimeException e) {
            TransaccionUtil.rollback(c);
            borrarArchivos(copiados);
            throw e;
        } finally {
            TransaccionUtil.cerrar(c);
        }
        LOG.info("Solicitud publicada: id " + s.getIdSolicitud() + ", adjuntos " + archivos.size());
        return s;
    }

    // FA-01 del CU-05: si el asistente no responde devuelve null y la vista sigue en modo manual.
    // AsistenteService guarda la interacción en la auditoría de IA (RF-27).
    public TriajeResultadoDTO sugerirTriaje(String descripcion) {
        Rbac.exigirRol(RolUsuario.CLIENTE);
        Validador.exigirNoVacio("descripción", descripcion);
        try {
            return asistenteService.triarAveria(descripcion);
        } catch (AIServiceUnavailableException e) {
            LOG.info("Triaje no disponible: se continúa en modo manual");
            return null;
        }
    }

    // RF-27: el cliente dice si le sirvió la sugerencia de triaje.
    public void valorarSugerenciaTriaje(boolean aceptada) {
        asistenteService.registrarDecision(com.localrepair.enums.TipoOperacionIA.TRIAJE, aceptada);
    }

    public List<SolicitudAveria> misSolicitudes() {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        return solicitudDAO.listarPorCliente(cliente.getIdUsuario());
    }

    // El cliente dueño, un profesional que la ve en el marketplace o que ya presupuestó, o un administrador.
    public SolicitudAveria obtener(int idSolicitud) {
        Usuario u = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL, RolUsuario.ADMINISTRADOR);
        SolicitudAveria s = buscar(idSolicitud);
        comprobarAcceso(u, s);
        return s;
    }

    // Rutas de las fotos (JPG o PNG) de la avería, en el orden en que se subieron. Los PDF no se incluyen.
    // Pueden verlas el cliente dueño, un profesional acreditado en la categoría (o si la categoría no pide
    // licencia, como en RN-01) con la cuenta sin bloquear, y un administrador.
    // Si un archivo ya no está en disco se omite sin error.
    public List<String> fotosDe(int idSolicitud) {
        Usuario u = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL, RolUsuario.ADMINISTRADOR);
        SolicitudAveria s = buscar(idSolicitud);
        switch (u.getRol()) {
            case CLIENTE -> Rbac.exigirPropietario(u, s.getIdCliente());
            case PROFESIONAL -> exigirProfesionalParaFotos(u, s);
            case ADMINISTRADOR -> {
                // El administrador puede ver las fotos de cualquier solicitud (disputas).
            }
        }
        List<String> rutas = new ArrayList<>();
        for (AdjuntoSolicitud a : adjuntoDAO.listarPorSolicitud(idSolicitud)) {
            Path ruta = rutaSiExiste(a.getRutaArchivo());
            if (ruta != null && FileManager.esFoto(ruta)) {
                rutas.add(a.getRutaArchivo());
            }
        }
        return rutas;
    }

    private void exigirProfesionalParaFotos(Usuario u, SolicitudAveria s) {
        Profesional pro = profesionalDAO.buscarPorId(u.getIdUsuario())
            .orElseThrow(() -> new EntityNotFoundException("No se encontró tu perfil profesional."));
        if (pro.getEstadoCuenta() == EstadoCuenta.BLOQUEADO) {
            throw new AccountFrozenException(TextosEnum.avisoCuentaNoActiva(pro.getEstadoCuenta(),
                "no puedes ver las fotos de las averías"));
        }
        CategoriaServicio categoria = categoriaDAO.buscarPorId(s.getIdCategoria())
            .orElseThrow(() -> new EntityNotFoundException("La categoría de la avería ya no existe."));
        if (categoria.isRequiereLicencia()
            && !profesionalDAO.estaAcreditadoEnCategoria(pro.getIdUsuario(), categoria.getIdCategoria())) {
            LOG.warning("Acceso denegado: profesional id " + pro.getIdUsuario()
                + " sin acreditación pidió las fotos de la solicitud id " + s.getIdSolicitud());
            throw new AccessDeniedException("Necesitas la acreditación validada en esta categoría para ver las fotos.");
        }
    }

    // Devuelve la ruta si el archivo sigue en disco; si falta o la ruta no es válida, null.
    private Path rutaSiExiste(String ruta) {
        if (ruta == null || ruta.isBlank()) {
            return null;
        }
        try {
            Path base = Path.of(AppConfig.getUploadsDir()).toAbsolutePath().normalize();
            Path p = Path.of(ruta).toAbsolutePath().normalize();
            // Solo archivos dentro de la carpeta de subidas: evita rutas con ".." o absolutas a otro sitio.
            if (!p.startsWith(base)) {
                LOG.warning("Ruta de adjunto fuera de la carpeta de subidas");
                return null;
            }
            return Files.isRegularFile(p, java.nio.file.LinkOption.NOFOLLOW_LINKS) ? p : null;
        } catch (InvalidPathException e) {
            LOG.warning("Ruta de adjunto no válida en la base de datos");
            return null;
        }
    }

    // RF-13. Un profesional congelado o bloqueado no puede explorar el marketplace (RN-04).
    // Zona (RF-12): si el filtro no trae código postal se usan los 3 primeros dígitos del código postal
    // base del profesional. El radio en km no se calcula porque no hay coordenadas.
    // Cada fila indica si el profesional está acreditado en esa categoría (si no, la vista pone candado).
    public List<ResumenMarketplaceDTO> listarMarketplace(FiltroMarketplaceDTO filtro) {
        Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL);
        Profesional pro = profesionalDAO.buscarPorId(u.getIdUsuario())
            .orElseThrow(() -> new EntityNotFoundException("No se encontró tu perfil profesional."));
        if (pro.getEstadoCuenta() != EstadoCuenta.ACTIVO) {
            throw new AccountFrozenException(TextosEnum.avisoCuentaNoActiva(pro.getEstadoCuenta(),
                "no puedes explorar el marketplace"));
        }
        FiltroMarketplaceDTO f = filtro == null ? new FiltroMarketplaceDTO(null, null, null, null) : filtro;
        if (f.codigoPostal() == null || f.codigoPostal().isBlank()) {
            f = new FiltroMarketplaceDTO(f.idCategoria(), f.urgencia(), prefijoZona(pro.getCodigoPostalBase()),
                f.textoLibre());
        }
        return solicitudDAO.listarAbiertasParaProfesional(f, pro.getIdUsuario());
    }

    // Prefijo de 3 dígitos del código postal (provincia y zona). null si no hay código postal base.
    private static String prefijoZona(String codigoPostalBase) {
        if (codigoPostalBase == null || codigoPostalBase.isBlank()) {
            return null;
        }
        String cp = codigoPostalBase.trim();
        return cp.length() > LONGITUD_PREFIJO_ZONA ? cp.substring(0, LONGITUD_PREFIJO_ZONA) : cp;
    }

    // RF-09: obras terminadas de una vivienda del cliente.
    public List<HistorialViviendaDTO> libroTecnico(int idVivienda) {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        Vivienda v = viviendaDAO.buscarPorId(idVivienda)
            .orElseThrow(() -> new EntityNotFoundException("La vivienda ya no está disponible."));
        Rbac.exigirPropietario(cliente, v.getIdCliente());
        return solicitudDAO.historialPorVivienda(idVivienda);
    }

    private void validarDatos(SolicitudAveria s) {
        if (s == null) {
            throw new ValidationException("Faltan los datos de la solicitud.");
        }
        Validador.exigirTexto("título", s.getTitulo(), 150);
        Validador.exigirNoVacio("descripción", s.getDescripcion());
        if (s.getUrgencia() == null) {
            throw new ValidationException("El campo \"urgencia\" es obligatorio.", List.of("urgencia"));
        }
    }

    // Regla de Roberto (cambio sobre el v1): mínimo 2 fotos JPG o PNG. Los PDF se pueden adjuntar pero no suman.
    private void exigirFotosMinimas(List<Path> archivos) {
        long fotos = archivos.stream().filter(FileManager::esFoto).count();
        if (fotos < MIN_FOTOS) {
            throw new ValidationException("Sube al menos " + MIN_FOTOS + " fotos de la avería. "
                + "Solo cuentan JPG o PNG, no PDF.", List.of("fotos"));
        }
    }

    // Si la categoría no exige licencia, se avisa a todos los profesionales activos.
    // CU-05 paso 10: solo a los de la zona, con el mismo criterio que el marketplace.
    private List<Profesional> profesionalesANotificar(CategoriaServicio categoria, Vivienda vivienda) {
        List<Profesional> candidatos = categoria.isRequiereLicencia()
            ? profesionalDAO.listarActivosAcreditadosEnCategoria(categoria.getIdCategoria())
            : profesionalDAO.listar(EstadoCuenta.ACTIVO);
        List<Profesional> enZona = new ArrayList<>();
        for (Profesional pro : candidatos) {
            if (estaEnZona(pro, vivienda)) {
                enZona.add(pro);
            }
        }
        return enZona;
    }

    // Igual que el filtro del marketplace: el código postal de la vivienda empieza por el prefijo de zona
    // del profesional. Sin código postal base no se filtra. También la usa PresupuestoService (CU-14).
    static boolean estaEnZona(Profesional pro, Vivienda vivienda) {
        String prefijo = prefijoZona(pro.getCodigoPostalBase());
        if (prefijo == null) {
            return true;
        }
        return vivienda.getCodigoPostal() != null && vivienda.getCodigoPostal().trim().startsWith(prefijo);
    }

    // CU-14: la vista la usa para desactivar "Ofertar" si la avería cae fuera de la zona del profesional.
    public boolean estaEnMiZona(int idSolicitud) {
        Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL);
        Profesional pro = profesionalDAO.buscarPorId(u.getIdUsuario())
            .orElseThrow(() -> new EntityNotFoundException("No se encontró tu perfil profesional."));
        SolicitudAveria s = buscar(idSolicitud);
        Vivienda vivienda = viviendaDAO.buscarPorId(s.getIdVivienda())
            .orElseThrow(() -> new EntityNotFoundException("La vivienda de la avería ya no está disponible."));
        return estaEnZona(pro, vivienda);
    }

    private SolicitudAveria buscar(int idSolicitud) {
        return solicitudDAO.buscarPorId(idSolicitud)
            .orElseThrow(() -> new EntityNotFoundException("La solicitud ya no está disponible."));
    }

    private void comprobarAcceso(Usuario u, SolicitudAveria s) {
        switch (u.getRol()) {
            case CLIENTE -> Rbac.exigirPropietario(u, s.getIdCliente());
            case PROFESIONAL -> {
                boolean enMarketplace = s.getEstado() == EstadoSolicitud.SOLICITUD_ABIERTA
                    || s.getEstado() == EstadoSolicitud.PRESUPUESTADA;
                boolean haPresupuestado = presupuestoDAO.listarPorSolicitud(s.getIdSolicitud()).stream()
                    .anyMatch(p -> p.getIdProfesional() == u.getIdUsuario());
                if (!enMarketplace && !haPresupuestado) {
                    throw new AccessDeniedException("No tienes acceso a esta solicitud.");
                }
            }
            case ADMINISTRADOR -> {
                // El administrador puede consultar cualquier solicitud (disputas, auditoría).
            }
        }
    }

    // Si la transacción falla, no deben quedar archivos huérfanos en uploads/.
    private void borrarArchivos(List<String> rutas) {
        for (String ruta : rutas) {
            try {
                Files.deleteIfExists(Path.of(ruta));
            } catch (IOException e) {
                LOG.log(Level.WARNING, "No se pudo borrar un adjunto tras deshacer la solicitud");
            }
        }
    }
}
