package com.localrepair.models;

import java.time.LocalDateTime;

public class AuditoriaAdmin {
    private int idAuditoriaAdmin;
    private Integer idAdmin;
    private Integer idUsuarioAfectado;
    private String accion;
    private String motivo;
    private LocalDateTime fechaRegistro;

    public int getIdAuditoriaAdmin() {
        return idAuditoriaAdmin;
    }

    public void setIdAuditoriaAdmin(int idAuditoriaAdmin) {
        this.idAuditoriaAdmin = idAuditoriaAdmin;
    }

    public Integer getIdAdmin() {
        return idAdmin;
    }

    public void setIdAdmin(Integer idAdmin) {
        this.idAdmin = idAdmin;
    }

    public Integer getIdUsuarioAfectado() {
        return idUsuarioAfectado;
    }

    public void setIdUsuarioAfectado(Integer idUsuarioAfectado) {
        this.idUsuarioAfectado = idUsuarioAfectado;
    }

    public String getAccion() {
        return accion;
    }

    public void setAccion(String accion) {
        this.accion = accion;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }
}
