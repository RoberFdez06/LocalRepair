package com.localrepair.models;

import java.math.BigDecimal;

public class CategoriaServicio {
    private int idCategoria;
    private String nombreCategoria;
    private String descripcion;
    private BigDecimal porcentajeComision;
    private boolean requiereLicencia;

    public int getIdCategoria() {
        return idCategoria;
    }

    public void setIdCategoria(int idCategoria) {
        this.idCategoria = idCategoria;
    }

    public String getNombreCategoria() {
        return nombreCategoria;
    }

    public void setNombreCategoria(String nombreCategoria) {
        this.nombreCategoria = nombreCategoria;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public BigDecimal getPorcentajeComision() {
        return porcentajeComision;
    }

    public void setPorcentajeComision(BigDecimal porcentajeComision) {
        this.porcentajeComision = porcentajeComision;
    }

    public boolean isRequiereLicencia() {
        return requiereLicencia;
    }

    public void setRequiereLicencia(boolean requiereLicencia) {
        this.requiereLicencia = requiereLicencia;
    }
}
