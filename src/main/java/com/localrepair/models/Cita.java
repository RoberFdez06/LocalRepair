package com.localrepair.models;

import java.time.LocalDate;
import java.time.LocalTime;
import com.localrepair.enums.EstadoCita;

public class Cita {
    private int idCita;
    private int idPresupuesto;
    private int idProfesional;
    private int idCliente;
    private LocalDate fechaIntervencion;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private EstadoCita estado = EstadoCita.PROGRAMADA;

    public int getIdCita() {
        return idCita;
    }

    public void setIdCita(int idCita) {
        this.idCita = idCita;
    }

    public int getIdPresupuesto() {
        return idPresupuesto;
    }

    public void setIdPresupuesto(int idPresupuesto) {
        this.idPresupuesto = idPresupuesto;
    }

    public int getIdProfesional() {
        return idProfesional;
    }

    public void setIdProfesional(int idProfesional) {
        this.idProfesional = idProfesional;
    }

    public int getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(int idCliente) {
        this.idCliente = idCliente;
    }

    public LocalDate getFechaIntervencion() {
        return fechaIntervencion;
    }

    public void setFechaIntervencion(LocalDate fechaIntervencion) {
        this.fechaIntervencion = fechaIntervencion;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(LocalTime horaInicio) {
        this.horaInicio = horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(LocalTime horaFin) {
        this.horaFin = horaFin;
    }

    public EstadoCita getEstado() {
        return estado;
    }

    public void setEstado(EstadoCita estado) {
        this.estado = estado;
    }
}
