package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.localrepair.dto.FiltroMarketplaceDTO;
import com.localrepair.dto.HistorialViviendaDTO;
import com.localrepair.dto.PresupuestoConProfesionalDTO;
import com.localrepair.dto.ResumenMarketplaceDTO;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.NivelUrgencia;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.AdjuntoSolicitud;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Cliente;
import com.localrepair.models.Notificacion;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.Profesional;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Vivienda;
import com.localrepair.repository.AdjuntoDAO;
import com.localrepair.repository.CategoriaDAO;
import com.localrepair.repository.NotificacionDAO;
import com.localrepair.repository.PresupuestoDAO;
import com.localrepair.repository.ProfesionalDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.ViviendaDAO;
import com.localrepair.security.SessionManager;
import com.localrepair.services.ai.AsistenteIAManual;

// CU-05 con la regla de fotos: descripción obligatoria y mínimo 2 fotos JPG o PNG (el PDF no cuenta).
class SolicitudServiceTest {

    private static final int ID_CLIENTE = 10;
    private static final int ID_VIVIENDA = 7;
    private static final int ID_CATEGORIA = 3;

    private static final byte[] FIRMA_PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0};
    private static final byte[] FIRMA_JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0};
    private static final byte[] FIRMA_PDF = {'%', 'P', 'D', 'F', '-', '1', '.', '4'};

    @TempDir
    Path carpeta;

    private ConexionFalsa conexion;
    private Vivienda vivienda;
    private CategoriaServicio categoria;
    private SolicitudDAOFake solicitudDAO;
    private AdjuntoDAOFake adjuntoDAO;
    private SolicitudService service;
    private boolean sinViviendas;

    @BeforeEach
    void preparar() {
        conexion = new ConexionFalsa();
        conexion.instalar();

        Cliente cliente = new Cliente();
        cliente.setIdUsuario(ID_CLIENTE);
        cliente.setRol(RolUsuario.CLIENTE);
        cliente.setActivo(true);
        SessionManager.getInstance().iniciarSesion(cliente);

        vivienda = new Vivienda();
        vivienda.setIdVivienda(ID_VIVIENDA);
        vivienda.setIdCliente(ID_CLIENTE);
        vivienda.setAlias("Casa");

        categoria = new CategoriaServicio();
        categoria.setIdCategoria(ID_CATEGORIA);
        categoria.setNombreCategoria("Fontanería");
        categoria.setPorcentajeComision(new BigDecimal("10.00"));
        categoria.setRequiereLicencia(true);

        solicitudDAO = new SolicitudDAOFake();
        adjuntoDAO = new AdjuntoDAOFake();
        service = new SolicitudService(solicitudDAO, new ViviendaDAOFake(), new CategoriaDAOFake(), adjuntoDAO,
            new ProfesionalDAOFake(), new PresupuestoDAOFake(), new NotificacionService(new NotificacionDAOFake()),
            new AsistenteIAManual());
    }

    @AfterEach
    void limpiar() throws IOException {
        SessionManager.getInstance().cerrarSesion();
        ConexionFalsa.restaurar();
        // Borra las copias que FileManager deja en uploads/ al publicar.
        for (AdjuntoSolicitud a : adjuntoDAO.insertados) {
            Files.deleteIfExists(Path.of(a.getRutaArchivo()));
        }
    }

    @Test
    void sinFotosNoSePublica() {
        ValidationException e = assertThrows(ValidationException.class,
            () -> service.registrarSolicitud(solicitudValida(), List.of()));
        assertTrue(e.getMessage().contains("al menos 2 fotos"));
        assertTrue(e.getCampos().contains("fotos"));
        assertTrue(solicitudDAO.insertadas.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void adjuntosNulosCuentanComoCeroFotos() {
        assertThrows(ValidationException.class, () -> service.registrarSolicitud(solicitudValida(), null));
        assertTrue(solicitudDAO.insertadas.isEmpty());
    }

    @Test
    void unaFotoNoBasta() throws IOException {
        List<Path> adjuntos = List.of(archivo("uno.png", FIRMA_PNG));

        assertThrows(ValidationException.class, () -> service.registrarSolicitud(solicitudValida(), adjuntos));
        assertTrue(solicitudDAO.insertadas.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void dosFotosValidasPublicanLaSolicitud() throws IOException {
        List<Path> adjuntos = List.of(archivo("uno.png", FIRMA_PNG), archivo("dos.jpg", FIRMA_JPG));

        SolicitudAveria s = service.registrarSolicitud(solicitudValida(), adjuntos);

        assertEquals(EstadoSolicitud.SOLICITUD_ABIERTA, s.getEstado());
        assertEquals(ID_CLIENTE, s.getIdCliente());
        assertEquals(1, solicitudDAO.insertadas.size());
        assertEquals(2, adjuntoDAO.insertados.size());
        assertEquals(1, conexion.commits);
        assertTrue(conexion.cerrada);
    }

    @Test
    void unPdfNoCuentaComoFoto() throws IOException {
        List<Path> adjuntos = List.of(archivo("uno.png", FIRMA_PNG), archivo("informe.pdf", FIRMA_PDF));

        ValidationException e = assertThrows(ValidationException.class,
            () -> service.registrarSolicitud(solicitudValida(), adjuntos));
        assertTrue(e.getMessage().contains("no PDF"));
        assertTrue(solicitudDAO.insertadas.isEmpty());
    }

    @Test
    void dosFotosMasUnPdfSePublica() throws IOException {
        List<Path> adjuntos = List.of(archivo("uno.png", FIRMA_PNG), archivo("dos.jpeg", FIRMA_JPG),
            archivo("informe.pdf", FIRMA_PDF));

        service.registrarSolicitud(solicitudValida(), adjuntos);

        assertEquals(3, adjuntoDAO.insertados.size());
    }

    @Test
    void descripcionVaciaNoSePublica() throws IOException {
        SolicitudAveria s = solicitudValida();
        s.setDescripcion("   ");
        List<Path> adjuntos = List.of(archivo("uno.png", FIRMA_PNG), archivo("dos.png", FIRMA_PNG));

        assertThrows(ValidationException.class, () -> service.registrarSolicitud(s, adjuntos));
        assertTrue(solicitudDAO.insertadas.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    // Adjuntos: formato, firma y tamaño (RF-32, sección 1.8) ----------------------

    @Test
    void extensionNoPermitidaSeRechaza() throws IOException {
        List<Path> adjuntos = List.of(archivo("uno.png", FIRMA_PNG), archivo("dos.png", FIRMA_PNG),
            archivo("virus.exe", new byte[] {'M', 'Z', 0, 0}));

        ValidationException e = assertThrows(ValidationException.class,
            () -> service.registrarSolicitud(solicitudValida(), adjuntos));
        assertTrue(e.getMessage().contains("Formato no permitido"));
        assertEquals(0, conexion.abiertas);
        assertTrue(adjuntoDAO.insertados.isEmpty());
    }

    @Test
    void extensionFalsaConContenidoDistintoSeRechaza() throws IOException {
        // Un ejecutable renombrado a .png, y un PDF renombrado a .jpg.
        List<Path> exeComoPng = List.of(archivo("uno.png", FIRMA_PNG),
            archivo("foto.png", new byte[] {'M', 'Z', (byte) 0x90, 0, 3, 0, 0, 0}));
        List<Path> pdfComoJpg = List.of(archivo("dos.png", FIRMA_PNG), archivo("foto.jpg", FIRMA_PDF));

        assertThrows(ValidationException.class, () -> service.registrarSolicitud(solicitudValida(), exeComoPng));
        assertThrows(ValidationException.class, () -> service.registrarSolicitud(solicitudValida(), pdfComoJpg));
        assertTrue(solicitudDAO.insertadas.isEmpty());
    }

    @Test
    void dobleExtensionYArchivoSinExtensionOVacio() throws IOException {
        List<Path> doble = List.of(archivo("uno.png", FIRMA_PNG), archivo("foto.png.exe", FIRMA_PNG));
        List<Path> sinExtension = List.of(archivo("uno.png", FIRMA_PNG), archivo("foto", FIRMA_PNG));
        List<Path> vacio = List.of(archivo("uno.png", FIRMA_PNG), archivo("vacia.png", new byte[0]));

        assertThrows(ValidationException.class, () -> service.registrarSolicitud(solicitudValida(), doble));
        assertThrows(ValidationException.class, () -> service.registrarSolicitud(solicitudValida(), sinExtension));
        assertThrows(ValidationException.class, () -> service.registrarSolicitud(solicitudValida(), vacio));
    }

    @Test
    void extensionEnMayusculasSeAcepta() throws IOException {
        List<Path> adjuntos = List.of(archivo("UNO.PNG", FIRMA_PNG), archivo("DOS.JPG", FIRMA_JPG));

        service.registrarSolicitud(solicitudValida(), adjuntos);

        assertEquals(2, adjuntoDAO.insertados.size());
    }

    @Test
    void archivoInexistenteOCarpetaSeRechaza() throws IOException {
        List<Path> noExiste = List.of(archivo("uno.png", FIRMA_PNG), carpeta.resolve("no-existe.png"));
        List<Path> esCarpeta = List.of(archivo("uno.png", FIRMA_PNG),
            Files.createDirectory(carpeta.resolve("carpeta.png")));

        assertThrows(ValidationException.class, () -> service.registrarSolicitud(solicitudValida(), noExiste));
        assertThrows(ValidationException.class, () -> service.registrarSolicitud(solicitudValida(), esCarpeta));
    }

    @Test
    void archivoDeDiezMegasJustosSeAcepta() throws IOException {
        List<Path> adjuntos = List.of(archivoDeTamano("grande.png", FIRMA_PNG, 10L * 1024 * 1024),
            archivo("dos.jpg", FIRMA_JPG));

        service.registrarSolicitud(solicitudValida(), adjuntos);

        assertEquals(2, adjuntoDAO.insertados.size());
    }

    @Test
    void archivoDeDiezMegasMasUnByteSeRechaza() throws IOException {
        List<Path> adjuntos = List.of(archivoDeTamano("grande.png", FIRMA_PNG, 10L * 1024 * 1024 + 1),
            archivo("dos.jpg", FIRMA_JPG), archivo("tres.jpg", FIRMA_JPG));

        assertThrows(com.localrepair.exceptions.InvalidValueRangeException.class,
            () -> service.registrarSolicitud(solicitudValida(), adjuntos));
        assertTrue(solicitudDAO.insertadas.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    // Datos, viviendas y permisos ------------------------------------------------

    @Test
    void sinViviendasNoSePuedePublicar() throws IOException {
        sinViviendas = true;
        List<Path> adjuntos = List.of(archivo("uno.png", FIRMA_PNG), archivo("dos.png", FIRMA_PNG));

        ValidationException e = assertThrows(ValidationException.class,
            () -> service.registrarSolicitud(solicitudValida(), adjuntos));
        assertTrue(e.getMessage().contains("vivienda"));
    }

    @Test
    void viviendaDeOtroClienteSeDeniega() throws IOException {
        vivienda.setIdCliente(99);
        List<Path> adjuntos = List.of(archivo("uno.png", FIRMA_PNG), archivo("dos.png", FIRMA_PNG));

        assertThrows(com.localrepair.exceptions.AccessDeniedException.class,
            () -> service.registrarSolicitud(solicitudValida(), adjuntos));
        assertTrue(solicitudDAO.insertadas.isEmpty());
    }

    @Test
    void viviendaOCategoriaInexistentes() throws IOException {
        List<Path> adjuntos = List.of(archivo("uno.png", FIRMA_PNG), archivo("dos.png", FIRMA_PNG));
        SolicitudAveria sinVivienda = solicitudValida();
        sinVivienda.setIdVivienda(999);
        SolicitudAveria sinCategoria = solicitudValida();
        sinCategoria.setIdCategoria(999);

        assertThrows(com.localrepair.exceptions.EntityNotFoundException.class,
            () -> service.registrarSolicitud(sinVivienda, adjuntos));
        assertThrows(com.localrepair.exceptions.EntityNotFoundException.class,
            () -> service.registrarSolicitud(sinCategoria, adjuntos));
    }

    @Test
    void tituloVacioLargoUrgenciaNulaOSolicitudNula() throws IOException {
        List<Path> adjuntos = List.of(archivo("uno.png", FIRMA_PNG), archivo("dos.png", FIRMA_PNG));
        SolicitudAveria sinTitulo = solicitudValida();
        sinTitulo.setTitulo("");
        SolicitudAveria tituloLargo = solicitudValida();
        tituloLargo.setTitulo("T".repeat(151));
        SolicitudAveria sinUrgencia = solicitudValida();
        sinUrgencia.setUrgencia(null);
        SolicitudAveria sinDescripcion = solicitudValida();
        sinDescripcion.setDescripcion(null);

        assertThrows(ValidationException.class, () -> service.registrarSolicitud(sinTitulo, adjuntos));
        assertThrows(ValidationException.class, () -> service.registrarSolicitud(tituloLargo, adjuntos));
        assertThrows(ValidationException.class, () -> service.registrarSolicitud(sinUrgencia, adjuntos));
        assertThrows(ValidationException.class, () -> service.registrarSolicitud(sinDescripcion, adjuntos));
        assertThrows(ValidationException.class, () -> service.registrarSolicitud(null, adjuntos));
        assertTrue(solicitudDAO.insertadas.isEmpty());
        assertEquals(0, conexion.abiertas);
    }

    @Test
    void unProfesionalNoPublicaAverias() {
        Profesional p = new Profesional();
        p.setIdUsuario(20);
        p.setRol(RolUsuario.PROFESIONAL);
        SessionManager.getInstance().iniciarSesion(p);

        assertThrows(com.localrepair.exceptions.AccessDeniedException.class,
            () -> service.registrarSolicitud(solicitudValida(), List.of()));
    }

    @Test
    void consultarUnaSolicitudInexistente() {
        assertThrows(com.localrepair.exceptions.EntityNotFoundException.class, () -> service.obtener(12345));
        assertThrows(com.localrepair.exceptions.EntityNotFoundException.class, () -> service.libroTecnico(12345));
    }

    private Path archivoDeTamano(String nombre, byte[] cabecera, long bytes) throws IOException {
        Path p = carpeta.resolve(nombre);
        try (java.io.RandomAccessFile f = new java.io.RandomAccessFile(p.toFile(), "rw")) {
            f.write(cabecera);
            f.setLength(bytes);
        }
        return p;
    }

    private SolicitudAveria solicitudValida() {
        SolicitudAveria s = new SolicitudAveria();
        s.setIdVivienda(ID_VIVIENDA);
        s.setIdCategoria(ID_CATEGORIA);
        s.setTitulo("Fuga en el baño");
        s.setDescripcion("Gotea el latiguillo del lavabo desde ayer.");
        s.setUrgencia(NivelUrgencia.NORMAL);
        return s;
    }

    private Path archivo(String nombre, byte[] contenido) throws IOException {
        return Files.write(carpeta.resolve(nombre), contenido);
    }

    // DAOs falsos en memoria -------------------------------------------------

    private class ViviendaDAOFake implements ViviendaDAO {
        public int insertar(Vivienda v) { return 0; }
        public boolean actualizar(Vivienda v) { return true; }
        public boolean eliminar(int id) { return true; }
        public Optional<Vivienda> buscarPorId(int id) {
            return id == ID_VIVIENDA ? Optional.of(vivienda) : Optional.empty();
        }
        public List<Vivienda> listarPorCliente(int id) {
            return id == ID_CLIENTE && !sinViviendas ? List.of(vivienda) : List.of();
        }
    }

    private class CategoriaDAOFake implements CategoriaDAO {
        public Optional<CategoriaServicio> buscarPorId(int id) {
            return id == ID_CATEGORIA ? Optional.of(categoria) : Optional.empty();
        }
        public int insertar(CategoriaServicio c) { return 0; }
        public boolean actualizar(CategoriaServicio c) { return true; }
        public boolean eliminarSinAcreditaciones(int id) { return true; }
        public Optional<CategoriaServicio> buscarPorNombre(String nombre) { return Optional.empty(); }
        public List<CategoriaServicio> listar() { return List.of(categoria); }
    }

    private static class AdjuntoDAOFake implements AdjuntoDAO {
        final List<AdjuntoSolicitud> insertados = new ArrayList<>();

        public int insertar(AdjuntoSolicitud a) { return insertar(a, null); }
        public int insertar(AdjuntoSolicitud a, Connection c) { insertados.add(a); return insertados.size(); }
        public List<AdjuntoSolicitud> listarPorSolicitud(int id) { return List.of(); }
    }

    private static class SolicitudDAOFake implements SolicitudDAO {
        final List<SolicitudAveria> insertadas = new ArrayList<>();

        public int insertar(SolicitudAveria s, Connection c) {
            insertadas.add(s);
            s.setIdSolicitud(insertadas.size());
            return s.getIdSolicitud();
        }
        public int insertar(SolicitudAveria s) { return insertar(s, null); }
        public Optional<SolicitudAveria> buscarPorId(int id) { return Optional.empty(); }
        public Optional<SolicitudAveria> buscarPorIdParaActualizar(int id, Connection c) { return Optional.empty(); }
        public boolean actualizarEstado(int id, EstadoSolicitud e, Connection c) { return true; }
        public List<SolicitudAveria> listarPorEstado(EstadoSolicitud e) { return List.of(); }
        public List<SolicitudAveria> listarPorCliente(int id) { return List.of(); }
        public List<ResumenMarketplaceDTO> listarAbiertasParaProfesional(FiltroMarketplaceDTO f) { return List.of(); }
        public List<ResumenMarketplaceDTO> listarAbiertasParaProfesional(FiltroMarketplaceDTO f, int id) { return List.of(); }
        public List<SolicitudAveria> listarPresupuestadasSinPresupuestoVigente() { return List.of(); }
        public List<SolicitudAveria> listarFinalizadasAntesDe(LocalDateTime limite) { return List.of(); }
        public List<SolicitudAveria> listarPorEstadoYProfesional(int id, List<EstadoSolicitud> e) { return List.of(); }
        public List<com.localrepair.dto.TrabajoProfesionalDTO> listarTrabajosDeProfesionales(List<Integer> ids) { return List.of(); }
        public boolean actualizarEstado(int id, EstadoSolicitud e) { return true; }
        public List<HistorialViviendaDTO> historialPorVivienda(int id) { return List.of(); }
    }

    private static class ProfesionalDAOFake implements ProfesionalDAO {
        public Optional<Profesional> buscarPorId(int id) { return Optional.empty(); }
        public boolean estaAcreditadoEnCategoria(int idProfesional, int idCategoria) { return false; }
        public void insertar(Profesional p) { }
        public void insertar(Profesional p, Connection c) { }
        public boolean actualizar(Profesional p) { return true; }
        public List<Profesional> listar(EstadoCuenta e) { return List.of(); }
        public List<Profesional> listarActivosAcreditadosEnCategoria(int idCategoria) { return List.of(); }
        public boolean actualizarEstadoCuenta(int id, EstadoCuenta e) { return true; }
        public boolean actualizarEstadoCuenta(int id, EstadoCuenta e, Connection c) { return true; }
        public int congelarSiActiva(int id, Connection c) { return 0; }
        public boolean decrementarCancelaciones(int id, Connection c) { return true; }
        public boolean incrementarCancelaciones(int id) { return true; }
        public boolean incrementarCancelaciones(int id, Connection c) { return true; }
        public boolean reiniciarCancelaciones(int id) { return true; }
        public boolean reiniciarCancelaciones(int id, Connection c) { return true; }
        public boolean actualizarPuntuacionMedia(int id, BigDecimal p) { return true; }
        public boolean actualizarPuntuacionMedia(int id, BigDecimal p, Connection c) { return true; }
    }

    private static class PresupuestoDAOFake implements PresupuestoDAO {
        public int insertar(Presupuesto p, Connection c) { return 0; }
        public boolean existeActivoDeProfesional(int idSolicitud, int idProfesional, Connection c) { return false; }
        public int insertar(Presupuesto p) { return 0; }
        public Optional<Presupuesto> buscarPorId(int id) { return Optional.empty(); }
        public Optional<Presupuesto> buscarPorIdParaActualizar(int id, Connection c) { return Optional.empty(); }
        public List<Presupuesto> listarPorSolicitud(int id) { return List.of(); }
        public List<PresupuestoConProfesionalDTO> listarPorSolicitudConProfesional(int id) { return List.of(); }
        public boolean existeActivoDeProfesional(int idSolicitud, int idProfesional) { return false; }
        public int contarVigentesPorSolicitud(int id, Connection c) { return 0; }
        public List<Presupuesto> listarPorProfesional(int id) { return List.of(); }
        public Optional<Presupuesto> buscarAceptadoPorSolicitud(int id) { return Optional.empty(); }
        public Optional<Presupuesto> buscarAceptadoPorSolicitud(int id, Connection c) { return Optional.empty(); }
        public boolean actualizarEstado(int id, EstadoPresupuesto e) { return true; }
        public boolean actualizarEstado(int id, EstadoPresupuesto e, Connection c) { return true; }
        public int rechazarOtros(int idSolicitud, int idAceptado, Connection c) { return 0; }
        public int marcarCaducados() { return 0; }
    }

    private static class NotificacionDAOFake implements NotificacionDAO {
        public int insertar(Notificacion n) { return 1; }
        public int insertar(Notificacion n, Connection c) { return 1; }
        public List<Notificacion> listarPorUsuario(int id) { return List.of(); }
        public int contarNoLeidas(int id) { return 0; }
        public boolean marcarLeida(int id) { return true; }
        public int marcarTodasLeidas(int id) { return 0; }
    }
}
