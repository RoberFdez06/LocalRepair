package com.localrepair.models;

import java.time.LocalDateTime;
import com.localrepair.enums.EstadoValidacion;

public class AcreditacionProfesional {
    private int idAcreditacion;
    private int idProfesional;
    private int idCategoria;
    private String numeroLicencia;
    private String documentoUrl;
    private EstadoValidacion estadoValidacion = EstadoValidacion.PENDIENTE;
    private LocalDateTime fechaSolicitud;
    private String motivoRevision;
    private Integer idAdminRevisor;
    private LocalDateTime fechaRevision;

    public int getIdAcreditacion() {
        return idAcreditacion;
    }

    public void setIdAcreditacion(int idAcreditacion) {
        this.idAcreditacion = idAcreditacion;
    }

    public int getIdProfesional() {
        return idProfesional;
    }

    public void setIdProfesional(int idProfesional) {
        this.idProfesional = idProfesional;
    }

    public int getIdCategoria() {
        return idCategoria;
    }

    public void setIdCategoria(int idCategoria) {
        this.idCategoria = idCategoria;
    }

    public String getNumeroLicencia() {
        return numeroLicencia;
    }

    public void setNumeroLicencia(String numeroLicencia) {
        this.numeroLicencia = numeroLicencia;
    }

    public String getDocumentoUrl() {
        return documentoUrl;
    }

    public void setDocumentoUrl(String documentoUrl) {
        this.documentoUrl = documentoUrl;
    }

    public EstadoValidacion getEstadoValidacion() {
        return estadoValidacion;
    }

    public void setEstadoValidacion(EstadoValidacion estadoValidacion) {
        this.estadoValidacion = estadoValidacion;
    }

    public LocalDateTime getFechaSolicitud() {
        return fechaSolicitud;
    }

    public void setFechaSolicitud(LocalDateTime fechaSolicitud) {
        this.fechaSolicitud = fechaSolicitud;
    }

    public String getMotivoRevision() {
        return motivoRevision;
    }

    public void setMotivoRevision(String motivoRevision) {
        this.motivoRevision = motivoRevision;
    }

    public Integer getIdAdminRevisor() {
        return idAdminRevisor;
    }

    public void setIdAdminRevisor(Integer idAdminRevisor) {
        this.idAdminRevisor = idAdminRevisor;
    }

    public LocalDateTime getFechaRevision() {
        return fechaRevision;
    }

    public void setFechaRevision(LocalDateTime fechaRevision) {
        this.fechaRevision = fechaRevision;
    }
}
