package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.localrepair.config.AppConfig;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.AccountFrozenException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.models.AdjuntoSolicitud;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Profesional;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.security.SessionManager;
import com.localrepair.services.ai.AsistenteIAManual;

// Fotos de la avería: el cliente dueño, un profesional acreditado sin cuenta bloqueada o un administrador.
// Los archivos que ya no están en disco se omiten sin error.
class FotosSolicitudTest {

    private static final int ID_CLIENTE = 10;
    private static final int ID_PRO = 20;
    private static final int ID_SOLICITUD = 5;
    private static final int ID_CATEGORIA = 3;

    // Las fotos solo se aceptan dentro de la carpeta de subidas, así que la prueba crea ahí su carpeta.
    private Path carpeta;

    private Profesional pro;
    private CategoriaServicio categoria;
    private DaosFalsos.Profesionales profesionalDAO;
    private DaosFalsos.Adjuntos adjuntoDAO;
    private SolicitudService service;
    private String fotoJpg;
    private String fotoPng;

    @BeforeEach
    void preparar() throws IOException {
        DaosFalsos.Solicitudes solicitudDAO = new DaosFalsos.Solicitudes();
        SolicitudAveria s = new SolicitudAveria();
        s.setIdSolicitud(ID_SOLICITUD);
        s.setIdCliente(ID_CLIENTE);
        s.setIdCategoria(ID_CATEGORIA);
        s.setEstado(EstadoSolicitud.SOLICITUD_ABIERTA);
        solicitudDAO.poner(s);

        DaosFalsos.Categorias categoriaDAO = new DaosFalsos.Categorias();
        categoria = new CategoriaServicio();
        categoria.setIdCategoria(ID_CATEGORIA);
        categoria.setRequiereLicencia(true);
        categoriaDAO.poner(categoria);

        profesionalDAO = new DaosFalsos.Profesionales();
        pro = new Profesional();
        pro.setIdUsuario(ID_PRO);
        pro.setEstadoCuenta(EstadoCuenta.ACTIVO);
        profesionalDAO.poner(pro);

        carpeta = Files.createDirectories(Path.of(AppConfig.getUploadsDir(), "prueba-fotos-" + UUID.randomUUID()));
        fotoJpg = Files.write(carpeta.resolve("a.jpg"), new byte[] {1}).toString();
        fotoPng = Files.write(carpeta.resolve("b.png"), new byte[] {1}).toString();
        String pdf = Files.write(carpeta.resolve("c.pdf"), new byte[] {1}).toString();
        adjuntoDAO = new DaosFalsos.Adjuntos();
        adjunto(fotoJpg);
        adjunto(pdf);
        adjunto(carpeta.resolve("borrada.jpg").toString());
        adjunto(fotoPng);

        service = new SolicitudService(solicitudDAO, null, categoriaDAO, adjuntoDAO, profesionalDAO, null,
            new NotificacionService(new DaosFalsos.Notificaciones()), new AsistenteIAManual());
    }

    @AfterEach
    void limpiar() throws IOException {
        try (Stream<Path> archivos = Files.walk(carpeta)) {
            for (Path p : archivos.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(p);
            }
        }
        SessionManager.getInstance().cerrarSesion();
    }

    @Test
    void elClienteDuenoVeSoloLasFotosQueExisten() {
        sesion(ID_CLIENTE, RolUsuario.CLIENTE);

        assertEquals(List.of(fotoJpg, fotoPng), service.fotosDe(ID_SOLICITUD));
    }

    @Test
    void otroClienteNoLasVe() {
        sesion(11, RolUsuario.CLIENTE);

        assertThrows(AccessDeniedException.class, () -> service.fotosDe(ID_SOLICITUD));
    }

    @Test
    void elProfesionalAcreditadoLasVe() {
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        assertEquals(2, service.fotosDe(ID_SOLICITUD).size());
    }

    @Test
    void elProfesionalCongeladoTambienLasVe() {
        pro.setEstadoCuenta(EstadoCuenta.CONGELADO_REVISION);
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        assertEquals(2, service.fotosDe(ID_SOLICITUD).size());
    }

    @Test
    void elProfesionalSinAcreditacionNoLasVe() {
        profesionalDAO.acreditado = false;
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        assertThrows(AccessDeniedException.class, () -> service.fotosDe(ID_SOLICITUD));
    }

    @Test
    void siLaCategoriaNoPideLicenciaNoHaceFaltaAcreditacion() {
        profesionalDAO.acreditado = false;
        categoria.setRequiereLicencia(false);
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        assertEquals(2, service.fotosDe(ID_SOLICITUD).size());
    }

    @Test
    void elProfesionalBloqueadoNoLasVe() {
        pro.setEstadoCuenta(EstadoCuenta.BLOQUEADO);
        sesion(ID_PRO, RolUsuario.PROFESIONAL);

        AccountFrozenException e = assertThrows(AccountFrozenException.class, () -> service.fotosDe(ID_SOLICITUD));
        assertTrue(e.getMessage().contains("bloqueada"));
    }

    @Test
    void elAdministradorLasVe() {
        sesion(1, RolUsuario.ADMINISTRADOR);

        assertEquals(2, service.fotosDe(ID_SOLICITUD).size());
    }

    @Test
    void sinArchivosEnDiscoDevuelveListaVacia() throws IOException {
        Files.delete(Path.of(fotoJpg));
        Files.delete(Path.of(fotoPng));
        sesion(ID_CLIENTE, RolUsuario.CLIENTE);

        assertTrue(service.fotosDe(ID_SOLICITUD).isEmpty());
    }

    @Test
    void unaSolicitudQueNoExisteDaEntityNotFound() {
        sesion(ID_CLIENTE, RolUsuario.CLIENTE);

        assertThrows(EntityNotFoundException.class, () -> service.fotosDe(99));
    }

    private void adjunto(String ruta) {
        AdjuntoSolicitud a = new AdjuntoSolicitud();
        a.setIdSolicitud(ID_SOLICITUD);
        a.setRutaArchivo(ruta);
        adjuntoDAO.insertar(a);
    }

    private void sesion(int id, RolUsuario rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setRol(rol);
        u.setActivo(true);
        SessionManager.getInstance().iniciarSesion(u);
    }
}
