package com.localrepair.services.ai;

import com.localrepair.config.AppConfig;

// Factoría para instanciar el proveedor de IA configurado en config.properties (RF-19, RNF-14).
public final class AIServiceFactory {

    private AIServiceFactory() {
    }

    public static AsistenteIA crearSegunConfig() {
        String provider = AppConfig.getAiProvider();
        if ("mock".equalsIgnoreCase(provider)) {
            return new AIServiceClientMock();
        }
        if ("http".equalsIgnoreCase(provider) || "api".equalsIgnoreCase(provider)) {
            return new AIServiceClient();
        }
        if ("none".equalsIgnoreCase(provider) || "manual".equalsIgnoreCase(provider)) {
            return new AsistenteIAManual();
        }
        // Por defecto en desarrollo usamos el Mock para permitir la funcionalidad completa
        return new AIServiceClientMock();
    }
}
