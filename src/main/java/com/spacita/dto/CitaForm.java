package com.spacita.dto;

import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

/** Datos para agendar una cita. Si no se elige cabina, el sistema asigna la primera libre. */
public class CitaForm {

    private Long clienteId;   // en "Mis citas" lo pone el sistema con el cliente de la sesión

    @NotNull(message = "Elige el servicio")
    private Long servicioId;

    @NotNull(message = "Elige la fecha")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @NotNull(message = "Elige la terapeuta")
    private Long terapeutaId;

    @NotNull(message = "Elige la hora")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaInicio;

    private Long cabinaId;

    public Long getClienteId() { return clienteId; }
    public void setClienteId(Long clienteId) { this.clienteId = clienteId; }
    public Long getServicioId() { return servicioId; }
    public void setServicioId(Long servicioId) { this.servicioId = servicioId; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public Long getTerapeutaId() { return terapeutaId; }
    public void setTerapeutaId(Long terapeutaId) { this.terapeutaId = terapeutaId; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }
    public Long getCabinaId() { return cabinaId; }
    public void setCabinaId(Long cabinaId) { this.cabinaId = cabinaId; }
}
