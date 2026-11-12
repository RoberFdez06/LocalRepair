package com.localrepair.services.ai;

import com.localrepair.dto.TriajeResultadoDTO;

// Punto de enganche del asistente (RF-19, RF-21, RF-22). Si no está disponible, cada método
// lanza AIServiceUnavailableException y el servicio que llama sigue en modo manual.
public interface AsistenteIA {

    TriajeResultadoDTO triarAveria(String descripcion);

    String redactarPresupuesto(String notas);

    String consultarServiBot(String pregunta);
}
