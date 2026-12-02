package com.localrepair.views.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Supplier;
import javax.swing.Icon;

/**
 * Iconos vectoriales propios dibujados con Graphics2D sobre una rejilla de 24x24.
 * Cada metodo devuelve un Icon; con Supplier el color sigue al tema.
 */
public final class Iconos {
    private static final int TAM = 18;

    private Iconos() {
    }

    /** Dibuja un icono en la rejilla 24x24 ya escalada. */
    private interface Dibujo {
        void pintar(Graphics2D g);
    }

    private static final class Vectorial implements Icon {
        private final int tam;
        private final Supplier<Color> color;
        private final Dibujo dibujo;
        private final boolean relleno;

        Vectorial(int tam, Supplier<Color> color, boolean relleno, Dibujo dibujo) {
            this.tam = tam;
            this.color = color;
            this.dibujo = dibujo;
            this.relleno = relleno;
        }

        @Override
        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.translate(x, y);
            double s = tam / 24.0;
            g.scale(s, s);
            Color col = color.get();
            g.setColor(col != null ? col : (c != null ? c.getForeground() : Color.GRAY));
            g.setStroke(new BasicStroke(relleno ? 1f : 2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            dibujo.pintar(g);
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return tam;
        }

        @Override
        public int getIconHeight() {
            return tam;
        }
    }

    private static Icon trazo(int tam, Supplier<Color> c, Dibujo d) {
        return new Vectorial(tam, c, false, d);
    }

    private static Icon relleno(int tam, Supplier<Color> c, Dibujo d) {
        return new Vectorial(tam, c, true, d);
    }

    private static Supplier<Color> tenue() {
        return Tema::textoTenue;
    }

    /** Color fijo para usar como Supplier. */
    public static Supplier<Color> fijo(Color c) {
        return () -> c;
    }

    // ---- Logo ----

    /** Llave inglesa. */
    public static Icon llave(int tam, Color color) {
        return llave(tam, fijo(color));
    }

    public static Icon llave(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new Line2D.Double(5.5, 18.5, 13, 11));
            g.draw(new Arc2D.Double(11, 3, 10, 10, 75, 300, Arc2D.OPEN));
            g.draw(new Line2D.Double(5.5, 18.5, 4, 20));
        });
    }

    // Logo de la app en src/main/resources/images/Logo.png. Se recorta el margen transparente una vez y se
    // guarda cada tamaño ya escalado. Si falta la imagen se dibuja el logo antiguo.
    private static final java.awt.image.BufferedImage LOGO = cargarLogo();
    private static final java.util.Map<Integer, Icon> LOGOS = new java.util.concurrent.ConcurrentHashMap<>();

    private static java.awt.image.BufferedImage cargarLogo() {
        for (String ruta : new String[] {"/images/Logo.png", "/images/logo.png"}) {
            try (java.io.InputStream in = Iconos.class.getResourceAsStream(ruta)) {
                if (in == null) {
                    continue;
                }
                java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(in);
                return img == null ? null : recortarTransparente(img);
            } catch (java.io.IOException e) {
                return null;
            }
        }
        return null;
    }

    private static java.awt.image.BufferedImage recortarTransparente(java.awt.image.BufferedImage img) {
        int minX = img.getWidth(), minY = img.getHeight(), maxX = -1, maxY = -1;
        for (int y = 0; y < img.getHeight(); y += 2) {
            for (int x = 0; x < img.getWidth(); x += 2) {
                if ((img.getRGB(x, y) >>> 24) > 40) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0) {
            return img;
        }
        int lado = Math.max(maxX - minX, maxY - minY) + 2;
        int x0 = Math.max(0, Math.min(minX, img.getWidth() - lado));
        int y0 = Math.max(0, Math.min(minY, img.getHeight() - lado));
        return img.getSubimage(x0, y0, Math.min(lado, img.getWidth() - x0), Math.min(lado, img.getHeight() - y0));
    }

    /** El logo en varios tamaños para el icono de la ventana. Windows elige el que mejor le va a cada sitio. */
    public static java.util.List<java.awt.Image> imagenesVentana() {
        java.util.List<java.awt.Image> lista = new java.util.ArrayList<>();
        for (int tam : new int[] {16, 20, 24, 32, 40, 48, 64, 128, 256}) {
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(tam, tam,
                java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            logo(tam).paintIcon(null, g, 0, 0);
            g.dispose();
            lista.add(img);
        }
        return lista;
    }

    /** Logo de la app al tamaño pedido. */
    public static Icon logo(int tam) {
        if (LOGO == null) {
            return logoDibujado(tam);
        }
        return LOGOS.computeIfAbsent(tam, t -> new javax.swing.ImageIcon(escalar(LOGO, t)));
    }

    // Escala en pasos de la mitad para que el logo pequeño salga nítido.
    private static java.awt.image.BufferedImage escalar(java.awt.image.BufferedImage origen, int tam) {
        java.awt.image.BufferedImage actual = origen;
        int lado = Math.max(origen.getWidth(), origen.getHeight());
        while (lado / 2 >= tam) {
            lado /= 2;
            actual = redimensionar(actual, lado);
        }
        return redimensionar(actual, tam);
    }

    private static java.awt.image.BufferedImage redimensionar(java.awt.image.BufferedImage img, int tam) {
        java.awt.image.BufferedImage salida = new java.awt.image.BufferedImage(tam, tam,
            java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = salida.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(img, 0, 0, tam, tam, null);
        g.dispose();
        return salida;
    }

    /** Logo antiguo dibujado: cuadrado índigo redondeado con la llave en blanco. Solo si falta Logo.png. */
    private static Icon logoDibujado(int tam) {
        return new Icon() {
            private final Icon llave = llave((int) (tam * 0.6), fijo(Color.WHITE));

            @Override
            public void paintIcon(Component c, Graphics g0, int x, int y) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Tema.AZUL);
                g.fill(new RoundRectangle2D.Double(x, y, tam, tam, tam * 0.28, tam * 0.28));
                g.dispose();
                int m = (tam - llave.getIconWidth()) / 2;
                llave.paintIcon(c, g0, x + m, y + m);
            }

            @Override
            public int getIconWidth() {
                return tam;
            }

            @Override
            public int getIconHeight() {
                return tam;
            }
        };
    }

    // ---- Iconos generales ----

    public static Icon campana() {
        return campana(TAM, tenue());
    }

    public static Icon campana(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            Path2D p = new Path2D.Double();
            p.moveTo(6, 17);
            p.lineTo(6, 11);
            p.quadTo(6, 5.5, 12, 5.5);
            p.quadTo(18, 5.5, 18, 11);
            p.lineTo(18, 17);
            p.lineTo(20, 17);
            p.moveTo(6, 17);
            p.lineTo(4, 17);
            g.draw(p);
            g.draw(new Line2D.Double(12, 3.5, 12, 5.5));
            g.draw(new Arc2D.Double(9.5, 17.5, 5, 4, 180, 180, Arc2D.OPEN));
        });
    }

    public static Icon usuario() {
        return usuario(TAM, tenue());
    }

    public static Icon usuario(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new Ellipse2D.Double(8, 3.5, 8, 8));
            g.draw(new Arc2D.Double(4.5, 14, 15, 14, 0, 180, Arc2D.OPEN));
        });
    }

    public static Icon candado() {
        return candado(TAM, tenue());
    }

    public static Icon candado(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new RoundRectangle2D.Double(5, 11, 14, 10, 3, 3));
            g.draw(new Arc2D.Double(8, 3, 8, 16, 0, 180, Arc2D.OPEN));
            g.draw(new Line2D.Double(8, 8, 8, 11));
            g.draw(new Line2D.Double(16, 8, 16, 11));
        });
    }

    public static Icon sobre() {
        return sobre(TAM, tenue());
    }

    public static Icon sobre(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new RoundRectangle2D.Double(3, 6, 18, 13, 3, 3));
            Path2D p = new Path2D.Double();
            p.moveTo(4.5, 8.5);
            p.lineTo(12, 14);
            p.lineTo(19.5, 8.5);
            g.draw(p);
        });
    }

    public static Icon telefono() {
        return telefono(TAM, tenue());
    }

    public static Icon telefono(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new RoundRectangle2D.Double(7, 2.5, 10, 19, 3, 3));
            g.draw(new Line2D.Double(11, 18.5, 13, 18.5));
        });
    }

    public static Icon flecha() {
        return flecha(TAM, fijo(Color.WHITE));
    }

    public static Icon flecha(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new Line2D.Double(5, 12, 19, 12));
            Path2D p = new Path2D.Double();
            p.moveTo(13, 6);
            p.lineTo(19, 12);
            p.lineTo(13, 18);
            g.draw(p);
        });
    }

    public static Icon flechaIzquierda(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new Line2D.Double(19, 12, 5, 12));
            Path2D p = new Path2D.Double();
            p.moveTo(11, 6);
            p.lineTo(5, 12);
            p.lineTo(11, 18);
            g.draw(p);
        });
    }

    public static Icon check() {
        return check(TAM, Tema::verde);
    }

    public static Icon check(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            Path2D p = new Path2D.Double();
            p.moveTo(5, 12.5);
            p.lineTo(10, 17.5);
            p.lineTo(19, 7);
            g.draw(p);
        });
    }

    public static Icon checkCirculo(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new Ellipse2D.Double(3, 3, 18, 18));
            Path2D p = new Path2D.Double();
            p.moveTo(8, 12.5);
            p.lineTo(11, 15.5);
            p.lineTo(16.5, 9);
            g.draw(p);
        });
    }

    public static Icon aviso(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            Path2D p = new Path2D.Double();
            p.moveTo(12, 3.5);
            p.lineTo(21.5, 20);
            p.lineTo(2.5, 20);
            p.closePath();
            g.draw(p);
            g.draw(new Line2D.Double(12, 9.5, 12, 14.5));
            g.draw(new Line2D.Double(12, 17.2, 12, 17.3));
        });
    }

    public static Icon error(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new Ellipse2D.Double(3, 3, 18, 18));
            g.draw(new Line2D.Double(9, 9, 15, 15));
            g.draw(new Line2D.Double(15, 9, 9, 15));
        });
    }

    public static Icon info(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new Ellipse2D.Double(3, 3, 18, 18));
            g.draw(new Line2D.Double(12, 11, 12, 16.5));
            g.draw(new Line2D.Double(12, 7.8, 12, 7.9));
        });
    }

    public static Icon pregunta(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new Ellipse2D.Double(3, 3, 18, 18));
            g.draw(new Arc2D.Double(9, 7.5, 6, 5, 160, -200, Arc2D.OPEN));
            g.draw(new Line2D.Double(12, 12, 12, 13.5));
            g.draw(new Line2D.Double(12, 16.4, 12, 16.5));
        });
    }

    public static Icon calendario() {
        return calendario(TAM, tenue());
    }

    public static Icon calendario(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new RoundRectangle2D.Double(4, 5, 16, 15, 3, 3));
            g.draw(new Line2D.Double(4, 10, 20, 10));
            g.draw(new Line2D.Double(8, 3, 8, 7));
            g.draw(new Line2D.Double(16, 3, 16, 7));
        });
    }

    public static Icon reloj(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new Ellipse2D.Double(3, 3, 18, 18));
            Path2D p = new Path2D.Double();
            p.moveTo(12, 7);
            p.lineTo(12, 12);
            p.lineTo(15.5, 14);
            g.draw(p);
        });
    }

    public static Icon casco() {
        return casco(TAM, tenue());
    }

    public static Icon casco(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new Arc2D.Double(5, 5, 14, 14, 0, 180, Arc2D.OPEN));
            g.draw(new Line2D.Double(3, 12, 21, 12));
            g.draw(new Line2D.Double(3, 16, 21, 16));
            g.draw(new Line2D.Double(12, 5, 12, 12));
        });
    }

    public static Icon escudo() {
        return escudo(TAM, tenue());
    }

    public static Icon escudo(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            Path2D p = new Path2D.Double();
            p.moveTo(12, 3);
            p.lineTo(19, 6);
            p.lineTo(19, 12);
            p.quadTo(19, 18, 12, 21);
            p.quadTo(5, 18, 5, 12);
            p.lineTo(5, 6);
            p.closePath();
            g.draw(p);
        });
    }

    public static Icon luna(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            Area a = new Area(new Ellipse2D.Double(4, 3, 16, 16));
            a.subtract(new Area(new Ellipse2D.Double(9, 1, 14, 14)));
            g.draw(a);
        });
    }

    public static Icon sol(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new Ellipse2D.Double(8, 8, 8, 8));
            for (int i = 0; i < 8; i++) {
                double a = Math.PI / 4 * i;
                g.draw(new Line2D.Double(12 + Math.cos(a) * 6.5, 12 + Math.sin(a) * 6.5,
                    12 + Math.cos(a) * 9, 12 + Math.sin(a) * 9));
            }
        });
    }

    public static Icon panel(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new RoundRectangle2D.Double(4, 4, 6.5, 6.5, 2, 2));
            g.draw(new RoundRectangle2D.Double(13.5, 4, 6.5, 6.5, 2, 2));
            g.draw(new RoundRectangle2D.Double(4, 13.5, 6.5, 6.5, 2, 2));
            g.draw(new RoundRectangle2D.Double(13.5, 13.5, 6.5, 6.5, 2, 2));
        });
    }

    public static Icon mas(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new Line2D.Double(12, 5, 12, 19));
            g.draw(new Line2D.Double(5, 12, 19, 12));
        });
    }

    public static Icon cerrar(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new Line2D.Double(6, 6, 18, 18));
            g.draw(new Line2D.Double(18, 6, 6, 18));
        });
    }

    public static Icon documento(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            Path2D p = new Path2D.Double();
            p.moveTo(6, 3);
            p.lineTo(14, 3);
            p.lineTo(19, 8);
            p.lineTo(19, 21);
            p.lineTo(6, 21);
            p.closePath();
            g.draw(p);
            g.draw(new Line2D.Double(14, 3, 14, 8));
            g.draw(new Line2D.Double(14, 8, 19, 8));
            g.draw(new Line2D.Double(9, 13, 16, 13));
            g.draw(new Line2D.Double(9, 17, 16, 17));
        });
    }

    public static Icon portapapeles(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new RoundRectangle2D.Double(5, 5, 14, 16, 3, 3));
            g.draw(new RoundRectangle2D.Double(9, 2.5, 6, 5, 2, 2));
            g.draw(new Line2D.Double(9, 12, 15, 12));
            g.draw(new Line2D.Double(9, 16, 15, 16));
        });
    }

    public static Icon libro(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            Path2D p = new Path2D.Double();
            p.moveTo(4, 5);
            p.quadTo(8, 4, 12, 6.5);
            p.quadTo(16, 4, 20, 5);
            p.lineTo(20, 19);
            p.quadTo(16, 18, 12, 20.5);
            p.quadTo(8, 18, 4, 19);
            p.closePath();
            g.draw(p);
            g.draw(new Line2D.Double(12, 6.5, 12, 20.5));
        });
    }

    public static Icon tienda(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new RoundRectangle2D.Double(4.5, 8, 15, 12.5, 3, 3));
            g.draw(new Arc2D.Double(8, 3, 8, 10, 0, 180, Arc2D.OPEN));
        });
    }

    public static Icon grafica(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new Line2D.Double(4, 20, 20, 20));
            g.draw(new Line2D.Double(7, 17, 7, 11));
            g.draw(new Line2D.Double(12, 17, 12, 5));
            g.draw(new Line2D.Double(17, 17, 17, 9));
        });
    }

    public static Icon salir(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            Path2D p = new Path2D.Double();
            p.moveTo(10, 4);
            p.lineTo(5, 4);
            p.lineTo(5, 20);
            p.lineTo(10, 20);
            g.draw(p);
            g.draw(new Line2D.Double(10, 12, 20, 12));
            Path2D f = new Path2D.Double();
            f.moveTo(16, 8);
            f.lineTo(20, 12);
            f.lineTo(16, 16);
            g.draw(f);
        });
    }

    public static Icon buscar(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new Ellipse2D.Double(4, 4, 12, 12));
            g.draw(new Line2D.Double(14, 14, 20, 20));
        });
    }

    public static Icon filtro(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            Path2D p = new Path2D.Double();
            p.moveTo(4, 5);
            p.lineTo(20, 5);
            p.lineTo(14, 12.5);
            p.lineTo(14, 19);
            p.lineTo(10, 17);
            p.lineTo(10, 12.5);
            p.closePath();
            g.draw(p);
        });
    }

    public static Icon chat(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            Path2D p = new Path2D.Double();
            p.moveTo(5, 5);
            p.lineTo(19, 5);
            p.lineTo(19, 16);
            p.lineTo(10, 16);
            p.lineTo(6, 20);
            p.lineTo(6, 16);
            p.lineTo(5, 16);
            p.closePath();
            g.draw(p);
        });
    }

    public static Icon chispa(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            Path2D p = new Path2D.Double();
            p.moveTo(12, 3);
            p.quadTo(12.8, 10, 20, 12);
            p.quadTo(12.8, 14, 12, 21);
            p.quadTo(11.2, 14, 4, 12);
            p.quadTo(11.2, 10, 12, 3);
            g.draw(p);
        });
    }

    public static Icon ubicacion(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            Path2D p = new Path2D.Double();
            p.moveTo(12, 21);
            p.curveTo(5, 14, 5, 12, 5, 10);
            p.curveTo(5, 6, 8.5, 3, 12, 3);
            p.curveTo(15.5, 3, 19, 6, 19, 10);
            p.curveTo(19, 12, 19, 14, 12, 21);
            g.draw(p);
            g.draw(new Ellipse2D.Double(9.5, 7.5, 5, 5));
        });
    }

    public static Icon camara(int tam, Supplier<Color> c) {
        return trazo(tam, c, g -> {
            g.draw(new RoundRectangle2D.Double(3, 7, 18, 13, 3, 3));
            g.draw(new Ellipse2D.Double(8.5, 10.5, 7, 7));
            g.draw(new Line2D.Double(9, 4.5, 15, 4.5));
        });
    }

    // ---- Estrella (se usa en Estrellas) ----

    /** Forma de una estrella de cinco puntas centrada en (cx, cy) con radio r. */
    public static Shape formaEstrella(double cx, double cy, double r) {
        Path2D p = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double radio = i % 2 == 0 ? r : r * 0.45;
            double a = -Math.PI / 2 + Math.PI / 5 * i;
            double x = cx + Math.cos(a) * radio;
            double y = cy + Math.sin(a) * radio;
            if (i == 0) {
                p.moveTo(x, y);
            } else {
                p.lineTo(x, y);
            }
        }
        p.closePath();
        return p;
    }

    public static Icon estrella(int tam, Supplier<Color> c) {
        return relleno(tam, c, g -> g.fill(formaEstrella(12, 12.5, 10.5)));
    }

    /** Punto de color relleno (para leyendas). */
    public static Icon punto(int tam, Supplier<Color> c) {
        return relleno(tam, c, g -> g.fill(new Ellipse2D.Double(6, 6, 12, 12)));
    }
}
