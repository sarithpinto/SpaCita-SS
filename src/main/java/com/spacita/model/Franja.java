package com.spacita.model;

public enum Franja {
    ENTRE_SEMANA("Entre semana"), FIN_DE_SEMANA("Fin de semana"), FESTIVO("Festivo");

    private final String etiqueta;
    Franja(String etiqueta) { this.etiqueta = etiqueta; }
    public String getEtiqueta() { return etiqueta; }
}
