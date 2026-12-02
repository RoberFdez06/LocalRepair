package com.localrepair.util;

import com.localrepair.config.LoggerConfig;
import com.localrepair.models.AdjuntoSolicitud;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.repository.AdjuntoDAO;
import com.localrepair.services.SolicitudService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.logging.Logger;

// Deja las fotos de ejemplo en las averías de demostración (RF-05, RF-32).
// Solo añade lo que falta, así que se puede ejecutar las veces que haga falta.
final class FotosDemo {

    // Cómo reconocer una avería creada por DatosDemo: la cuenta, el título y la descripción.
    record AveriaDemo(String email, String categoria, String titulo, String descripcion) {
    }

    private static final Logger LOG = LoggerConfig.getLogger(FotosDemo.class);

    // Dado el email de una cuenta, sus solicitudes. Vacío si la cuenta no existe.
    private final Function<String, List<SolicitudAveria>> solicitudesDeCuenta;
    private final AdjuntoDAO adjuntoDAO;
    private final Path carpetaFotos;
    // Copia un archivo a la carpeta de fotos y devuelve la ruta que se guarda en la base de datos.
    private final Function<Path, String> guardar;

    FotosDemo(Function<String, List<SolicitudAveria>> solicitudesDeCuenta, AdjuntoDAO adjuntoDAO,
              Path carpetaFotos, Function<Path, String> guardar) {
        this.solicitudesDeCuenta = solicitudesDeCuenta;
        this.adjuntoDAO = adjuntoDAO;
        this.carpetaFotos = carpetaFotos.toAbsolutePath().normalize();
        this.guardar = guardar;
    }

    // El nombre original marca las filas creadas aquí.
    static String nombreDeFoto(int numero) {
        return "foto-ejemplo-" + numero + ".png";
    }

    // Un fallo en una avería no para las demás. Devuelve cuántas no se han podido completar.
    int completar(List<AveriaDemo> averias) {
        int fallos = 0;
        for (AveriaDemo demo : averias) {
            try {
                for (SolicitudAveria s : solicitudesDeCuenta.apply(demo.email())) {
                    if (demo.titulo().equals(s.getTitulo()) && demo.descripcion().equals(s.getDescripcion())) {
                        completarSolicitud(s.getIdSolicitud(), demo);
                    }
                }
            } catch (IOException | RuntimeException e) {
                fallos++;
                LOG.warning("No se pudieron crear las fotos de ejemplo de \"" + demo.titulo() + "\": "
                    + e.getMessage());
            }
        }
        return fallos;
    }

    private void completarSolicitud(int idSolicitud, AveriaDemo demo) throws IOException {
        List<AdjuntoSolicitud> adjuntos = adjuntoDAO.listarPorSolicitud(idSolicitud);
        // Si tiene otros archivos, alguien la publicó desde la app. No se toca.
        if (adjuntos.stream().anyMatch(a -> !esDeEjemplo(a))) {
            return;
        }
        for (int numero = 1; numero <= SolicitudService.MIN_FOTOS; numero++) {
            String nombre = nombreDeFoto(numero);
            Optional<AdjuntoSolicitud> fila = adjuntos.stream()
                .filter(a -> nombre.equals(a.getNombreOriginal())).findFirst();
            if (fila.isEmpty()) {
                crear(idSolicitud, demo, numero);
            } else {
                redibujarSiFalta(fila.get(), demo, numero);
            }
        }
    }

    private static boolean esDeEjemplo(AdjuntoSolicitud a) {
        for (int numero = 1; numero <= SolicitudService.MIN_FOTOS; numero++) {
            if (nombreDeFoto(numero).equals(a.getNombreOriginal())) {
                return true;
            }
        }
        return false;
    }

    // Primero el archivo y después la fila, para que ninguna fila apunte a un archivo que no existe.
    private void crear(int idSolicitud, AveriaDemo demo, int numero) throws IOException {
        Path temporal = Files.createTempFile("foto-ejemplo-", ".png");
        try {
            DibujoFotoDemo.guardarPng(temporal, demo.categoria(), demo.titulo(), numero);
            String ruta = guardar.apply(temporal);
            AdjuntoSolicitud a = new AdjuntoSolicitud();
            a.setIdSolicitud(idSolicitud);
            a.setRutaArchivo(ruta);
            a.setNombreOriginal(nombreDeFoto(numero));
            try {
                adjuntoDAO.insertar(a);
            } catch (RuntimeException e) {
                try {
                    Files.deleteIfExists(Path.of(ruta));
                } catch (IOException ioe) {
                    e.addSuppressed(ioe);
                    LOG.warning("No se pudo borrar la foto de ejemplo tras el fallo: " + ioe.getMessage());
                }
                throw e;
            }
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    // uploads/ no está en git. Si la fila está pero el archivo no, se vuelve a dibujar en la misma ruta.
    private void redibujarSiFalta(AdjuntoSolicitud fila, AveriaDemo demo, int numero) throws IOException {
        Path destino = Path.of(fila.getRutaArchivo()).toAbsolutePath().normalize();
        if (!destino.startsWith(carpetaFotos)) {
            LOG.warning("Foto de ejemplo fuera de la carpeta de fotos en la solicitud " + fila.getIdSolicitud());
            return;
        }
        if (Files.exists(destino) && Files.size(destino) > 0) {
            return;
        }
        Files.createDirectories(destino.getParent());
        // Se dibuja aparte y se renombra al final: así nunca queda una imagen a medias.
        Path temporal = Files.createTempFile(destino.getParent(), "foto-ejemplo-", ".tmp");
        try {
            DibujoFotoDemo.guardarPng(temporal, demo.categoria(), demo.titulo(), numero);
            Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporal);
        }
    }
}
