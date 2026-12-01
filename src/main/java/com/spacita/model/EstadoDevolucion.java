package com.spacita.model;

/** SOLICITADA (Caja) → APROBADA o RECHAZADA (Gerencia) → ENTREGADA (Caja, solo si fue aprobada). */
public enum EstadoDevolucion {
    SOLICITADA("Pendiente de autorización", "text-bg-warning"),
    APROBADA("Autorizada", "text-bg-primary"),
    RECHAZADA("Rechazada", "text-bg-secondary"),
    ENTREGADA("Entregada", "text-bg-success");

    private final String etiqueta;
    private final String color;
    EstadoDevolucion(String etiqueta, String color) { this.etiqueta = etiqueta; this.color = color; }
    public String getEtiqueta() { return etiqueta; }
    public String getColor() { return color; }
}
