package com.localrepair.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

// Lee config.properties; si no existe usa config.properties.example.
// Cada clave se puede sustituir por una variable de entorno (db.url -> DB_URL).
public final class AppConfig {
    private static final String RUTA = "config/config.properties";
    private static final String RUTA_EJEMPLO = "config/config.properties.example";
    private static final Properties PROPS = cargar();

    private AppConfig() {
    }

    private static Properties cargar() {
        Properties p = new Properties();
        // Primero el archivo real junto a la aplicación (no va dentro del jar ni del repositorio).
        Path externo = Path.of(RUTA);
        if (Files.isRegularFile(externo)) {
            try (InputStream in = Files.newInputStream(externo)) {
                p.load(in);
                return p;
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo leer la configuración: " + RUTA, e);
            }
        }
        System.getLogger(AppConfig.class.getName()).log(System.Logger.Level.WARNING,
            "No existe config/config.properties: se usan los valores de ejemplo.");
        for (String ruta : new String[] {RUTA_EJEMPLO}) {
            try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream(ruta)) {
                if (in != null) {
                    p.load(in);
                    return p;
                }
            } catch (IOException e) {
                throw new IllegalStateException("No se pudo leer la configuración: " + ruta, e);
            }
        }
        return p;
    }

    public static String get(String clave, String porDefecto) {
        String entorno = System.getenv(clave.replace('.', '_').toUpperCase());
        if (entorno != null && !entorno.isBlank()) {
            return entorno;
        }
        return PROPS.getProperty(clave, porDefecto);
    }

    public static int getInt(String clave, int porDefecto) {
        try {
            return Integer.parseInt(get(clave, String.valueOf(porDefecto)).trim());
        } catch (NumberFormatException e) {
            return porDefecto;
        }
    }

    public static String getDbUrl() {
        return get("db.url", "");
    }

    public static String getDbUser() {
        return get("db.user", "");
    }

    public static String getDbPassword() {
        return get("db.password", "");
    }

    public static String getAiProvider() {
        return get("ai.provider", "none");
    }

    public static String getAiBaseUrl() {
        return get("ai.baseUrl", "");
    }

    public static String getAiApiKey() {
        return get("ai.apiKey", "");
    }

    public static int getAiTimeoutSeconds() {
        return getInt("ai.timeoutSeconds", 5);
    }

    public static String getUploadsDir() {
        return get("uploads.dir", "uploads");
    }

    public static int getUploadsMaxMb() {
        return getInt("uploads.maxMb", 10);
    }
}
