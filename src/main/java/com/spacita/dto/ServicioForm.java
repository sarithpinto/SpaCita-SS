package com.spacita.dto;

import com.spacita.model.Franja;
import com.spacita.model.Servicio;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class ServicioForm {
    private Long id;
    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;
    private String descripcion;
    @NotNull(message = "La duración es obligatoria")
    @Min(value = 15, message = "Mínimo 15 minutos")
    @Max(value = 240, message = "Máximo 240 minutos")
    private Integer duracionMin;
    @NotNull(message = "Obligatorio") @Positive(message = "Debe ser mayor que 0")
    private BigDecimal tarifaEntreSemana;
    @NotNull(message = "Obligatorio") @Positive(message = "Debe ser mayor que 0")
    private BigDecimal tarifaFinDeSemana;
    @NotNull(message = "Obligatorio") @Positive(message = "Debe ser mayor que 0")
    private BigDecimal tarifaFestivo;

    public static ServicioForm de(Servicio s) {
        ServicioForm f = new ServicioForm();
        f.id = s.getId(); f.nombre = s.getNombre(); f.descripcion = s.getDescripcion();
        f.duracionMin = s.getDuracionMin();
        f.tarifaEntreSemana = s.valorPara(Franja.ENTRE_SEMANA);
        f.tarifaFinDeSemana = s.valorPara(Franja.FIN_DE_SEMANA);
        f.tarifaFestivo = s.valorPara(Franja.FESTIVO);
        return f;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public Integer getDuracionMin() { return duracionMin; }
    public void setDuracionMin(Integer duracionMin) { this.duracionMin = duracionMin; }
    public BigDecimal getTarifaEntreSemana() { return tarifaEntreSemana; }
    public void setTarifaEntreSemana(BigDecimal v) { this.tarifaEntreSemana = v; }
    public BigDecimal getTarifaFinDeSemana() { return tarifaFinDeSemana; }
    public void setTarifaFinDeSemana(BigDecimal v) { this.tarifaFinDeSemana = v; }
    public BigDecimal getTarifaFestivo() { return tarifaFestivo; }
    public void setTarifaFestivo(BigDecimal v) { this.tarifaFestivo = v; }
}
