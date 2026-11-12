package com.localrepair.services.ai;

import com.localrepair.dto.TriajeResultadoDTO;
import com.localrepair.exceptions.AIServiceUnavailableException;

// Implementación sin asistente: todo pasa a modo manual (RNF-14). Se sustituirá por el cliente real.
public class AsistenteIAManual implements AsistenteIA {

    private static final String MENSAJE = "El asistente no está disponible: continúa en modo manual.";

    @Override
    public TriajeResultadoDTO triarAveria(String descripcion) {
        throw new AIServiceUnavailableException(MENSAJE);
    }

    @Override
    public String redactarPresupuesto(String notas) {
        throw new AIServiceUnavailableException(MENSAJE);
    }

    @Override
    public String consultarServiBot(String pregunta) {
        throw new AIServiceUnavailableException(MENSAJE);
    }
}
