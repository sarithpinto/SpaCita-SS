package com.spacita.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Registro de operaciones. Solo se inserta: no hay métodos para editar ni borrar. */
@Entity
@Table(name = "bitacora")
public class Bitacora {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "fecha_hora", nullable = false, updatable = false)
    private LocalDateTime fechaHora;
    @Column(nullable = false, updatable = false)
    private String usuario;
    @Column(nullable = false, updatable = false)
    private String accion;
    @Column(updatable = false, length = 500)
    private String detalle;
    @Column(nullable = false, updatable = false)
    private String resultado;

    protected Bitacora() {}

    public Bitacora(String usuario, String accion, String detalle, String resultado) {
        this.fechaHora = LocalDateTime.now();
        this.usuario = usuario;
        this.accion = accion;
        this.detalle = detalle != null && detalle.length() > 500 ? detalle.substring(0, 500) : detalle;
        this.resultado = resultado;
    }

    public Long getId() { return id; }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public String getUsuario() { return usuario; }
    public String getAccion() { return accion; }
    public String getDetalle() { return detalle; }
    public String getResultado() { return resultado; }
}
