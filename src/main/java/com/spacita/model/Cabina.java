package com.spacita.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "cabinas")
public class Cabina {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotBlank(message = "El nombre es obligatorio")
    @Column(nullable = false, unique = true)
    private String nombre;
    @NotBlank(message = "El tipo es obligatorio")
    @Column(nullable = false)
    private String tipo;
    @NotNull(message = "La capacidad es obligatoria")
    @Min(value = 1, message = "La capacidad mínima es 1")
    @Column(nullable = false)
    private Integer capacidad;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoCabina estado = EstadoCabina.DISPONIBLE;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public Integer getCapacidad() { return capacidad; }
    public void setCapacidad(Integer capacidad) { this.capacidad = capacidad; }
    public EstadoCabina getEstado() { return estado; }
    public void setEstado(EstadoCabina estado) { this.estado = estado; }
}
