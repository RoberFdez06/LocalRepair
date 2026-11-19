package com.localrepair.util;

import com.localrepair.config.AppConfig;
import com.localrepair.exceptions.InvalidValueRangeException;
import com.localrepair.exceptions.LocalRepairException;
import com.localrepair.exceptions.ValidationException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

public final class FileManager {
    private FileManager() {
    }

    // Valida el archivo y lo copia a uploads/<subcarpeta>/ con nombre único. Devuelve la ruta relativa.
    public static String guardar(Path origen, String subcarpeta) {
        validar(origen);
        String ext = extension(origen.getFileName().toString());
        String nombre = UUID.randomUUID() + "." + ext;
        Path base = Path.of(AppConfig.getUploadsDir()).toAbsolutePath().normalize();
        Path carpeta = base.resolve(subcarpeta).normalize();
        if (!carpeta.startsWith(base)) {
            throw new ValidationException("Carpeta de destino no válida.");
        }
        try {
            Files.createDirectories(carpeta);
            Files.copy(origen, carpeta.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new LocalRepairException("No se pudo guardar el archivo adjunto.", e);
        }
        return AppConfig.getUploadsDir() + "/" + subcarpeta + "/" + nombre;
    }

    public static void validar(Path archivo) {
        if (archivo == null || !Files.isRegularFile(archivo, LinkOption.NOFOLLOW_LINKS)) {
            throw new ValidationException("El archivo seleccionado no existe.");
        }
        String ext = extension(archivo.getFileName().toString());
        if (!ext.equals("jpg") && !ext.equals("jpeg") && !ext.equals("png") && !ext.equals("pdf")) {
            throw new ValidationException("Formato no permitido. Solo se admiten JPG, PNG y PDF.");
        }
        long maxBytes = AppConfig.getUploadsMaxMb() * 1024L * 1024L;
        try {
            if (Files.size(archivo) > maxBytes) {
                throw new InvalidValueRangeException(
                    "El archivo supera el tamaño máximo de " + AppConfig.getUploadsMaxMb() + " MB.");
            }
            if (!firmaCoincide(archivo, ext)) {
                throw new ValidationException("El contenido del archivo no coincide con su extensión.");
            }
        } catch (IOException e) {
            throw new ValidationException("No se pudo leer el archivo seleccionado.", e);
        }
    }

    // Solo JPG, JPEG y PNG cuentan como foto. Un PDF no es una foto.
    public static boolean esFoto(Path archivo) {
        if (archivo == null || archivo.getFileName() == null) {
            return false;
        }
        String ext = extension(archivo.getFileName().toString());
        return ext.equals("jpg") || ext.equals("jpeg") || ext.equals("png");
    }

    private static String extension(String nombre) {
        int punto = nombre.lastIndexOf('.');
        return punto < 0 ? "" : nombre.substring(punto + 1).toLowerCase(Locale.ROOT);
    }

    // Comprueba los primeros bytes (firma) del archivo.
    private static boolean firmaCoincide(Path archivo, String ext) throws IOException {
        byte[] b = new byte[8];
        int leidos;
        try (InputStream in = Files.newInputStream(archivo)) {
            leidos = in.readNBytes(b, 0, b.length);
        }
        if (leidos < 4) {
            return false;
        }
        return switch (ext) {
            case "jpg", "jpeg" -> (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
            case "png" -> leidos >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A;
            case "pdf" -> b[0] == '%' && b[1] == 'P' && b[2] == 'D' && b[3] == 'F';
            default -> false;
        };
    }
}
