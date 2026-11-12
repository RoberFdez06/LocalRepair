package com.localrepair.models;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.exceptions.ValidationException;

public class Presupuesto {
    private int idPresupuesto;
    private int idSolicitud;
    private int idProfesional;
    private BigDecimal horasEstimadas;
    private BigDecimal tarifaHoraAplicada;
    private BigDecimal costeMateriales = BigDecimal.ZERO;
    private BigDecimal importeTotal;
    private BigDecimal comisionPlataforma;
    private String descripcion;
    private EstadoPresupuesto estado = EstadoPresupuesto.EMITIDO;
    private LocalDateTime fechaEmision;
    private LocalDateTime fechaCaducidad;

    // RN-03: total = horas * tarifa + materiales; comision = total * porcentaje / 100.
    public void calcularTotales(BigDecimal porcentajeComision) {
        if (horasEstimadas == null || tarifaHoraAplicada == null || porcentajeComision == null) {
            throw new ValidationException("Faltan horas, tarifa o porcentaje de comisión para calcular el presupuesto.");
        }
        BigDecimal materiales = costeMateriales == null ? BigDecimal.ZERO : costeMateriales;
        this.importeTotal = horasEstimadas.multiply(tarifaHoraAplicada)
            .add(materiales)
            .setScale(2, RoundingMode.HALF_UP);
        this.comisionPlataforma = importeTotal.multiply(porcentajeComision)
            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    public boolean estaCaducado() {
        return fechaCaducidad != null && LocalDateTime.now().isAfter(fechaCaducidad);
    }

    public int getIdPresupuesto() {
        return idPresupuesto;
    }

    public void setIdPresupuesto(int idPresupuesto) {
        this.idPresupuesto = idPresupuesto;
    }

    public int getIdSolicitud() {
        return idSolicitud;
    }

    public void setIdSolicitud(int idSolicitud) {
        this.idSolicitud = idSolicitud;
    }

    public int getIdProfesional() {
        return idProfesional;
    }

    public void setIdProfesional(int idProfesional) {
        this.idProfesional = idProfesional;
    }

    public BigDecimal getHorasEstimadas() {
        return horasEstimadas;
    }

    public void setHorasEstimadas(BigDecimal horasEstimadas) {
        this.horasEstimadas = horasEstimadas;
    }

    public BigDecimal getTarifaHoraAplicada() {
        return tarifaHoraAplicada;
    }

    public void setTarifaHoraAplicada(BigDecimal tarifaHoraAplicada) {
        this.tarifaHoraAplicada = tarifaHoraAplicada;
    }

    public BigDecimal getCosteMateriales() {
        return costeMateriales;
    }

    public void setCosteMateriales(BigDecimal costeMateriales) {
        this.costeMateriales = costeMateriales;
    }

    public BigDecimal getImporteTotal() {
        return importeTotal;
    }

    public void setImporteTotal(BigDecimal importeTotal) {
        this.importeTotal = importeTotal;
    }

    public BigDecimal getComisionPlataforma() {
        return comisionPlataforma;
    }

    public void setComisionPlataforma(BigDecimal comisionPlataforma) {
        this.comisionPlataforma = comisionPlataforma;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public EstadoPresupuesto getEstado() {
        return estado;
    }

    public void setEstado(EstadoPresupuesto estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDateTime fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public LocalDateTime getFechaCaducidad() {
        return fechaCaducidad;
    }

    public void setFechaCaducidad(LocalDateTime fechaCaducidad) {
        this.fechaCaducidad = fechaCaducidad;
    }
}
