package com.spacita.model;

public enum TipoPiel {
    NORMAL("Normal"), SECA("Seca"), GRASA("Grasa"), MIXTA("Mixta"), SENSIBLE("Sensible");

    private final String etiqueta;
    TipoPiel(String etiqueta) { this.etiqueta = etiqueta; }
    public String getEtiqueta() { return etiqueta; }
}
