package com.spacita.dto;

import com.spacita.model.TipoPiel;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ValoracionForm {

    @NotNull(message = "Elige el tipo de piel")
    private TipoPiel tipoPiel;

    @Size(max = 255, message = "Máximo 255 caracteres")
    private String alergias;

    @Size(max = 255, message = "Máximo 255 caracteres")
    private String contraindicaciones;

    @Size(max = 20, message = "Máximo 20 caracteres")
    private String presionArterial;

    @Size(max = 500, message = "Máximo 500 caracteres")
    private String observaciones;

    @NotNull(message = "Indica si el cliente es apto para el servicio")
    private Boolean apto;

    public TipoPiel getTipoPiel() { return tipoPiel; }
    public void setTipoPiel(TipoPiel tipoPiel) { this.tipoPiel = tipoPiel; }
    public String getAlergias() { return alergias; }
    public void setAlergias(String alergias) { this.alergias = alergias; }
    public String getContraindicaciones() { return contraindicaciones; }
    public void setContraindicaciones(String contraindicaciones) { this.contraindicaciones = contraindicaciones; }
    public String getPresionArterial() { return presionArterial; }
    public void setPresionArterial(String presionArterial) { this.presionArterial = presionArterial; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public Boolean getApto() { return apto; }
    public void setApto(Boolean apto) { this.apto = apto; }
}
