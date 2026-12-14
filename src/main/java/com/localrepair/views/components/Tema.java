package com.localrepair.views.components;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.UIManager;

/**
 * Tema claro/oscuro con la paleta del logo: carbón (#27272A, #18181B, #D4D4D8) e índigo (#6366F1, #4338CA,
 * #A5B4FC). Los colores de estado (rojo, naranja, verde) no cambian.
 */
public final class Tema {
    // Colores base fijos (no cambian con el modo). AZUL es el acento índigo: el oscuro, para que el texto
    // blanco encima se lea bien. Se mantiene el nombre para no tocar todas las vistas.
    public static final Color AZUL = new Color(0x4338CA);
    public static final Color INDIGO = new Color(0x6366F1);
    public static final Color INDIGO_CLARO = new Color(0xA5B4FC);
    public static final Color CARBON = new Color(0x27272A);
    public static final Color CARBON_OSCURO = new Color(0x18181B);
    public static final Color CARBON_CLARO = new Color(0xD4D4D8);
    public static final Color EXITO = new Color(0x10B981);
    public static final Color BLANCO = Color.WHITE;

    /** Radio (diametro de esquina) uniforme de tarjetas, campos, insignias y bordes. */
    public static final int RADIO = 14;

    private static final List<Runnable> OYENTES = new CopyOnWriteArrayList<>();
    private static boolean oscuro;

    private Tema() {
    }

    public static void instalarClaro() {
        oscuro = false;
        aplicar();
    }

    public static void instalarOscuro() {
        oscuro = true;
        aplicar();
    }

    /** Cambia de modo y repinta todas las ventanas abiertas. */
    public static void alternar() {
        oscuro = !oscuro;
        aplicar();
        FlatLaf.updateUI();
        OYENTES.forEach(Runnable::run);
    }

    public static boolean esOscuro() {
        return oscuro;
    }

    public static String nombre() {
        return oscuro ? "Tema oscuro" : "Tema claro";
    }

    /** Avisa cuando cambia el modo (por ejemplo para actualizar un texto). */
    public static void alCambiar(Runnable oyente) {
        OYENTES.add(oyente);
    }

    private static void aplicar() {
        FlatLaf.registerCustomDefaultsSource("themes");
        FlatLaf.setGlobalExtraDefaults(cargar(oscuro ? "/themes/LocalRepairDark.properties"
            : "/themes/LocalRepair.properties"));
        if (oscuro) {
            FlatDarkLaf.setup();
        } else {
            FlatLightLaf.setup();
        }
    }

    private static Map<String, String> cargar(String recurso) {
        Map<String, String> mapa = new HashMap<>();
        try (InputStream in = Tema.class.getResourceAsStream(recurso)) {
            if (in != null) {
                Properties p = new Properties();
                p.load(in);
                p.forEach((k, v) -> mapa.put(k.toString(), v.toString().trim()));
            }
        } catch (IOException e) {
            // Sin el archivo se usan los valores por defecto de FlatLaf.
        }
        return mapa;
    }

    // Colores que dependen del modo. Se piden al pintar para que sigan al tema.
    public static Color fondo() {
        return oscuro ? CARBON_OSCURO : new Color(0xF4F4F5);
    }

    public static Color superficie() {
        return oscuro ? CARBON : Color.WHITE;
    }

    public static Color borde() {
        return oscuro ? new Color(0x3F3F46) : new Color(0xE4E4E7);
    }

    public static Color texto() {
        return oscuro ? new Color(0xF4F4F5) : CARBON_OSCURO;
    }

    public static Color textoTenue() {
        return oscuro ? new Color(0xA1A1AA) : new Color(0x71717A);
    }

    // Fondo índigo suave para selección y paso del ratón.
    public static Color azulSuave() {
        return oscuro ? new Color(0x312E81) : new Color(0xE0E7FF);
    }

    public static Color rojoUrgencia() {
        return oscuro ? new Color(0xF87171) : new Color(0xDC2626);
    }

    public static Color naranja() {
        return oscuro ? new Color(0xFBBF24) : new Color(0xD97706);
    }

    public static Color verde() {
        return oscuro ? new Color(0x34D399) : new Color(0x059669);
    }

    // Índigo para texto e iconos: el claro sobre fondo oscuro y el oscuro sobre fondo claro.
    public static Color acento() {
        return oscuro ? INDIGO_CLARO : AZUL;
    }

    public static Color gris() {
        return oscuro ? new Color(0xA1A1AA) : new Color(0x71717A);
    }

    /** Color del tema de FlatLaf para un campo (por si hace falta). */
    public static Color de(String clave, Color porDefecto) {
        Color c = UIManager.getColor(clave);
        return c != null ? c : porDefecto;
    }

    public static Color conAlfa(Color c, int alfa) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alfa);
    }
}
