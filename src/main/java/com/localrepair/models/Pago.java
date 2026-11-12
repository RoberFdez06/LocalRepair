package com.localrepair.models;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.localrepair.enums.EstadoPago;

public class Pago {
    private int idPago;
    private int idPresupuesto;
    private BigDecimal importeBruto;
    private BigDecimal comisionRetenida;
    private BigDecimal importeNetoProfesional;
    private EstadoPago estado = EstadoPago.RETENIDO;
    private BigDecimal importeReembolsado = BigDecimal.ZERO;
    private LocalDateTime fechaPago;

    public BigDecimal getImporteReembolsado() {
        return importeReembolsado;
    }

    public void setImporteReembolsado(BigDecimal importeReembolsado) {
        this.importeReembolsado = importeReembolsado;
    }

    public int getIdPago() {
        return idPago;
    }

    public void setIdPago(int idPago) {
        this.idPago = idPago;
    }

    public int getIdPresupuesto() {
        return idPresupuesto;
    }

    public void setIdPresupuesto(int idPresupuesto) {
        this.idPresupuesto = idPresupuesto;
    }

    public BigDecimal getImporteBruto() {
        return importeBruto;
    }

    public void setImporteBruto(BigDecimal importeBruto) {
        this.importeBruto = importeBruto;
    }

    public BigDecimal getComisionRetenida() {
        return comisionRetenida;
    }

    public void setComisionRetenida(BigDecimal comisionRetenida) {
        this.comisionRetenida = comisionRetenida;
    }

    public BigDecimal getImporteNetoProfesional() {
        return importeNetoProfesional;
    }

    public void setImporteNetoProfesional(BigDecimal importeNetoProfesional) {
        this.importeNetoProfesional = importeNetoProfesional;
    }

    public EstadoPago getEstado() {
        return estado;
    }

    public void setEstado(EstadoPago estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaPago() {
        return fechaPago;
    }

    public void setFechaPago(LocalDateTime fechaPago) {
        this.fechaPago = fechaPago;
    }
}
