package com.spacita.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Devolución de dinero de una cita pagada: la pide Caja, la autoriza la Gerencia y la entrega Caja. */
@Entity
@Table(name = "devoluciones")
public class Devolucion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "cita_id")
    private Cita cita;
    @Column(nullable = false)
    private BigDecimal valor;
    @Column(nullable = false, length = 500)
    private String motivo;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoDevolucion estado = EstadoDevolucion.SOLICITADA;
    @ManyToOne(optional = false)
    @JoinColumn(name = "solicitada_por_id")
    private Usuario solicitadaPor;
    @Column(name = "solicitada_en", nullable = false)
    private LocalDateTime solicitadaEn;
    @ManyToOne
    @JoinColumn(name = "autorizada_por_id")
    private Usuario autorizadaPor;
    @Column(name = "autorizada_en")
    private LocalDateTime autorizadaEn;
    @Column(length = 500)
    private String comentario;
    @ManyToOne
    @JoinColumn(name = "entregada_por_id")
    private Usuario entregadaPor;
    @Column(name = "entregada_en")
    private LocalDateTime entregadaEn;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Cita getCita() { return cita; }
    public void setCita(Cita cita) { this.cita = cita; }
    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public EstadoDevolucion getEstado() { return estado; }
    public void setEstado(EstadoDevolucion estado) { this.estado = estado; }
    public Usuario getSolicitadaPor() { return solicitadaPor; }
    public void setSolicitadaPor(Usuario solicitadaPor) { this.solicitadaPor = solicitadaPor; }
    public LocalDateTime getSolicitadaEn() { return solicitadaEn; }
    public void setSolicitadaEn(LocalDateTime solicitadaEn) { this.solicitadaEn = solicitadaEn; }
    public Usuario getAutorizadaPor() { return autorizadaPor; }
    public void setAutorizadaPor(Usuario autorizadaPor) { this.autorizadaPor = autorizadaPor; }
    public LocalDateTime getAutorizadaEn() { return autorizadaEn; }
    public void setAutorizadaEn(LocalDateTime autorizadaEn) { this.autorizadaEn = autorizadaEn; }
    public String getComentario() { return comentario; }
    public void setComentario(String comentario) { this.comentario = comentario; }
    public Usuario getEntregadaPor() { return entregadaPor; }
    public void setEntregadaPor(Usuario entregadaPor) { this.entregadaPor = entregadaPor; }
    public LocalDateTime getEntregadaEn() { return entregadaEn; }
    public void setEntregadaEn(LocalDateTime entregadaEn) { this.entregadaEn = entregadaEn; }
}
