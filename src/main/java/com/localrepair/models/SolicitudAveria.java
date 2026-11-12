package com.localrepair.models;

import java.time.LocalDateTime;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.NivelUrgencia;
import com.localrepair.exceptions.InvalidStateTransitionException;

public class SolicitudAveria {
    private int idSolicitud;
    private int idCliente;
    private int idVivienda;
    private int idCategoria;
    private String titulo;
    private String descripcion;
    private NivelUrgencia urgencia;
    private EstadoSolicitud estado = EstadoSolicitud.SOLICITUD_ABIERTA;
    private LocalDateTime fechaCreacion;
    private LocalDateTime fechaActualizacion;

    public void transicionarEstado(EstadoSolicitud nuevoEstado) {
        if (!estado.puedeIrA(nuevoEstado)) {
            throw new InvalidStateTransitionException(
                "Transición no permitida: de " + estado + " a " + nuevoEstado);
        }
        this.estado = nuevoEstado;
        this.fechaActualizacion = LocalDateTime.now();
    }

    // Solo se puede editar mientras nadie ha presupuestado.
    public boolean esEditable() {
        return estado == EstadoSolicitud.SOLICITUD_ABIERTA;
    }

    public int getIdSolicitud() {
        return idSolicitud;
    }

    public void setIdSolicitud(int idSolicitud) {
        this.idSolicitud = idSolicitud;
    }

    public int getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(int idCliente) {
        this.idCliente = idCliente;
    }

    public int getIdVivienda() {
        return idVivienda;
    }

    public void setIdVivienda(int idVivienda) {
        this.idVivienda = idVivienda;
    }

    public int getIdCategoria() {
        return idCategoria;
    }

    public void setIdCategoria(int idCategoria) {
        this.idCategoria = idCategoria;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public NivelUrgencia getUrgencia() {
        return urgencia;
    }

    public void setUrgencia(NivelUrgencia urgencia) {
        this.urgencia = urgencia;
    }

    public EstadoSolicitud getEstado() {
        return estado;
    }

    public void setEstado(EstadoSolicitud estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(LocalDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }
}
