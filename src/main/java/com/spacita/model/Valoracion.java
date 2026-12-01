package com.spacita.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Análisis del cliente que hace la terapeuta antes de prestar el servicio. */
@Entity
@Table(name = "valoraciones")
public class Valoracion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(optional = false)
    @JoinColumn(name = "cita_id", unique = true)
    private Cita cita;
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_piel", nullable = false)
    private TipoPiel tipoPiel;
    private String alergias;
    private String contraindicaciones;
    @Column(name = "presion_arterial")
    private String presionArterial;
    @Column(length = 500)
    private String observaciones;
    @Column(nullable = false)
    private boolean apto;
    @ManyToOne(optional = false)
    @JoinColumn(name = "registrada_por_id")
    private Usuario registradaPor;
    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Cita getCita() { return cita; }
    public void setCita(Cita cita) { this.cita = cita; }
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
    public boolean isApto() { return apto; }
    public void setApto(boolean apto) { this.apto = apto; }
    public Usuario getRegistradaPor() { return registradaPor; }
    public void setRegistradaPor(Usuario registradaPor) { this.registradaPor = registradaPor; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public void setFechaHora(LocalDateTime fechaHora) { this.fechaHora = fechaHora; }
}
