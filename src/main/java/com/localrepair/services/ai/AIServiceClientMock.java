package com.localrepair.services.ai;

import java.util.List;
import java.util.Locale;
import com.localrepair.config.AppConfig;
import com.localrepair.dto.TriajeResultadoDTO;
import com.localrepair.enums.NivelUrgencia;
import com.localrepair.exceptions.AIServiceUnavailableException;

// Mock determinista para desarrollo y pruebas locales sin clave externa (RF-19, RF-21, RF-22).
// Respeta el timeout configurado en AppConfig y anonimiza el texto con Anonimizador (RNF-02, RNF-14).
public class AIServiceClientMock implements AsistenteIA {

    private final int timeoutSeconds;

    public AIServiceClientMock() {
        this(AppConfig.getAiTimeoutSeconds());
    }

    public AIServiceClientMock(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    @Override
    public TriajeResultadoDTO triarAveria(String descripcion) {
        simularTiempoRespuesta();
        String limpio = Anonimizador.anonimizar(descripcion).toLowerCase(Locale.ROOT);

        if (limpio.isBlank()) {
            throw new AIServiceUnavailableException("Descripción vacía tras anonimización.");
        }

        if (contiene(limpio, "fuga", "agua", "grifo", "atasco", "lavabo", "cisterna", "tubo", "gotera", "humedad")) {
            NivelUrgencia urg = contiene(limpio, "fuga", "inundacion", "inundación", "reventon", "reventón")
                ? NivelUrgencia.EMERGENCIA
                : (contiene(limpio, "urgente", "atasco") ? NivelUrgencia.URGENTE_24H : NivelUrgencia.NORMAL);
            return new TriajeResultadoDTO("Fontanería", urg, List.of("Junta de estanqueidad, latiguillo o llave de paso"), true);
        }

        if (contiene(limpio, "chispa", "luz", "enchufe", "cortocircuito", "diferencial", "cuadro", "cable", "horno")) {
            NivelUrgencia urg = contiene(limpio, "cortocircuito", "fuego", "humo")
                ? NivelUrgencia.EMERGENCIA
                : (contiene(limpio, "diferencial", "sin luz", "horno") ? NivelUrgencia.URGENTE_24H : NivelUrgencia.NORMAL);
            return new TriajeResultadoDTO("Electricidad", urg, List.of("Interruptor magnetotérmico, diferencial o cableado"), true);
        }

        if (contiene(limpio, "cerradura", "llave", "puerta", "bombin", "bombín", "cerrojo")) {
            NivelUrgencia urg = contiene(limpio, "bloqueado", "atrapado", "fuera")
                ? NivelUrgencia.EMERGENCIA
                : NivelUrgencia.NORMAL;
            return new TriajeResultadoDTO("Cerrajería", urg, List.of("Bombín de seguridad antibumping o escudo"), true);
        }

        if (contiene(limpio, "aire", "caldera", "calefaccion", "calefacción", "radiador", "termostato", "frio", "frío")) {
            NivelUrgencia urg = contiene(limpio, "gas", "olor") ? NivelUrgencia.EMERGENCIA : NivelUrgencia.NORMAL;
            return new TriajeResultadoDTO("Climatización", urg, List.of("Válvula termostática o sonda de temperatura"), true);
        }

        if (contiene(limpio, "grieta", "azulejo", "suelo", "baldosa", "tabique", "techo")) {
            return new TriajeResultadoDTO("Albañilería", NivelUrgencia.NORMAL, List.of("Mortero, masilla y piezas de reposición"), true);
        }

        if (contiene(limpio, "pintar", "mancha", "pintura", "pared")) {
            return new TriajeResultadoDTO("Pintura", NivelUrgencia.NORMAL, List.of("Pintura plástica lavable y fijador antihumedad"), true);
        }

        return new TriajeResultadoDTO("Fontanería", NivelUrgencia.NORMAL, List.of("Revisión técnica in situ"), true);
    }

    @Override
    public String redactarPresupuesto(String notas) {
        simularTiempoRespuesta();
        String limpio = Anonimizador.anonimizar(notas);
        if (limpio.isBlank()) {
            throw new AIServiceUnavailableException("Notas no válidas para redacción.");
        }
        return "PROPUESTA DE INTERVENCIÓN TÉCNICA:\n\n"
            + "1. DIAGNÓSTICO PRELIMINAR:\n"
            + "- Análisis de la avería según descripción: " + limpio.trim() + ".\n\n"
            + "2. TRABAJOS A REALIZAR:\n"
            + "- Desmontaje y comprobación de elementos afectados.\n"
            + "- Sustitución/reparación de componentes deteriorados con repuestos homologados.\n"
            + "- Pruebas de funcionamiento, estanqueidad y seguridad reglamentaria.\n\n"
            + "3. GARANTÍA Y CONDICIONES:\n"
            + "- Garantía de 6 meses en mano de obra según legislación vigente.\n"
            + "- Limpieza y adecuación de la zona de trabajo tras la intervención.";
    }

    @Override
    public String consultarServiBot(String pregunta) {
        simularTiempoRespuesta();
        String limpio = Anonimizador.anonimizar(pregunta).toLowerCase(Locale.ROOT);
        if (limpio.isBlank()) {
            throw new AIServiceUnavailableException("Pregunta no válida para ServiBot.");
        }

        if (contiene(limpio, "garantia", "garantía", "plazo")) {
            return "ServiBot: Según el RDL 1/2007 y normativa de reparaciones del hogar, las reparaciones cuentan con un mínimo de 6 meses de garantía sobre la mano de obra y 3 años sobre piezas nuevas instaladas.";
        }
        if (contiene(limpio, "urgencia", "tarifa", "nocturno", "festivo")) {
            return "ServiBot: Las averías marcadas como EMERGENCIA o URGENTE_24H admiten recargo por disponibilidad inmediata, debiendo quedar desglosado en el presupuesto antes de la aceptación.";
        }
        if (contiene(limpio, "seguro", "responsabilidad", "rc")) {
            return "ServiBot: Todo profesional en LocalRepair debe mantener al corriente su póliza de Seguro de Responsabilidad Civil (RC) para responder ante cualquier daño fortuito durante la intervención.";
        }
        return "ServiBot: Para la incidencia indicada se recomienda inspección visual previa, verificación de corte de suministros y emisión de presupuesto desglosado.";
    }

    private void simularTiempoRespuesta() {
        if (timeoutSeconds <= 0) {
            throw new AIServiceUnavailableException("Timeout configurado superado.");
        }
        // Simulación rápida (50 ms) para no penalizar tests pero emular asincronía
        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AIServiceUnavailableException("Interrupción durante la consulta de IA.");
        }
    }

    private static boolean contiene(String texto, String... palabras) {
        for (String p : palabras) {
            if (texto.contains(p)) {
                return true;
            }
        }
        return false;
    }
}
