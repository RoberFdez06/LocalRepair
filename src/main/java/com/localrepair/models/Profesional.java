package com.localrepair.models;

import java.math.BigDecimal;
import java.math.RoundingMode;
import com.localrepair.enums.EstadoCuenta;

public class Profesional extends Usuario {
    private BigDecimal tarifaHoraBase;
    private int radioCoberturaKm;
    private String codigoPostalBase;
    // Puede ser null en cuentas creadas antes de pedirlo en el registro.
    private String telefono;
    private BigDecimal puntuacionMedia = BigDecimal.ZERO;
    private EstadoCuenta estadoCuenta = EstadoCuenta.ACTIVO;
    private int cancelacionesSemana;

    public boolean estaActivo() {
        return estadoCuenta == EstadoCuenta.ACTIVO;
    }

    public void actualizarPuntuacionMedia(BigDecimal nuevaPuntuacion) {
        this.puntuacionMedia = nuevaPuntuacion.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getTarifaHoraBase() {
        return tarifaHoraBase;
    }

    public void setTarifaHoraBase(BigDecimal tarifaHoraBase) {
        this.tarifaHoraBase = tarifaHoraBase;
    }

    public int getRadioCoberturaKm() {
        return radioCoberturaKm;
    }

    public void setRadioCoberturaKm(int radioCoberturaKm) {
        this.radioCoberturaKm = radioCoberturaKm;
    }

    public String getCodigoPostalBase() {
        return codigoPostalBase;
    }

    public void setCodigoPostalBase(String codigoPostalBase) {
        this.codigoPostalBase = codigoPostalBase;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public BigDecimal getPuntuacionMedia() {
        return puntuacionMedia;
    }

    public void setPuntuacionMedia(BigDecimal puntuacionMedia) {
        this.puntuacionMedia = puntuacionMedia;
    }

    public EstadoCuenta getEstadoCuenta() {
        return estadoCuenta;
    }

    public void setEstadoCuenta(EstadoCuenta estadoCuenta) {
        this.estadoCuenta = estadoCuenta;
    }

    public int getCancelacionesSemana() {
        return cancelacionesSemana;
    }

    public void setCancelacionesSemana(int cancelacionesSemana) {
        this.cancelacionesSemana = cancelacionesSemana;
    }
}
