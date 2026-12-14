package com.localrepair.services.ai;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.localrepair.config.AppConfig;
import com.localrepair.dto.TriajeResultadoDTO;
import com.localrepair.enums.NivelUrgencia;
import com.localrepair.exceptions.AIServiceUnavailableException;

// Cliente HTTP real para la API de IA (RF-19, RF-21, RF-22). Timeout de AppConfig (5 s por defecto, RNF-14).
// Solo HTTPS (RNF-04). Cualquier fallo lanza AIServiceUnavailableException y el usuario sigue en modo manual.
public class AIServiceClient implements AsistenteIA {

    private static final Gson GSON = new Gson();

    private final String baseUrl;
    private final String apiKey;
    private final Duration timeout;
    private final HttpClient httpClient;

    public AIServiceClient() {
        this(AppConfig.getAiBaseUrl(), AppConfig.getAiApiKey(), AppConfig.getAiTimeoutSeconds());
    }

    public AIServiceClient(String baseUrl, String apiKey, int timeoutSeconds) {
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.timeout = Duration.ofSeconds(Math.max(1, timeoutSeconds));
        this.httpClient = HttpClient.newBuilder().connectTimeout(this.timeout).build();
    }

    @Override
    public TriajeResultadoDTO triarAveria(String descripcion) {
        return parsearTriaje(enviar("/triaje", "texto", descripcion));
    }

    // Comprueba cada campo antes de leerlo: una respuesta incompleta de la IA no debe acabar en un
    // NullPointerException capturado a ciegas, sino en un error claro que deja seguir en modo manual.
    static TriajeResultadoDTO parsearTriaje(String cuerpo) {
        try {
            JsonObject json = GSON.fromJson(cuerpo, JsonObject.class);
            if (json == null || !json.has("categoria") || !json.has("urgencia") || !json.has("repuestos")
                || !json.get("repuestos").isJsonArray()) {
                throw new AIServiceUnavailableException("La respuesta de la IA no tiene el formato esperado.");
            }
            NivelUrgencia urgencia = NivelUrgencia.valueOf(json.get("urgencia").getAsString());
            List<String> repuestos = new java.util.ArrayList<>();
            for (JsonElement e : json.getAsJsonArray("repuestos")) {
                repuestos.add(e.getAsString());
            }
            return new TriajeResultadoDTO(json.get("categoria").getAsString(), urgencia, repuestos, true);
        } catch (JsonParseException | IllegalArgumentException | IllegalStateException | UnsupportedOperationException e) {
            throw new AIServiceUnavailableException("La respuesta de la IA no tiene el formato esperado.", e);
        }
    }

    @Override
    public String redactarPresupuesto(String notas) {
        return enviar("/presupuesto", "notas", notas);
    }

    @Override
    public String consultarServiBot(String pregunta) {
        return enviar("/servibot", "pregunta", pregunta);
    }

    // Anonimiza el texto (RNF-02), lo manda como JSON y devuelve el cuerpo de la respuesta.
    private String enviar(String ruta, String campo, String texto) {
        if (!baseUrl.startsWith("https://")) {
            throw new AIServiceUnavailableException("La URL de la IA no está configurada o no es HTTPS.");
        }
        JsonObject payload = new JsonObject();
        payload.addProperty(campo, Anonimizador.anonimizar(texto));
        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + ruta))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .timeout(timeout)
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload)))
                .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new AIServiceUnavailableException("Error HTTP " + response.statusCode() + " del servicio de IA.");
            }
            return response.body();
        } catch (IOException e) {
            throw new AIServiceUnavailableException("Servicio de IA no accesible o tiempo de espera superado.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AIServiceUnavailableException("Consulta a la IA interrumpida.", e);
        } catch (IllegalArgumentException e) {
            throw new AIServiceUnavailableException("La URL de la IA no es válida.", e);
        }
    }
}
