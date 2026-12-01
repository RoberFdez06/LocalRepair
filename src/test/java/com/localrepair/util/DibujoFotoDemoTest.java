package com.localrepair.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DibujoFotoDemoTest {

    // Más largo que lo que deja la base de datos, para obligar a recortarlo.
    private static final String TITULO_LARGO = ("Fuga de agua muy larga en el baño principal de la segunda planta "
        + "que moja el pasillo, el salón, la cocina y el techo del vecino de abajo. ").repeat(3);
    private static final String PALABRA_LARGA = "W".repeat(300);

    @TempDir
    Path carpeta;

    private Path guardar(String categoria, String titulo, int numero) throws IOException {
        Path archivo = Files.createTempFile(carpeta, "foto", ".png");
        DibujoFotoDemo.guardarPng(archivo, categoria, titulo, numero);
        return archivo;
    }

    @Test
    void lasImagenesSeLeenYPasanLaValidacionDeAdjuntos() throws IOException {
        for (String categoria : List.of("Fontanería", "Electricidad", "Cerrajería")) {
            for (int numero = 1; numero <= 2; numero++) {
                Path archivo = guardar(categoria, "Grifo de la cocina gotea", numero);
                BufferedImage imagen = ImageIO.read(archivo.toFile());
                assertNotNull(imagen);
                assertEquals(DibujoFotoDemo.LADO, imagen.getWidth());
                assertEquals(DibujoFotoDemo.LADO, imagen.getHeight());
                FileManager.validar(archivo);
                assertTrue(FileManager.esFoto(archivo));
            }
        }
    }

    @Test
    void lasDosFotosYLasCategoriasSeDistinguen() {
        int[] agua1 = pixeles(DibujoFotoDemo.dibujar("Fontanería", "Avería", 1));
        int[] agua2 = pixeles(DibujoFotoDemo.dibujar("Fontanería", "Avería", 2));
        int[] luz1 = pixeles(DibujoFotoDemo.dibujar("Electricidad", "Avería", 1));
        int[] luz2 = pixeles(DibujoFotoDemo.dibujar("Electricidad", "Avería", 2));

        assertFalse(Arrays.equals(agua1, agua2));
        assertFalse(Arrays.equals(luz1, luz2));
        assertFalse(Arrays.equals(agua1, luz1));
        assertFalse(Arrays.equals(agua2, luz2));
    }

    @Test
    void elTituloSaleEnLaImagen() {
        int[] uno = pixeles(DibujoFotoDemo.dibujar("Fontanería", "Atasco en el fregadero", 1));
        int[] otro = pixeles(DibujoFotoDemo.dibujar("Fontanería", "Cisterna que no carga", 1));

        assertFalse(Arrays.equals(uno, otro));
    }

    @Test
    void unTituloLargoSeParteEnLineasQueCaben() {
        BufferedImage lienzo = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = lienzo.createGraphics();
        try {
            for (String titulo : List.of(TITULO_LARGO, PALABRA_LARGA)) {
                List<String> lineas = DibujoFotoDemo.lineasDelTitulo(g, titulo);
                assertEquals(DibujoFotoDemo.MAX_LINEAS, lineas.size());
                assertTrue(lineas.get(lineas.size() - 1).endsWith("..."));
                for (String linea : lineas) {
                    assertTrue(g.getFontMetrics().stringWidth(linea) <= DibujoFotoDemo.ANCHO_TEXTO, linea);
                }
            }
        } finally {
            g.dispose();
        }
    }

    // En la franja del título no puede haber ni un píxel de texto en los márgenes.
    @Test
    void unTituloLargoNoSeSaleDeLaImagen() {
        int fondo = DibujoFotoDemo.FONDO_TITULO.getRGB();
        for (String titulo : List.of(TITULO_LARGO, PALABRA_LARGA)) {
            BufferedImage imagen = DibujoFotoDemo.dibujar("Fontanería", titulo, 1);
            // Margen algo menor que el real para dejar sitio al suavizado de las letras.
            int margen = DibujoFotoDemo.MARGEN - 4;
            for (int y = DibujoFotoDemo.Y_TITULO; y < DibujoFotoDemo.LADO; y++) {
                for (int x = 0; x < margen; x++) {
                    assertEquals(fondo, imagen.getRGB(x, y));
                    assertEquals(fondo, imagen.getRGB(DibujoFotoDemo.LADO - 1 - x, y));
                }
            }
            for (int y = DibujoFotoDemo.LADO - 8; y < DibujoFotoDemo.LADO; y++) {
                for (int x = 0; x < DibujoFotoDemo.LADO; x++) {
                    assertEquals(fondo, imagen.getRGB(x, y));
                }
            }
        }
    }

    private static int[] pixeles(BufferedImage imagen) {
        return imagen.getRGB(0, 0, imagen.getWidth(), imagen.getHeight(), null, 0, imagen.getWidth());
    }
}
