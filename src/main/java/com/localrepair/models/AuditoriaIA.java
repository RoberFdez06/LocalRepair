package com.localrepair.models;

import java.time.LocalDateTime;
import com.localrepair.enums.TipoOperacionIA;

public class AuditoriaIA {
    private int idAuditoria;
    private int idUsuario;
    private TipoOperacionIA tipoOperacion;
    private String promptAnonimizado;
    private String respuestaIa;
    // Hasta que el usuario decide, la sugerencia no cuenta como aceptada (RF-27).
    private boolean aceptadoPorUsuario = false;
    private Integer latenciaMs;
    private LocalDateTime fechaRegistro;

    public int getIdAuditoria() {
        return idAuditoria;
    }

    public void setIdAuditoria(int idAuditoria) {
        this.idAuditoria = idAuditoria;
    }

    public int getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(int idUsuario) {
        this.idUsuario = idUsuario;
    }

    public TipoOperacionIA getTipoOperacion() {
        return tipoOperacion;
    }

    public void setTipoOperacion(TipoOperacionIA tipoOperacion) {
        this.tipoOperacion = tipoOperacion;
    }

    public String getPromptAnonimizado() {
        return promptAnonimizado;
    }

    public void setPromptAnonimizado(String promptAnonimizado) {
        this.promptAnonimizado = promptAnonimizado;
    }

    public String getRespuestaIa() {
        return respuestaIa;
    }

    public void setRespuestaIa(String respuestaIa) {
        this.respuestaIa = respuestaIa;
    }

    public boolean isAceptadoPorUsuario() {
        return aceptadoPorUsuario;
    }

    public void setAceptadoPorUsuario(boolean aceptadoPorUsuario) {
        this.aceptadoPorUsuario = aceptadoPorUsuario;
    }

    public Integer getLatenciaMs() {
        return latenciaMs;
    }

    public void setLatenciaMs(Integer latenciaMs) {
        this.latenciaMs = latenciaMs;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }
}
