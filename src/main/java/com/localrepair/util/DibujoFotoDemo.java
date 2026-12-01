package com.localrepair.util;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

// Dibuja las fotos de ejemplo de las averías de demostración. Funciona sin pantalla.
// La imagen es cuadrada para que la miniatura la enseñe entera. Tiene tres franjas: el aviso
// "Foto de ejemplo" arriba, el dibujo en el centro y el título de la avería abajo.
final class DibujoFotoDemo {
    static final int LADO = 800;
    static final int MARGEN = 40;
    static final int ANCHO_TEXTO = LADO - 2 * MARGEN;
    static final int MAX_LINEAS = 3;
    // Altura donde empieza la franja del título.
    static final int Y_TITULO = 610;
    private static final int ALTO_AVISO = 130;

    private static final Color FONDO_AVISO = new Color(0x0F172A);
    static final Color FONDO_TITULO = new Color(0x1E293B);
    private static final Color METAL = new Color(0x94A3B8);
    private static final Color METAL_OSCURO = new Color(0x475569);
    private static final Color AZUL = new Color(0x2563EB);
    private static final Color AGUA = new Color(0x0EA5E9);
    private static final Color AMARILLO = new Color(0xF59E0B);
    private static final Color ROJO = new Color(0xDC2626);
    private static final Color VERDE = new Color(0x10B981);
    private static final Color MARRON = new Color(0x92400E);

    private DibujoFotoDemo() {
    }

    static void guardarPng(Path destino, String categoria, String titulo, int numero) throws IOException {
        if (!ImageIO.write(dibujar(categoria, titulo, numero), "png", destino.toFile())) {
            throw new IOException("No se pudo escribir la imagen PNG.");
        }
    }

    // La foto 1 y la 2 cambian de fondo y de dibujo. Así se distinguen.
    static BufferedImage dibujar(String categoria, String titulo, int numero) {
        BufferedImage imagen = new BufferedImage(LADO, LADO, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = imagen.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean primera = numero == 1;
            pared(g, primera);
            switch (categoria) {
                case "Fontanería" -> {
                    if (primera) {
                        grifo(g);
                    } else {
                        tuberia(g);
                    }
                }
                case "Electricidad" -> {
                    if (primera) {
                        enchufe(g);
                    } else {
                        cuadroElectrico(g);
                    }
                }
                default -> casa(g);
            }
            aviso(g);
            pie(g, titulo, numero);
        } finally {
            g.dispose();
        }
        return imagen;
    }

    // Pared de azulejos. La segunda foto usa otro color y azulejos más grandes.
    private static void pared(Graphics2D g, boolean primera) {
        g.setColor(primera ? new Color(0xDBEAFE) : new Color(0xFEF3C7));
        g.fillRect(0, 0, LADO, LADO);
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(4));
        int paso = primera ? 80 : 130;
        for (int x = paso; x < LADO; x += paso) {
            g.drawLine(x, ALTO_AVISO, x, Y_TITULO);
        }
        for (int y = ALTO_AVISO + paso; y < Y_TITULO; y += paso) {
            g.drawLine(0, y, LADO, y);
        }
    }

    private static void aviso(Graphics2D g) {
        g.setColor(FONDO_AVISO);
        g.fillRect(0, 0, LADO, ALTO_AVISO);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 72));
        centrar(g, "Foto de ejemplo", 90);
    }

    private static void pie(Graphics2D g, String titulo, int numero) {
        g.setColor(FONDO_TITULO);
        g.fillRect(0, Y_TITULO, LADO, LADO - Y_TITULO);
        g.setColor(METAL);
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 24));
        centrar(g, "Foto " + numero, Y_TITULO + 34);
        g.setColor(Color.WHITE);
        List<String> lineas = lineasDelTitulo(g, titulo);
        for (int i = 0; i < lineas.size(); i++) {
            centrar(g, lineas.get(i), Y_TITULO + 82 + i * 42);
        }
    }

    // Deja puesta en g la letra con la que el título cabe. Primero la reduce y, si ni así cabe en
    // tres líneas, recorta el final con puntos suspensivos.
    static List<String> lineasDelTitulo(Graphics2D g, String titulo) {
        int tamano = 36;
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, tamano));
        List<String> lineas = partirEnLineas(titulo, g.getFontMetrics(), ANCHO_TEXTO);
        while (lineas.size() > MAX_LINEAS && tamano > 26) {
            tamano -= 2;
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, tamano));
            lineas = partirEnLineas(titulo, g.getFontMetrics(), ANCHO_TEXTO);
        }
        if (lineas.size() <= MAX_LINEAS) {
            return lineas;
        }
        List<String> recortadas = new ArrayList<>(lineas.subList(0, MAX_LINEAS));
        String ultima = recortadas.get(MAX_LINEAS - 1);
        while (!ultima.isEmpty() && g.getFontMetrics().stringWidth(ultima + "...") > ANCHO_TEXTO) {
            ultima = ultima.substring(0, ultima.length() - 1);
        }
        recortadas.set(MAX_LINEAS - 1, ultima + "...");
        return recortadas;
    }

    // Reparte las palabras en líneas. Una palabra más ancha que la línea se corta en trozos.
    private static List<String> partirEnLineas(String texto, FontMetrics medidas, int ancho) {
        List<String> lineas = new ArrayList<>();
        String linea = "";
        for (String palabra : texto.trim().split("\\s+")) {
            String prueba = linea.isEmpty() ? palabra : linea + " " + palabra;
            if (medidas.stringWidth(prueba) <= ancho) {
                linea = prueba;
                continue;
            }
            if (!linea.isEmpty()) {
                lineas.add(linea);
            }
            linea = palabra;
            while (linea.length() > 1 && medidas.stringWidth(linea) > ancho) {
                int corte = linea.length() - 1;
                while (corte > 1 && medidas.stringWidth(linea.substring(0, corte)) > ancho) {
                    corte--;
                }
                lineas.add(linea.substring(0, corte));
                linea = linea.substring(corte);
            }
        }
        if (!linea.isEmpty()) {
            lineas.add(linea);
        }
        return lineas;
    }

    private static void centrar(Graphics2D g, String texto, int y) {
        g.drawString(texto, (LADO - g.getFontMetrics().stringWidth(texto)) / 2, y);
    }

    private static void grifo(Graphics2D g) {
        g.setColor(METAL_OSCURO);
        g.fillRoundRect(-20, 250, 70, 110, 20, 20);
        g.fillRect(250, 210, 36, 70);
        g.setColor(METAL);
        g.fillRoundRect(40, 270, 440, 70, 30, 30);
        g.fillRoundRect(400, 290, 80, 110, 30, 30);
        g.setColor(METAL_OSCURO);
        g.fillRoundRect(388, 385, 104, 28, 14, 14);
        g.setColor(AZUL);
        g.fillRoundRect(188, 175, 160, 44, 44, 44);
        gota(g, 440, 425, 28);
        gota(g, 440, 475, 36);
        gota(g, 440, 535, 44);
    }

    private static void tuberia(Graphics2D g) {
        g.setColor(AGUA);
        g.fillOval(230, 530, 340, 60);
        g.setColor(METAL);
        g.fillRect(0, 255, LADO, 100);
        g.setColor(METAL_OSCURO);
        g.fillRoundRect(320, 235, 160, 140, 30, 30);
        // Grieta en la junta.
        g.setColor(Color.BLACK);
        g.setStroke(new BasicStroke(7));
        g.drawPolyline(new int[] {405, 385, 415, 390, 405}, new int[] {250, 285, 310, 340, 375}, 5);
        gota(g, 365, 400, 36);
        gota(g, 430, 440, 44);
        gota(g, 385, 485, 28);
    }

    private static void gota(Graphics2D g, int x, int y, int ancho) {
        double mitad = ancho / 2.0;
        double alto = ancho * 1.4;
        Path2D forma = new Path2D.Double();
        forma.moveTo(x, y);
        forma.curveTo(x + mitad * 0.4, y + alto * 0.35, x + mitad, y + alto * 0.5, x + mitad, y + alto * 0.7);
        forma.curveTo(x + mitad, y + alto * 1.1, x - mitad, y + alto * 1.1, x - mitad, y + alto * 0.7);
        forma.curveTo(x - mitad, y + alto * 0.5, x - mitad * 0.4, y + alto * 0.35, x, y);
        g.setColor(AGUA);
        g.fill(forma);
    }

    private static void enchufe(Graphics2D g) {
        g.setColor(Color.WHITE);
        g.fillRoundRect(220, 200, 340, 340, 80, 80);
        g.setColor(METAL);
        g.setStroke(new BasicStroke(8));
        g.drawRoundRect(220, 200, 340, 340, 80, 80);
        g.drawOval(275, 255, 230, 230);
        g.setColor(METAL_OSCURO);
        g.fillOval(320, 347, 46, 46);
        g.fillOval(414, 347, 46, 46);
        g.fillRect(372, 258, 36, 30);
        g.fillRect(372, 452, 36, 30);
        g.setColor(AMARILLO);
        g.fillPolygon(new Polygon(new int[] {670, 600, 650, 610, 740, 685, 730},
            new int[] {160, 320, 320, 450, 265, 265, 160}, 7));
    }

    private static void cuadroElectrico(Graphics2D g) {
        g.setStroke(new BasicStroke(14));
        Color[] cables = {AZUL, MARRON, VERDE};
        for (int i = 0; i < cables.length; i++) {
            g.setColor(cables[i]);
            g.drawLine(320 + i * 80, 540, 280 + i * 120, Y_TITULO);
        }
        g.setColor(Color.WHITE);
        g.fillRoundRect(140, 190, 520, 360, 40, 40);
        g.setColor(METAL);
        g.setStroke(new BasicStroke(8));
        g.drawRoundRect(140, 190, 520, 360, 40, 40);
        // Seis automáticos. El cuarto está bajado y en rojo.
        for (int i = 0; i < 6; i++) {
            int x = 175 + i * 79;
            boolean bajado = i == 3;
            g.setColor(METAL);
            g.fillRoundRect(x, 270, 56, 200, 16, 16);
            g.setColor(bajado ? ROJO : METAL_OSCURO);
            g.fillRoundRect(x + 10, bajado ? 385 : 295, 36, 70, 12, 12);
        }
    }

    // Para una categoría sin dibujo propio.
    private static void casa(Graphics2D g) {
        g.setColor(ROJO);
        g.fillPolygon(new Polygon(new int[] {180, 400, 620}, new int[] {340, 170, 340}, 3));
        g.setColor(METAL);
        g.fillRect(230, 340, 340, 230);
        g.setColor(MARRON);
        g.fillRect(360, 430, 80, 140);
        g.setColor(AZUL);
        g.fillRect(260, 380, 70, 70);
        g.fillRect(470, 380, 70, 70);
    }
}
