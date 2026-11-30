package com.localrepair.models;

import java.math.BigDecimal;
import java.math.RoundingMode;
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
    // Adelanto al técnico al empezar la obra. fechaAdelanto es null mientras no se ha enviado.
    private BigDecimal importeAdelanto = BigDecimal.ZERO;
    private LocalDateTime fechaAdelanto;
    private LocalDateTime fechaPago;

    // Mitad del neto del técnico, redondeada hacia abajo al céntimo. Con 90,01 da 45,00.
    public BigDecimal calcularAdelanto() {
        return importeNetoProfesional.divide(BigDecimal.valueOf(2), 2, RoundingMode.DOWN);
    }

    public boolean tieneAdelanto() {
        return fechaAdelanto != null;
    }

    // Lo que falta por cobrar al técnico: el neto menos el adelanto. Así siempre cuadra al céntimo.
    // Un pago antiguo sin adelanto da el neto entero.
    public BigDecimal getSegundaParte() {
        return importeNetoProfesional.subtract(importeAdelanto);
    }

    public BigDecimal getImporteAdelanto() {
        return importeAdelanto;
    }

    public void setImporteAdelanto(BigDecimal importeAdelanto) {
        this.importeAdelanto = importeAdelanto;
    }

    public LocalDateTime getFechaAdelanto() {
        return fechaAdelanto;
    }

    public void setFechaAdelanto(LocalDateTime fechaAdelanto) {
        this.fechaAdelanto = fechaAdelanto;
    }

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
