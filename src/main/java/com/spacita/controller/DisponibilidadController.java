package com.spacita.controller;

import com.spacita.dto.DisponibilidadResultado;
import com.spacita.dto.DisponibilidadResultado.TerapeutaDisponible;
import com.spacita.model.*;
import com.spacita.repository.AsistenciaRepository;
import com.spacita.repository.CabinaRepository;
import com.spacita.repository.CitaRepository;
import com.spacita.repository.FestivoRepository;
import com.spacita.repository.ServicioRepository;
import com.spacita.repository.TerapeutaRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * HU-07: consulta de disponibilidad de un servicio en una fecha.
 * Una franja está libre si la terapeuta está activa, habilitada para el servicio,
 * no tiene ausencia/permiso ese día y no tiene otra cita a esa hora (Sprint 3).
 * Si la fecha es hoy, no se muestran las horas que ya pasaron.
 */
@Controller
@RequestMapping("/disponibilidad")
public class DisponibilidadController {

    private static final List<EstadoAsistencia> NO_TRABAJA = List.of(EstadoAsistencia.AUSENTE, EstadoAsistencia.PERMISO);

    private final ServicioRepository servicios;
    private final TerapeutaRepository terapeutas;
    private final CabinaRepository cabinas;
    private final FestivoRepository festivos;
    private final AsistenciaRepository asistencias;
    private final CitaRepository citas;
    private final Clock reloj;

    public DisponibilidadController(ServicioRepository servicios, TerapeutaRepository terapeutas,
                                    CabinaRepository cabinas, FestivoRepository festivos,
                                    AsistenciaRepository asistencias, CitaRepository citas, Clock reloj) {
        this.servicios = servicios;
        this.terapeutas = terapeutas;
        this.cabinas = cabinas;
        this.festivos = festivos;
        this.asistencias = asistencias;
        this.citas = citas;
        this.reloj = reloj;
    }

    @GetMapping
    public String consultar(@RequestParam(required = false) Long servicioId,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                            Model model) {
        LocalDate hoy = LocalDate.now(reloj);
        model.addAttribute("servicios", servicios.findByActivoTrueOrderByNombre());
        model.addAttribute("servicioId", servicioId);
        model.addAttribute("fecha", fecha == null ? hoy : fecha);
        model.addAttribute("hoy", hoy);
        if (servicioId != null && fecha != null) {
            if (fecha.isBefore(hoy)) {
                model.addAttribute("error", "Solo se puede consultar desde hoy en adelante");
            } else {
                servicios.findById(servicioId).ifPresent(s -> model.addAttribute("r", calcular(s, fecha)));
            }
        }
        return "disponibilidad/consulta";
    }

    private DisponibilidadResultado calcular(Servicio servicio, LocalDate fecha) {
        Franja franja = festivos.franjaDe(fecha);
        BigDecimal valor = servicio.valorPara(franja);
        LocalTime ahora = LocalTime.now(reloj);
        boolean esHoy = fecha.equals(LocalDate.now(reloj));
        List<TerapeutaDisponible> lista = new ArrayList<>();
        for (Terapeuta t : terapeutas.findByEstadoAndServiciosIdOrderByNombre(EstadoTerapeuta.ACTIVA, servicio.getId())) {
            boolean ausente = t.getUsuario() != null
                    && asistencias.existsByUsuarioIdAndFechaAndEstadoIn(t.getUsuario().getId(), fecha, NO_TRABAJA);
            if (ausente) continue;
            List<Cita> agendadas = citas.findByTerapeutaIdAndFechaAndEstadoNotIn(t.getId(), fecha, EstadoCita.LIBERAN_HORARIO);
            List<LocalTime> horas = new ArrayList<>();
            LocalTime h = t.getHoraInicio();
            while (!h.plusMinutes(servicio.getDuracionMin()).isAfter(t.getHoraFin())) {
                LocalTime inicio = h;
                LocalTime fin = h.plusMinutes(servicio.getDuracionMin());
                boolean ocupada = agendadas.stream()
                        .anyMatch(c -> c.getHoraInicio().isBefore(fin) && c.getHoraFin().isAfter(inicio));
                boolean yaPaso = esHoy && !inicio.isAfter(ahora);
                if (!ocupada && !yaPaso) horas.add(inicio);
                h = fin;
            }
            lista.add(new TerapeutaDisponible(t, horas));
        }
        String festivo = festivos.findById(fecha).map(Festivo::getNombre).orElse(null);
        return new DisponibilidadResultado(servicio, fecha, franja, festivo, valor, lista,
                cabinas.findByEstadoOrderByNombre(EstadoCabina.DISPONIBLE));
    }
}
