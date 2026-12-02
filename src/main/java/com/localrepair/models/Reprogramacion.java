package com.localrepair.models;

import com.localrepair.enums.RolUsuario;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

// Un cambio de fecha de una cita (CU-11). Guarda dónde estaba la cita antes y quién la movió.
// justificada y motivo solo los rellena el técnico cuando mueve la cita con menos de 24 horas (RF-18).
public class Reprogramacion {
    private int idReprogramacion;
    private int idCita;
    private int idSolicitud;
    private int idUsuario;
    private RolUsuario rolReprograma;
    private boolean justificada;
    private String motivo;
    private BigDecimal horasAntelacion;
    private LocalDate fechaAnterior;
    private LocalTime horaInicioAnterior;
    private LocalDateTime fechaReprogramacion;

    public int getIdReprogramacion() {
        return idReprogramacion;
    }

    public void setIdReprogramacion(int idReprogramacion) {
        this.idReprogramacion = idReprogramacion;
    }

    public int getIdCita() {
        return idCita;
    }

    public void setIdCita(int idCita) {
        this.idCita = idCita;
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

    public RolUsuario getRolReprograma() {
        return rolReprograma;
    }

    public void setRolReprograma(RolUsuario rolReprograma) {
        this.rolReprograma = rolReprograma;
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

    public LocalDate getFechaAnterior() {
        return fechaAnterior;
    }

    public void setFechaAnterior(LocalDate fechaAnterior) {
        this.fechaAnterior = fechaAnterior;
    }

    public LocalTime getHoraInicioAnterior() {
        return horaInicioAnterior;
    }

    public void setHoraInicioAnterior(LocalTime horaInicioAnterior) {
        this.horaInicioAnterior = horaInicioAnterior;
    }

    public LocalDateTime getFechaReprogramacion() {
        return fechaReprogramacion;
    }

    public void setFechaReprogramacion(LocalDateTime fechaReprogramacion) {
        this.fechaReprogramacion = fechaReprogramacion;
    }
}
