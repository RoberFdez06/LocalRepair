package com.localrepair.models;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.localrepair.enums.RolUsuario;

public class Cancelacion {
    private int idCancelacion;
    private int idSolicitud;
    private int idUsuario;
    private RolUsuario rolCancela;
    private boolean justificada;
    private String motivo;
    private BigDecimal horasAntelacion;
    private BigDecimal porcentajeRetencion = BigDecimal.ZERO;
    private BigDecimal importeRetenido = BigDecimal.ZERO;
    private LocalDateTime fechaCancelacion;

    public int getIdCancelacion() {
        return idCancelacion;
    }

    public void setIdCancelacion(int idCancelacion) {
        this.idCancelacion = idCancelacion;
    }

    public int getIdSolicitud() {
        return idSolicitud;
    }

    public void setIdSolicitud(int idSolicitud) {
        this.idSolicitud = idSolicitud;
    }

    public int getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(int idUsuario) {
        this.idUsuario = idUsuario;
    }

    public RolUsuario getRolCancela() {
        return rolCancela;
    }

    public void setRolCancela(RolUsuario rolCancela) {
        this.rolCancela = rolCancela;
    }

    public boolean isJustificada() {
        return justificada;
    }

    public void setJustificada(boolean justificada) {
        this.justificada = justificada;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public BigDecimal getHorasAntelacion() {
        return horasAntelacion;
    }

    public void setHorasAntelacion(BigDecimal horasAntelacion) {
        this.horasAntelacion = horasAntelacion;
    }

    public BigDecimal getPorcentajeRetencion() {
        return porcentajeRetencion;
    }

    public void setPorcentajeRetencion(BigDecimal porcentajeRetencion) {
        this.porcentajeRetencion = porcentajeRetencion;
    }

    public BigDecimal getImporteRetenido() {
        return importeRetenido;
    }

    public void setImporteRetenido(BigDecimal importeRetenido) {
        this.importeRetenido = importeRetenido;
    }

    public LocalDateTime getFechaCancelacion() {
        return fechaCancelacion;
    }

    public void setFechaCancelacion(LocalDateTime fechaCancelacion) {
        this.fechaCancelacion = fechaCancelacion;
    }
}
