package com.spacita.model;

import com.spacita.excepcion.ReglaNegocioException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "citas")
public class Cita {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;
    @ManyToOne(optional = false)
    @JoinColumn(name = "servicio_id")
    private Servicio servicio;
    @ManyToOne(optional = false)
    @JoinColumn(name = "terapeuta_id")
    private Terapeuta terapeuta;
    @ManyToOne(optional = false)
    @JoinColumn(name = "cabina_id")
    private Cabina cabina;
    @Column(nullable = false)
    private LocalDate fecha;
    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;
    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Franja franja;
    @Column(nullable = false)
    private BigDecimal valor;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoCita estado = EstadoCita.PROGRAMADA;
    @Column(name = "motivo_cancelacion")
    private String motivoCancelacion;
    @Column(name = "productos_usados", length = 500)
    private String productosUsados;
    @Column(length = 500)
    private String recomendaciones;
    @ManyToOne(optional = false)
    @JoinColumn(name = "creada_por_id")
    private Usuario creadaPor;
    @Column(name = "creada_en", nullable = false)
    private LocalDateTime creadaEn;

    /** Cambia el estado solo si la transición está permitida; devuelve el estado anterior. */
    public EstadoCita cambiarEstado(EstadoCita nuevo) {
        if (!estado.puedePasarA(nuevo)) {
            throw new ReglaNegocioException("La cita #" + id + " está " + estado.getEtiqueta().toLowerCase()
                    + " y no puede pasar a " + nuevo.getEtiqueta().toLowerCase());
        }
        EstadoCita anterior = estado;
        estado = nuevo;
        return anterior;
    }

    public String getResumen() {
        return servicio.getNombre() + " · " + cliente.getNombres() + " · " + fecha + " " + horaInicio;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public Servicio getServicio() { return servicio; }
    public void setServicio(Servicio servicio) { this.servicio = servicio; }
    public Terapeuta getTerapeuta() { return terapeuta; }
    public void setTerapeuta(Terapeuta terapeuta) { this.terapeuta = terapeuta; }
    public Cabina getCabina() { return cabina; }
    public void setCabina(Cabina cabina) { this.cabina = cabina; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }
    public LocalTime getHoraFin() { return horaFin; }
    public void setHoraFin(LocalTime horaFin) { this.horaFin = horaFin; }
    public Franja getFranja() { return franja; }
    public void setFranja(Franja franja) { this.franja = franja; }
    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }
    public EstadoCita getEstado() { return estado; }
    public void setEstado(EstadoCita estado) { this.estado = estado; }
    public String getMotivoCancelacion() { return motivoCancelacion; }
    public void setMotivoCancelacion(String motivoCancelacion) { this.motivoCancelacion = motivoCancelacion; }
    public String getProductosUsados() { return productosUsados; }
    public void setProductosUsados(String productosUsados) { this.productosUsados = productosUsados; }
    public String getRecomendaciones() { return recomendaciones; }
    public void setRecomendaciones(String recomendaciones) { this.recomendaciones = recomendaciones; }
    public Usuario getCreadaPor() { return creadaPor; }
    public void setCreadaPor(Usuario creadaPor) { this.creadaPor = creadaPor; }
    public LocalDateTime getCreadaEn() { return creadaEn; }
    public void setCreadaEn(LocalDateTime creadaEn) { this.creadaEn = creadaEn; }
}
