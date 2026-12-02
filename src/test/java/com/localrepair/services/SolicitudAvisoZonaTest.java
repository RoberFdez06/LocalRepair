package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.NivelUrgencia;
import com.localrepair.enums.RolUsuario;
import com.localrepair.models.AdjuntoSolicitud;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Cliente;
import com.localrepair.models.Notificacion;
import com.localrepair.models.Profesional;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Vivienda;
import com.localrepair.security.SessionManager;
import com.localrepair.services.ai.AsistenteIAManual;

// CU-05 paso 10: el aviso de avería nueva solo llega a los técnicos de la zona, igual que el marketplace
// (los 3 primeros dígitos del código postal base). Sin código postal base no se filtra.
class SolicitudAvisoZonaTest {

    private static final int ID_CLIENTE = 10;
    private static final int ID_VIVIENDA = 7;
    private static final int ID_CATEGORIA = 3;
    private static final byte[] FIRMA_PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0};

    @TempDir
    Path carpeta;

    private DaosFalsos.Solicitudes solicitudDAO;
    private DaosFalsos.Profesionales profesionalDAO;
    private DaosFalsos.Notificaciones notificacionDAO;
    private DaosFalsos.Adjuntos adjuntoDAO;
    private CategoriaServicio categoria;
    private SolicitudService service;

    @BeforeEach
    void preparar() {
        new ConexionFalsa().instalar();

        Cliente cliente = new Cliente();
        cliente.setIdUsuario(ID_CLIENTE);
        cliente.setRol(RolUsuario.CLIENTE);
        cliente.setActivo(true);
        SessionManager.getInstance().iniciarSesion(cliente);

        Vivienda vivienda = new Vivienda();
        vivienda.setIdVivienda(ID_VIVIENDA);
        vivienda.setIdCliente(ID_CLIENTE);
        vivienda.setAlias("Casa");
        vivienda.setCodigoPostal("41749");
        DaosFalsos.Viviendas viviendaDAO = new DaosFalsos.Viviendas();
        viviendaDAO.poner(vivienda);

        categoria = new CategoriaServicio();
        categoria.setIdCategoria(ID_CATEGORIA);
        categoria.setNombreCategoria("Fontanería");
        categoria.setPorcentajeComision(new BigDecimal("10.00"));
        categoria.setRequiereLicencia(true);
        DaosFalsos.Categorias categoriaDAO = new DaosFalsos.Categorias();
        categoriaDAO.poner(categoria);

        profesionalDAO = new DaosFalsos.Profesionales();
        notificacionDAO = new DaosFalsos.Notificaciones();
        adjuntoDAO = new DaosFalsos.Adjuntos();
        solicitudDAO = new DaosFalsos.Solicitudes();
        service = new SolicitudService(solicitudDAO, viviendaDAO, categoriaDAO, adjuntoDAO,
            profesionalDAO, new DaosFalsos.Presupuestos(), new NotificacionService(notificacionDAO),
            new AsistenteIAManual());
    }

    @AfterEach
    void limpiar() throws IOException {
        SessionManager.getInstance().cerrarSesion();
        ConexionFalsa.restaurar();
        // Borra las copias que FileManager deja en uploads/ al publicar.
        for (AdjuntoSolicitud a : adjuntoDAO.filas) {
            Files.deleteIfExists(Path.of(a.getRutaArchivo()));
        }
    }

    @Test
    void tecnicoDeLaZonaRecibeElAviso() throws IOException {
        profesionalDAO.acreditadosEnCategoria.add(profesional(20, "41740"));

        publicar();

        assertTrue(avisados().contains(20));
        assertEquals("Nueva avería en tu zona y categoría", notificacionDAO.enviadas.get(0).getTitulo());
    }

    @Test
    void tecnicoDeOtraZonaNoRecibeElAviso() throws IOException {
        profesionalDAO.acreditadosEnCategoria.add(profesional(21, "28001"));

        publicar();

        assertFalse(avisados().contains(21));
    }

    @Test
    void tecnicoSinCodigoPostalRecibeElAviso() throws IOException {
        profesionalDAO.acreditadosEnCategoria.add(profesional(22, null));
        profesionalDAO.acreditadosEnCategoria.add(profesional(23, "  "));

        publicar();

        assertTrue(avisados().contains(22));
        assertTrue(avisados().contains(23));
    }

    @Test
    void soloSeAvisaALosDeLaZonaEntreVarios() throws IOException {
        profesionalDAO.acreditadosEnCategoria.add(profesional(20, "41740"));
        profesionalDAO.acreditadosEnCategoria.add(profesional(21, "28001"));
        profesionalDAO.acreditadosEnCategoria.add(profesional(22, null));

        publicar();

        assertEquals(List.of(20, 22), avisados());
    }

    @Test
    void categoriaSinLicenciaTambienFiltraPorZona() throws IOException {
        categoria.setRequiereLicencia(false);
        profesionalDAO.poner(profesional(20, "41740"));
        profesionalDAO.poner(profesional(21, "28001"));

        publicar();

        assertEquals(List.of(20), avisados());
    }

    @Test
    void estaEnMiZonaDiceSiLaAveriaEstaEnLaZonaDelTecnico() {
        profesionalDAO.poner(profesional(30, "41740"));
        profesionalDAO.poner(profesional(31, "28001"));
        profesionalDAO.poner(profesional(32, null));
        SolicitudAveria s = new SolicitudAveria();
        s.setIdSolicitud(5);
        s.setIdVivienda(ID_VIVIENDA);
        solicitudDAO.poner(s);

        assertTrue(comoProfesional(30).estaEnMiZona(5));
        assertFalse(comoProfesional(31).estaEnMiZona(5));
        assertTrue(comoProfesional(32).estaEnMiZona(5));
    }

    @Test
    void estaEnZonaIgnoraEspaciosEnElCodigoPostalDeLaVivienda() {
        Vivienda v = new Vivienda();
        v.setCodigoPostal(" 41749 ");

        assertTrue(SolicitudService.estaEnZona(profesional(30, "41740"), v));
    }

    private SolicitudService comoProfesional(int id) {
        Profesional p = profesional(id, null);
        SessionManager.getInstance().iniciarSesion(p);
        return service;
    }

    private void publicar() throws IOException {
        SolicitudAveria s = new SolicitudAveria();
        s.setIdVivienda(ID_VIVIENDA);
        s.setIdCategoria(ID_CATEGORIA);
        s.setTitulo("Fuga en el baño");
        s.setDescripcion("Gotea el latiguillo del lavabo desde ayer.");
        s.setUrgencia(NivelUrgencia.NORMAL);
        List<Path> fotos = List.of(Files.write(carpeta.resolve("uno.png"), FIRMA_PNG),
            Files.write(carpeta.resolve("dos.png"), FIRMA_PNG));
        service.registrarSolicitud(s, fotos);
    }

    private List<Integer> avisados() {
        return notificacionDAO.enviadas.stream().map(Notificacion::getIdUsuario).sorted().toList();
    }

    private Profesional profesional(int id, String codigoPostal) {
        Profesional p = new Profesional();
        p.setIdUsuario(id);
        p.setRol(RolUsuario.PROFESIONAL);
        p.setEstadoCuenta(EstadoCuenta.ACTIVO);
        p.setCodigoPostalBase(codigoPostal);
        return p;
    }
}
