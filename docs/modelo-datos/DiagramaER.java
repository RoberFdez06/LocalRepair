import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

// Dibuja el diagrama entidad relación de LocalRepair. Las líneas van en ángulo recto por los huecos entre tablas.
// No es parte de la app. Las tablas copian db/schema/01_schema.sql: si cambia el esquema hay que cambiarlo aquí.
// Para generar la imagen desde la raíz del proyecto:
//   javac -d target/diagrama docs/modelo-datos/DiagramaER.java
//   java -Djava.awt.headless=true -cp target/diagrama DiagramaER docs/modelo-datos/diagrama-er.png
public class DiagramaER {
    static final int ANCHO = 300, FILA = 22, CABECERA = 34, ESCALA = 2, PASO = 450, X0 = 80;
    record Col(String nombre, String tipo, String clave) { }
    record Tabla(String nombre, double x, double y, List<Col> cols) {
        double alto() { return CABECERA + cols.size() * FILA + 8; }
        double cx() { return x + ANCHO / 2.0; }
        double fondo() { return y + alto(); }
        double der() { return x + ANCHO; }
    }
    record Rel(String cardA, String cardB, String verbo, List<Point2D> puntos) { }

    static final Map<String, Tabla> T = new LinkedHashMap<>();
    static final List<Rel> R = new ArrayList<>();

    static double X(int c) { return X0 + c * PASO; }

    static void t(String n, int col, double y, String... cols) {
        List<Col> l = new ArrayList<>();
        for (String c : cols) {
            String[] p = c.split(" ");
            l.add(new Col(p[0], p[1], p.length > 2 ? p[2] : ""));
        }
        T.put(n, new Tabla(n, X(col), y, l));
    }

    static Point2D p(double x, double y) { return new Point2D.Double(x, y); }
    static Tabla g(String n) { return T.get(n); }

    static void rel(String cardA, String cardB, String verbo, double... xy) {
        List<Point2D> l = new ArrayList<>();
        for (int i = 0; i < xy.length; i += 2) l.add(p(xy[i], xy[i + 1]));
        R.add(new Rel(cardA, cardB, verbo, l));
    }

    public static void main(String[] a) throws Exception {
        double rA = 150, rB = 470, rC = 850, rD = 1290;
        t("tokens_recuperacion", 0, rA, "id_token int PK", "id_usuario int FK", "token_hash varchar", "fecha_expiracion timestamp", "usado boolean", "fecha_creacion timestamp");
        t("notificaciones", 1, rA, "id_notificacion int PK", "id_usuario int FK", "titulo varchar", "mensaje varchar", "leida boolean", "fecha_creacion timestamp");
        t("usuarios", 2, rA, "id_usuario int PK", "nombre varchar", "apellidos varchar", "email varchar UK", "nif varchar UK", "password_hash varchar", "rol enum", "fecha_registro timestamp", "activo boolean");
        t("auditoria_ia", 3, rA, "id_auditoria int PK", "id_usuario int FK", "tipo_operacion enum", "prompt_anonimizado text", "respuesta_ia text", "aceptado_por_usuario boolean", "latencia_ms int", "fecha_registro timestamp");
        t("auditoria_admin", 4, rA, "id_auditoria_admin int PK", "id_admin int FK", "id_usuario_afectado int FK", "accion varchar", "motivo varchar", "fecha_registro timestamp");
        t("mensajes", 5, rA, "id_mensaje int PK", "id_solicitud int FK", "id_emisor int FK", "id_receptor int FK", "contenido text", "leido boolean", "fecha_envio timestamp");

        t("clientes", 1, rB, "id_cliente int PK,FK", "telefono varchar", "direccion_principal varchar");
        t("profesionales", 3, rB, "id_profesional int PK,FK", "tarifa_hora_base decimal", "radio_cobertura_km int", "codigo_postal_base varchar", "telefono varchar", "puntuacion_media decimal", "estado_cuenta enum", "cancelaciones_semana int");
        t("acreditaciones_profesional", 4, rB, "id_acreditacion int PK", "id_profesional int FK", "id_categoria int FK", "numero_licencia varchar", "documento_url varchar", "estado_validacion enum", "fecha_solicitud timestamp", "motivo_revision varchar", "id_admin_revisor int FK", "fecha_revision timestamp");
        t("categorias_servicio", 5, rB + 50, "id_categoria int PK", "nombre_categoria varchar UK", "descripcion text", "porcentaje_comision decimal", "requiere_licencia boolean");

        t("viviendas", 0, rC, "id_vivienda int PK", "id_cliente int FK", "alias varchar", "direccion varchar", "codigo_postal varchar", "poblacion varchar", "notas_acceso text");
        t("valoraciones", 1, rC, "id_valoracion int PK", "id_solicitud int FK,UK", "id_cliente int FK", "id_profesional int FK", "puntuacion int", "comentario text", "fecha_valoracion timestamp");
        t("solicitudes_averia", 2, rC, "id_solicitud int PK", "id_cliente int FK", "id_vivienda int FK", "id_categoria int FK", "titulo varchar", "descripcion text", "urgencia enum", "estado_solicitud enum", "fecha_creacion timestamp", "fecha_actualizacion timestamp");
        t("presupuestos", 3, rC, "id_presupuesto int PK", "id_solicitud int FK", "id_profesional int FK", "horas_estimadas decimal", "tarifa_hora_aplicada decimal", "coste_materiales decimal", "importe_total decimal", "comision_plataforma decimal", "descripcion text", "estado_presupuesto enum", "fecha_emision timestamp", "fecha_caducidad timestamp");
        t("citas", 4, rC, "id_cita int PK", "id_presupuesto int FK,UK", "id_profesional int FK", "id_cliente int FK", "fecha_intervencion date", "hora_inicio time", "hora_fin time", "estado_cita enum");
        t("pagos", 5, rC + 60, "id_pago int PK", "id_presupuesto int FK,UK", "importe_bruto decimal", "comision_retenida decimal", "importe_neto_profesional decimal", "estado_pago enum", "importe_reembolsado decimal", "importe_adelanto decimal", "fecha_adelanto timestamp", "fecha_pago timestamp");

        t("cancelaciones", 0, rD, "id_cancelacion int PK", "id_solicitud int FK", "id_usuario int FK", "rol_cancela enum", "justificada boolean", "motivo varchar", "horas_antelacion decimal", "porcentaje_retencion decimal", "importe_retenido decimal", "fecha_cancelacion timestamp");
        t("adjuntos_solicitud", 1, rD, "id_adjunto int PK", "id_solicitud int FK", "ruta_archivo varchar", "nombre_original varchar", "fecha_subida timestamp");
        t("reprogramaciones", 4, rD, "id_reprogramacion int PK", "id_cita int FK", "id_solicitud int FK", "id_usuario int FK", "rol_reprograma enum", "justificada boolean", "motivo varchar", "horas_antelacion decimal", "fecha_anterior date", "hora_inicio_anterior time", "fecha_reprogramacion timestamp");

        Tabla us = g("usuarios"), cl = g("clientes"), pr = g("profesionales"), ac = g("acreditaciones_profesional"),
            ca = g("categorias_servicio"), vi = g("viviendas"), va = g("valoraciones"), so = g("solicitudes_averia"),
            pe = g("presupuestos"), ci = g("citas"), pa = g("pagos"), cn = g("cancelaciones"), ad = g("adjuntos_solicitud"),
            re = g("reprogramaciones"), me = g("mensajes"), to = g("tokens_recuperacion"), no = g("notificaciones"),
            ia = g("auditoria_ia"), aa = g("auditoria_admin");

        // usuarios con las tablas de arriba: directas o por encima.
        rel("1", "0..N", "recibe", us.x, rA + 60, no.der(), rA + 60);
        rel("1", "0..N", "genera", us.der(), rA + 60, ia.x, rA + 60);
        rel("1", "0..N", "pide", us.x + 20, rA, us.x + 20, 122, to.cx(), 122, to.cx(), rA);
        rel("1", "0..N", "cancela", us.x + 60, rA, us.x + 60, 108, 30, 108, 30, cn.y + 70, cn.x, cn.y + 70);
        rel("1", "0..N", "mueve", us.x + 110, rA, us.x + 110, 108, X(5) + ANCHO + 50, 108, X(5) + ANCHO + 50, re.y + 70, re.der(), re.y + 70);
        rel("1", "0..N", "envía y recibe", us.x + 170, rA, us.x + 170, 122, me.cx(), 122, me.cx(), rA);
        rel("0..1", "0..N", "hace o recibe", us.x + 230, rA, us.x + 230, 136, aa.cx(), 136, aa.cx(), rA);
        // usuarios hacia abajo.
        rel("1", "0..1", "es", us.x + 40, us.fondo(), us.x + 40, 430, cl.cx(), 430, cl.cx(), rB);
        rel("0..1", "0..N", "revisa", us.x + 240, us.fondo(), us.x + 240, 425, ac.x + 60, 425, ac.x + 60, rB);
        rel("1", "0..1", "es", us.x + 180, us.fondo(), us.x + 180, 447, pr.cx(), 447, pr.cx(), rB);
        // Fila de en medio.
        rel("1", "0..N", "solicita", pr.der(), rB + 120, ac.x, rB + 120);
        rel("1", "0..N", "exige", ca.x, ca.y + 80, ac.der(), ca.y + 80);
        rel("1", "0..N", "clasifica", ca.cx(), ca.fondo(), ca.cx(), 745, so.x + 250, 745, so.x + 250, rC);
        rel("1", "0..N", "contiene", so.x + 280, rC, so.x + 280, 775, X(4) + ANCHO + 75, 775, X(4) + ANCHO + 75, me.fondo() - 20, me.x, me.fondo() - 20);
        rel("1", "0..N", "reserva", cl.x + 220, cl.fondo(), cl.x + 220, 760, ci.x + 60, 760, ci.x + 60, rC);
        rel("1", "0..N", "publica", cl.x + 260, cl.fondo(), cl.x + 260, 790, so.x + 60, 790, so.x + 60, rC);
        rel("1", "0..N", "posee", cl.x + 60, cl.fondo(), cl.x + 60, 800, vi.cx(), 800, vi.cx(), rC);
        rel("1", "0..N", "escribe", cl.x + 150, cl.fondo(), cl.x + 150, rC);
        rel("1", "0..N", "emite", pr.cx(), pr.fondo(), pr.cx(), rC);
        rel("1", "0..N", "recibe", pr.x + 40, pr.fondo(), pr.x + 40, 818, va.x + 250, 818, va.x + 250, rC);
        rel("1", "0..N", "atiende", pr.x + 260, pr.fondo(), pr.x + 260, 805, ci.cx(), 805, ci.cx(), rC);
        // Fila de abajo.
        rel("1", "0..1", "recibe", so.x, rC + 60, va.der(), rC + 60);
        rel("1", "0..N", "recibe", so.der(), rC + 60, pe.x, rC + 60);
        rel("1", "0..1", "genera", pe.der(), rC + 60, ci.x, rC + 60);
        rel("1", "0..N", "tiene", vi.cx(), vi.fondo(), vi.cx(), 1085, so.x, 1085);
        rel("1", "0..1", "genera", pe.der(), 1120, pa.x, 1120);
        rel("1", "0..N", "registra", so.x + 40, so.fondo(), so.x + 40, 1225, cn.cx(), 1225, cn.cx(), rD);
        rel("1", "0..N", "lleva", so.x + 120, so.fondo(), so.x + 120, 1250, ad.cx(), 1250, ad.cx(), rD);
        rel("1", "0..N", "registra", so.x + 260, so.fondo(), so.x + 260, 1240, re.x + 230, 1240, re.x + 230, rD);
        rel("1", "0..N", "cambia", ci.x + 80, ci.fondo(), ci.x + 80, rD);

        int ancho = (int) (X(5) + ANCHO + 90), alto = 0;
        for (Tabla x : T.values()) alto = (int) Math.max(alto, x.fondo());
        alto += 70;
        BufferedImage img = new BufferedImage(ancho * ESCALA, alto * ESCALA, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.scale(ESCALA, ESCALA);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, ancho, alto);
        g.setColor(Color.BLACK);
        g.setFont(new Font("Arial", Font.BOLD, 24));
        g.drawString("LocalRepair · Diagrama entidad relación (19 tablas)", X0, 45);
        g.setFont(new Font("Arial", Font.PLAIN, 13));
        g.setColor(new Color(0x444444));
        g.drawString("PK clave primaria · FK clave foránea · UK valor único · La cardinalidad de cada línea va junto a la tabla a la que se refiere", X0, 70);

        Color[] colores = {new Color(0x2563EB), new Color(0x059669), new Color(0xD97706), new Color(0x7C3AED),
            new Color(0xDC2626), new Color(0x0891B2), new Color(0x4D7C0F), new Color(0xBE185D)};
        int i = 0;
        List<Runnable> etiquetas = new ArrayList<>();
        for (Rel r : R) {
            Color c = colores[i++ % colores.length];
            linea(g, r, c, etiquetas);
        }
        for (Tabla x : T.values()) caja(g, x);
        etiquetas.forEach(Runnable::run);
        g.setColor(new Color(0x666666));
        g.setFont(new Font("Arial", Font.PLAIN, 12));
        g.drawString("Generado a partir de db/schema/01_schema.sql", X0, alto - 22);
        g.dispose();
        ImageIO.write(img, "png", new File(a[0]));
        System.out.println("Imagen " + img.getWidth() + "x" + img.getHeight());
    }

    static void caja(Graphics2D g, Tabla t) {
        RoundRectangle2D f = new RoundRectangle2D.Double(t.x(), t.y(), ANCHO, t.alto(), 10, 10);
        g.setColor(Color.WHITE);
        g.fill(f);
        g.setColor(new Color(0x1E293B));
        g.fill(new RoundRectangle2D.Double(t.x(), t.y(), ANCHO, CABECERA, 10, 10));
        g.fillRect((int) t.x(), (int) t.y() + CABECERA - 10, ANCHO, 10);
        g.setStroke(new BasicStroke(1.5f));
        g.draw(f);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 15));
        g.drawString(t.nombre(), (int) t.x() + 12, (int) t.y() + 23);
        int y = (int) t.y() + CABECERA + 17;
        for (Col c : t.cols()) {
            boolean pk = c.clave().contains("PK");
            g.setFont(new Font("Arial", pk ? Font.BOLD : Font.PLAIN, 13));
            g.setColor(Color.BLACK);
            g.drawString(c.nombre(), (int) t.x() + 12, y);
            g.setFont(new Font("Arial", Font.PLAIN, 12));
            g.setColor(new Color(0x555555));
            g.drawString(c.tipo(), (int) t.x() + 190, y);
            if (!c.clave().isEmpty()) {
                g.setFont(new Font("Arial", Font.BOLD, 11));
                g.setColor(pk ? new Color(0xB45309) : new Color(0x2563EB));
                g.drawString(c.clave().replace(",", " "), (int) t.x() + 252, y);
            }
            y += FILA;
        }
    }

    static void linea(Graphics2D g, Rel r, Color c, List<Runnable> etiquetas) {
        List<Point2D> pts = r.puntos();
        Path2D camino = new Path2D.Double();
        camino.moveTo(pts.get(0).getX(), pts.get(0).getY());
        for (int i = 1; i < pts.size(); i++) camino.lineTo(pts.get(i).getX(), pts.get(i).getY());
        g.setColor(c);
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(camino);
        Point2D a0 = pts.get(0), a1 = pts.get(1);
        Point2D b0 = pts.get(pts.size() - 1), b1 = pts.get(pts.size() - 2);
        // Tramo más largo para el verbo.
        int largo = 0;
        double max = -1;
        for (int i = 0; i + 1 < pts.size(); i++) {
            double d = pts.get(i).distance(pts.get(i + 1));
            if (d > max) { max = d; largo = i; }
        }
        Point2D m0 = pts.get(largo), m1 = pts.get(largo + 1);
        double mx = (m0.getX() + m1.getX()) / 2, my = (m0.getY() + m1.getY()) / 2;
        etiquetas.add(() -> {
            caja(g, a0, a1, r.cardA(), c);
            caja(g, b0, b1, r.cardB(), c);
            g.setFont(new Font("Arial", Font.ITALIC, 12));
            FontMetrics fm = g.getFontMetrics();
            int w = fm.stringWidth(r.verbo());
            g.setColor(Color.WHITE);
            g.fillRect((int) mx - w / 2 - 3, (int) my - 11, w + 6, 15);
            g.setColor(c.darker());
            g.drawString(r.verbo(), (int) mx - w / 2, (int) my);
        });
    }

    // Cardinalidad a 20 px del extremo, sobre la línea.
    static void caja(Graphics2D g, Point2D desde, Point2D hacia, String texto, Color c) {
        double dx = hacia.getX() - desde.getX(), dy = hacia.getY() - desde.getY();
        double len = Math.hypot(dx, dy);
        double paso = Math.min(20, len / 2);
        double x = desde.getX() + dx / len * paso, y = desde.getY() + dy / len * paso;
        g.setFont(new Font("Arial", Font.BOLD, 12));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(texto);
        g.setColor(Color.WHITE);
        g.fillRoundRect((int) x - w / 2 - 4, (int) y - 9, w + 8, 17, 6, 6);
        g.setColor(c);
        g.drawRoundRect((int) x - w / 2 - 4, (int) y - 9, w + 8, 17, 6, 6);
        g.drawString(texto, (int) x - w / 2, (int) y + 4);
    }
}
