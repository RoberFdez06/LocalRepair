package com.localrepair.models;

import java.util.ArrayList;
import java.util.List;

public class Cliente extends Usuario {
    private String telefono;
    private String direccionPrincipal;
    private List<Vivienda> viviendas = new ArrayList<>();

    public void agregarVivienda(Vivienda v) {
        viviendas.add(v);
    }

    public Vivienda obtenerViviendaPorId(int id) {
        for (Vivienda v : viviendas) {
            if (v.getIdVivienda() == id) {
                return v;
            }
        }
        return null;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public String getDireccionPrincipal() {
        return direccionPrincipal;
    }

    public void setDireccionPrincipal(String direccionPrincipal) {
        this.direccionPrincipal = direccionPrincipal;
    }

    public List<Vivienda> getViviendas() {
        return viviendas;
    }

    public void setViviendas(List<Vivienda> viviendas) {
        this.viviendas = viviendas;
    }
}
