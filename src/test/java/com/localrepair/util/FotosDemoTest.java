package com.localrepair.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.models.AdjuntoSolicitud;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.repository.AdjuntoDAO;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FotosDemoTest {

    private static final String EMAIL = "demo@ejemplo.es";
    private static final FotosDemo.AveriaDemo GRIFO = new FotosDemo.AveriaDemo(EMAIL, "Fontanería",
        "Grifo que gotea", "El grifo gotea.");
    private static final FotosDemo.AveriaDemo LUZ = new FotosDemo.AveriaDemo(EMAIL, "Electricidad",
        "Salta el diferencial", "Salta al encender el horno.");

    @TempDir
    Path carpeta;

    private final List<SolicitudAveria> solicitudes = new ArrayList<>();
    private final Adjuntos adjuntos = new Adjuntos();
    private FotosDemo fotos;

    @BeforeEach
    void preparar() {
        fotos = new FotosDemo(email -> EMAIL.equals(email) ? solicitudes : List.of(), adjuntos, carpeta,
            this::copiar);
    }

    // Hace lo mismo que FileManager.guardar, pero en la carpeta temporal.
    private String copiar(Path origen) {
        FileManager.validar(origen);
        Path destino = carpeta.resolve(UUID.randomUUID() + ".png");
        try {
            Files.copy(origen, destino);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return destino.toString();
    }

    @Test
    void unaAveriaSinFotosRecibeDos() throws IOException {
        publicar(1, GRIFO);

        assertEquals(0, fotos.completar(List.of(GRIFO)));

        assertEquals(List.of("foto-ejemplo-1.png", "foto-ejemplo-2.png"), nombres(1));
        assertEquals(2, archivos());
        for (AdjuntoSolicitud a : adjuntos.filas) {
            assertNotNull(ImageIO.read(Path.of(a.getRutaArchivo()).toFile()));
        }
    }

    @Test
    void lanzarloDosVecesNoDuplicaNada() throws IOException {
        publicar(1, GRIFO);
        publicar(2, LUZ);

        fotos.completar(List.of(GRIFO, LUZ));
        fotos.completar(List.of(GRIFO, LUZ));

        assertEquals(4, adjuntos.filas.size());
        assertEquals(4, archivos());
    }

    @Test
    void completaLaAveriaQueSeQuedoConUnaFoto() throws IOException {
        publicar(1, GRIFO);
        adjuntos.fallarEnElInsert = 2;
        assertEquals(1, fotos.completar(List.of(GRIFO)));
        assertEquals(List.of("foto-ejemplo-1.png"), nombres(1));

        assertEquals(0, fotos.completar(List.of(GRIFO)));

        assertEquals(List.of("foto-ejemplo-1.png", "foto-ejemplo-2.png"), nombres(1));
        assertEquals(2, archivos());
    }

    @Test
    void siFallaElInsertNoQuedaElArchivoYLasDemasSiguen() throws IOException {
        publicar(1, GRIFO);
        publicar(2, LUZ);
        adjuntos.fallarEnElInsert = 1;

        assertEquals(1, fotos.completar(List.of(GRIFO, LUZ)));

        assertTrue(nombres(1).isEmpty());
        assertEquals(2, nombres(2).size());
        assertEquals(2, archivos());
    }

    @Test
    void siSeBorraUnArchivoSeVuelveADibujarEnLaMismaRuta() throws IOException {
        publicar(1, GRIFO);
        fotos.completar(List.of(GRIFO));
        Path borrado = Path.of(adjuntos.filas.get(0).getRutaArchivo());
        byte[] antes = Files.readAllBytes(borrado);
        Files.delete(borrado);

        assertEquals(0, fotos.completar(List.of(GRIFO)));

        assertEquals(2, adjuntos.filas.size());
        assertEquals(2, archivos());
        assertEquals(borrado.toString(), adjuntos.filas.get(0).getRutaArchivo());
        assertNotNull(ImageIO.read(borrado.toFile()));
        assertEquals(antes.length, Files.size(borrado));
    }

    @Test
    void siSeBorraLaCarpetaEnteraSeRehace() throws IOException {
        Path subcarpeta = carpeta.resolve("averias");
        Path ruta = subcarpeta.resolve("perdida.png");
        publicar(1, GRIFO);
        Files.createDirectories(subcarpeta);
        DibujoFotoDemo.guardarPng(ruta, GRIFO.categoria(), GRIFO.titulo(), 1);
        adjuntos.poner(1, ruta.toString(), "foto-ejemplo-1.png");
        Files.delete(ruta);
        Files.delete(subcarpeta);
        assertFalse(Files.exists(subcarpeta));

        assertEquals(0, fotos.completar(List.of(GRIFO)));

        assertTrue(Files.isRegularFile(ruta));
        assertNotNull(ImageIO.read(ruta.toFile()));
        assertEquals(2, adjuntos.filas.size());
    }

    @Test
    void siElArchivoMideCeroBytesSeVuelveADibujar() throws IOException {
        Path ruta = carpeta.resolve("vacia.png");
        publicar(1, GRIFO);
        Files.createFile(ruta);
        adjuntos.poner(1, ruta.toString(), "foto-ejemplo-1.png");

        assertEquals(0, fotos.completar(List.of(GRIFO)));

        assertTrue(Files.size(ruta) > 0);
        assertNotNull(ImageIO.read(ruta.toFile()));
        assertEquals(2, adjuntos.filas.size());
    }

    @Test
    void noEscribeFueraDeLaCarpetaDeFotos(@TempDir Path otra) {
        Path fuera = otra.resolve("fuera.png");
        publicar(1, GRIFO);
        adjuntos.poner(1, fuera.toString(), "foto-ejemplo-1.png");

        assertEquals(0, fotos.completar(List.of(GRIFO)));

        assertFalse(Files.exists(fuera));
    }

    @Test
    void noTocaUnaAveriaConArchivosDelUsuario() throws IOException {
        publicar(1, GRIFO);
        adjuntos.poner(1, carpeta.resolve("subida.jpg").toString(), "mi grifo.jpg");

        fotos.completar(List.of(GRIFO));

        assertEquals(List.of("mi grifo.jpg"), nombres(1));
        assertEquals(0, archivos());
    }

    @Test
    void noTocaAveriasConOtroTituloUOtraDescripcion() throws IOException {
        publicar(1, new FotosDemo.AveriaDemo(EMAIL, "Fontanería", GRIFO.titulo(), "Escrita a mano."));
        publicar(2, new FotosDemo.AveriaDemo(EMAIL, "Fontanería", "Otro título", GRIFO.descripcion()));

        fotos.completar(List.of(GRIFO));

        assertTrue(adjuntos.filas.isEmpty());
        assertEquals(0, archivos());
    }

    @Test
    void noTocaAveriasDeOtraCuenta() {
        publicar(1, GRIFO);

        fotos.completar(List.of(new FotosDemo.AveriaDemo("otra@ejemplo.es", GRIFO.categoria(), GRIFO.titulo(),
            GRIFO.descripcion())));

        assertTrue(adjuntos.filas.isEmpty());
    }

    @Test
    void laDemoTieneTreintaYCuatroAveriasDistintas() {
        // 3 abiertas de siempre, 23 trabajos antiguos y 8 de los 4 clientes nuevos.
        List<FotosDemo.AveriaDemo> averias = DatosDemo.averiasDemo();

        assertEquals(34, averias.size());
        assertEquals(34, averias.stream().map(a -> a.email() + a.titulo()).distinct().count());
    }

    private void publicar(int id, FotosDemo.AveriaDemo datos) {
        SolicitudAveria s = new SolicitudAveria();
        s.setIdSolicitud(id);
        s.setTitulo(datos.titulo());
        s.setDescripcion(datos.descripcion());
        solicitudes.add(s);
    }

    private List<String> nombres(int idSolicitud) {
        return adjuntos.listarPorSolicitud(idSolicitud).stream().map(AdjuntoSolicitud::getNombreOriginal).toList();
    }

    private long archivos() throws IOException {
        try (Stream<Path> contenido = Files.list(carpeta)) {
            return contenido.count();
        }
    }

    // Tabla de adjuntos en memoria. Puede fallar en el insert que se le pida.
    private static class Adjuntos implements AdjuntoDAO {
        final List<AdjuntoSolicitud> filas = new ArrayList<>();
        int fallarEnElInsert;
        private int inserts;

        void poner(int idSolicitud, String ruta, String nombre) {
            AdjuntoSolicitud a = new AdjuntoSolicitud();
            a.setIdSolicitud(idSolicitud);
            a.setRutaArchivo(ruta);
            a.setNombreOriginal(nombre);
            filas.add(a);
        }

        public int insertar(AdjuntoSolicitud a) {
            if (++inserts == fallarEnElInsert) {
                throw new LocalRepairException("Fallo de base de datos simulado.");
            }
            filas.add(a);
            return filas.size();
        }

        public int insertar(AdjuntoSolicitud a, Connection conn) {
            return insertar(a);
        }

        public List<AdjuntoSolicitud> listarPorSolicitud(int idSolicitud) {
            return filas.stream().filter(a -> a.getIdSolicitud() == idSolicitud).toList();
        }
    }
}
