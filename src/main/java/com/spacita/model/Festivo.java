package com.spacita.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "festivos")
public class Festivo {
    @Id
    private LocalDate fecha;
    @Column(nullable = false)
    private String nombre;

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
}
