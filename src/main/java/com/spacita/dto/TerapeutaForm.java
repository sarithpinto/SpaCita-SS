package com.spacita.dto;

import com.spacita.model.EstadoTerapeuta;
import com.spacita.model.Servicio;
import com.spacita.model.Terapeuta;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class TerapeutaForm {
    private Long id;
    private Long usuarioId;
    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;
    @NotBlank(message = "El documento es obligatorio")
    @Pattern(regexp = "\\d{6,12}", message = "Entre 6 y 12 dígitos")
    private String documento;
    @Pattern(regexp = "^$|3\\d{9}", message = "Celular de 10 dígitos que empiece por 3")
    private String telefono;
    @NotNull(message = "Obligatoria")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaInicio;
    @NotNull(message = "Obligatoria")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaFin;
    @NotNull
    private EstadoTerapeuta estado = EstadoTerapeuta.ACTIVA;
    @NotEmpty(message = "Selecciona al menos un servicio habilitado")
    private List<Long> servicioIds = new ArrayList<>();

    public static TerapeutaForm de(Terapeuta t) {
        TerapeutaForm f = new TerapeutaForm();
        f.id = t.getId();
        f.usuarioId = t.getUsuario() == null ? null : t.getUsuario().getId();
        f.nombre = t.getNombre(); f.documento = t.getDocumento(); f.telefono = t.getTelefono();
        f.horaInicio = t.getHoraInicio(); f.horaFin = t.getHoraFin(); f.estado = t.getEstado();
        f.servicioIds = t.getServicios().stream().map(Servicio::getId).toList();
        return f;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }
    public LocalTime getHoraFin() { return horaFin; }
    public void setHoraFin(LocalTime horaFin) { this.horaFin = horaFin; }
    public EstadoTerapeuta getEstado() { return estado; }
    public void setEstado(EstadoTerapeuta estado) { this.estado = estado; }
    public List<Long> getServicioIds() { return servicioIds; }
    public void setServicioIds(List<Long> servicioIds) { this.servicioIds = servicioIds; }
}
