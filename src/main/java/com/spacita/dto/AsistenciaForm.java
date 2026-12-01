package com.spacita.dto;

import com.spacita.model.Asistencia;
import com.spacita.model.EstadoAsistencia;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import java.time.LocalTime;

public class AsistenciaForm {
    private Long id;
    @NotNull(message = "Selecciona el empleado")
    private Long usuarioId;
    @NotNull(message = "La fecha es obligatoria")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaEntrada;
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaSalida;
    @NotNull(message = "Selecciona el estado")
    private EstadoAsistencia estado;
    private String observacion;

    public static AsistenciaForm de(Asistencia a) {
        AsistenciaForm f = new AsistenciaForm();
        f.id = a.getId(); f.usuarioId = a.getUsuario().getId(); f.fecha = a.getFecha();
        f.horaEntrada = a.getHoraEntrada(); f.horaSalida = a.getHoraSalida();
        f.estado = a.getEstado(); f.observacion = a.getObservacion();
        return f;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public LocalTime getHoraEntrada() { return horaEntrada; }
    public void setHoraEntrada(LocalTime horaEntrada) { this.horaEntrada = horaEntrada; }
    public LocalTime getHoraSalida() { return horaSalida; }
    public void setHoraSalida(LocalTime horaSalida) { this.horaSalida = horaSalida; }
    public EstadoAsistencia getEstado() { return estado; }
    public void setEstado(EstadoAsistencia estado) { this.estado = estado; }
    public String getObservacion() { return observacion; }
    public void setObservacion(String observacion) { this.observacion = observacion; }
}
