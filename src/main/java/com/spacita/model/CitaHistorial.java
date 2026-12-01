package com.spacita.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Un cambio de estado de una cita. Solo se inserta (un trigger impide editarlo o borrarlo). */
@Entity
@Table(name = "cita_historial")
public class CitaHistorial {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "cita_id", updatable = false)
    private Cita cita;
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_anterior", updatable = false)
    private EstadoCita estadoAnterior;
    @Enumerated(EnumType.STRING)
    @Column(name = "estado_nuevo", nullable = false, updatable = false)
    private EstadoCita estadoNuevo;
    @Column(nullable = false, updatable = false)
    private String usuario;
    @Column(name = "fecha_hora", nullable = false, updatable = false)
    private LocalDateTime fechaHora;
    @Column(updatable = false, length = 500)
    private String detalle;

    protected CitaHistorial() {}

    public CitaHistorial(Cita cita, EstadoCita estadoAnterior, EstadoCita estadoNuevo, String usuario,
                         LocalDateTime fechaHora, String detalle) {
        this.cita = cita;
        this.estadoAnterior = estadoAnterior;
        this.estadoNuevo = estadoNuevo;
        this.usuario = usuario;
        this.fechaHora = fechaHora;
        this.detalle = detalle != null && detalle.length() > 500 ? detalle.substring(0, 500) : detalle;
    }

    public Long getId() { return id; }
    public Cita getCita() { return cita; }
    public EstadoCita getEstadoAnterior() { return estadoAnterior; }
    public EstadoCita getEstadoNuevo() { return estadoNuevo; }
    public String getUsuario() { return usuario; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public String getDetalle() { return detalle; }
}
