package com.spacita.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "tarifas",
        uniqueConstraints = @UniqueConstraint(name = "uq_tarifa", columnNames = {"servicio_id", "franja"}))
public class Tarifa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "servicio_id")
    private Servicio servicio;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Franja franja;
    @Column(nullable = false)
    private BigDecimal valor;

    public Tarifa() {}
    public Tarifa(Servicio servicio, Franja franja, BigDecimal valor) {
        this.servicio = servicio; this.franja = franja; this.valor = valor;
    }

    public Long getId() { return id; }
    public Servicio getServicio() { return servicio; }
    public void setServicio(Servicio servicio) { this.servicio = servicio; }
    public Franja getFranja() { return franja; }
    public void setFranja(Franja franja) { this.franja = franja; }
    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }
}
