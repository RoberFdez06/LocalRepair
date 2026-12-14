package com.localrepair.services;

import java.util.logging.Level;
import java.util.logging.Logger;

import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.TriajeResultadoDTO;
import com.localrepair.enums.RolUsuario;
import com.localrepair.enums.TipoOperacionIA;
import com.localrepair.models.AuditoriaIA;
import com.localrepair.models.Usuario;
import com.localrepair.security.Rbac;
import com.localrepair.services.ai.AIServiceFactory;
import com.localrepair.services.ai.AsistenteIA;
import com.localrepair.util.Validador;

// Llamadas al asistente (RF-19 triaje, RF-21 redacción, RF-22 ServiBot) con su registro de auditoría (RF-27).
// Si el asistente no está disponible sube AIServiceUnavailableException y no se guarda nada en la auditoría;
// quien llama sigue en modo manual (RNF-14).
// El cliente de IA anonimiza el texto antes de enviarlo (RNF-02). En la auditoría no se guarda el texto del
// usuario, solo un resumen (tipo de consulta y longitud), para no guardar datos personales.
public class AsistenteService {

    private static final Logger LOG = LoggerConfig.getLogger(AsistenteService.class);
    private static final int MAX_PREGUNTA = 1000;
    private static final int MAX_RESPUESTA_GUARDADA = 4000;

    private final AsistenteIA asistente;
    private final AuditoriaIAService auditoriaIAService;

    public AsistenteService() {
        this(AIServiceFactory.crearSegunConfig(), new AuditoriaIAService());
    }

    public AsistenteService(AsistenteIA asistente) {
        this(asistente, new AuditoriaIAService());
    }

    public AsistenteService(AsistenteIA asistente, AuditoriaIAService auditoriaIAService) {
        this.asistente = asistente;
        this.auditoriaIAService = auditoriaIAService;
    }

    // CU-20: dudas del profesional sobre normativa, montaje o diagnóstico.
    public String consultarServiBot(String pregunta) {
        Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL);
        Validador.exigirTexto("pregunta", pregunta, MAX_PREGUNTA);
        long inicio = System.nanoTime();
        String respuesta = asistente.consultarServiBot(pregunta.trim());
        auditar(u, TipoOperacionIA.SERVIBOT, "Consulta a ServiBot", pregunta, respuesta, inicio);
        return respuesta;
    }

    // CU-19: convierte las notas del profesional en un texto de presupuesto formal.
    public String redactarPresupuesto(String notas) {
        Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL);
        Validador.exigirNoVacio("notas", notas);
        long inicio = System.nanoTime();
        String respuesta = asistente.redactarPresupuesto(notas);
        auditar(u, TipoOperacionIA.REDACCION_PRESUPUESTO, "Redacción de presupuesto a partir de notas", notas,
            respuesta, inicio);
        return respuesta;
    }

    // CU-17: categoría, urgencia y repuestos orientativos a partir de la descripción de la avería.
    public TriajeResultadoDTO triarAveria(String descripcion) {
        Usuario u = Rbac.exigirRol(RolUsuario.CLIENTE);
        Validador.exigirNoVacio("descripción", descripcion);
        long inicio = System.nanoTime();
        TriajeResultadoDTO resultado = asistente.triarAveria(descripcion);
        String respuesta = resultado == null ? "sin resultado"
            : "categoría " + resultado.categoria() + ", urgencia " + resultado.urgencia()
                + ", repuestos " + resultado.repuestos();
        auditar(u, TipoOperacionIA.TRIAJE, "Triaje de una avería", descripcion, respuesta, inicio);
        return resultado;
    }

    // RF-27: el usuario dice si le sirvió la última sugerencia. El triaje es del cliente, el resto del profesional.
    public void registrarDecision(TipoOperacionIA tipo, boolean aceptada) {
        Usuario u = Rbac.exigirRol(tipo == TipoOperacionIA.TRIAJE ? RolUsuario.CLIENTE : RolUsuario.PROFESIONAL);
        auditoriaIAService.registrarDecision(u.getIdUsuario(), tipo, aceptada);
    }

    // Si falla el guardado de la auditoría no se pierde la respuesta del asistente: se registra en el log.
    private void auditar(Usuario u, TipoOperacionIA tipo, String resumen, String textoUsuario, String respuesta,
                         long inicioNanos) {
        long latenciaMs = (System.nanoTime() - inicioNanos) / 1_000_000L;
        AuditoriaIA a = new AuditoriaIA();
        a.setIdUsuario(u.getIdUsuario());
        a.setTipoOperacion(tipo);
        a.setPromptAnonimizado(resumen + " (" + textoUsuario.trim().length() + " caracteres; texto no guardado)");
        String r = respuesta == null ? "" : respuesta;
        a.setRespuestaIa(r.length() > MAX_RESPUESTA_GUARDADA ? r.substring(0, MAX_RESPUESTA_GUARDADA) : r);
        a.setLatenciaMs((int) Math.min(latenciaMs, Integer.MAX_VALUE));
        try {
            auditoriaIAService.guardar(a);
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "No se pudo guardar la auditoría de IA (" + tipo + ")");
        }
    }
}
