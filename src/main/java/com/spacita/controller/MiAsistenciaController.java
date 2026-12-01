package com.spacita.controller;

import com.spacita.excepcion.ReglaNegocioException;
import com.spacita.model.Asistencia;
import com.spacita.model.EstadoAsistencia;
import com.spacita.model.Terapeuta;
import com.spacita.model.Usuario;
import com.spacita.repository.AsistenciaRepository;
import com.spacita.repository.BitacoraRepository;
import com.spacita.repository.TerapeutaRepository;
import com.spacita.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

/** Cada empleado marca su propia entrada y salida. */
@Controller
@RequestMapping("/mi-asistencia")
public class MiAsistenciaController {

    private final AsistenciaRepository asistencias;
    private final TerapeutaRepository terapeutas;
    private final UsuarioRepository usuarios;
    private final BitacoraRepository bitacora;
    private final Clock reloj;
    private final LocalTime horaEntradaGeneral;
    private final int toleranciaMin;

    public MiAsistenciaController(AsistenciaRepository asistencias, TerapeutaRepository terapeutas,
                                  UsuarioRepository usuarios, BitacoraRepository bitacora, Clock reloj,
                                  @Value("${spacita.asistencia.hora-entrada:08:00}") String horaEntrada,
                                  @Value("${spacita.asistencia.tolerancia-min:10}") int toleranciaMin) {
        this.asistencias = asistencias;
        this.terapeutas = terapeutas;
        this.usuarios = usuarios;
        this.bitacora = bitacora;
        this.reloj = reloj;
        this.horaEntradaGeneral = LocalTime.parse(horaEntrada);
        this.toleranciaMin = toleranciaMin;
    }

    @GetMapping
    public String ver(Authentication auth, Model model) {
        Usuario u = yo(auth);
        model.addAttribute("hoyReg", asistencias.findByUsuarioAndFecha(u, LocalDate.now(reloj)).orElse(null));
        model.addAttribute("recientes", asistencias.findTop10ByUsuarioOrderByFechaDesc(u));
        model.addAttribute("horaEsperada", horaEsperada(u));
        return "asistencias/mia";
    }

    @PostMapping("/entrada")
    @Transactional
    public String entrada(Authentication auth, RedirectAttributes ra) {
        Usuario u = yo(auth);
        LocalDate hoy = LocalDate.now(reloj);
        if (asistencias.findByUsuarioAndFecha(u, hoy).isPresent()) {
            bitacora.rechazo("MARCAR_ENTRADA", "Ya existe registro para " + hoy);
            ra.addFlashAttribute("error", "Ya registraste tu asistencia de hoy");
            return "redirect:/mi-asistencia";
        }
        LocalTime ahora = LocalTime.now(reloj).truncatedTo(ChronoUnit.MINUTES);
        Asistencia a = new Asistencia();
        a.setUsuario(u);
        a.setFecha(hoy);
        a.setHoraEntrada(ahora);
        a.setEstado(ahora.isAfter(horaEsperada(u).plusMinutes(toleranciaMin))
                ? EstadoAsistencia.TARDE : EstadoAsistencia.PRESENTE);
        a.setRegistradoPor(u);
        asistencias.save(a);
        bitacora.exito("MARCAR_ENTRADA", a.getEstado() + " a las " + ahora);
        ra.addFlashAttribute("ok", "Entrada registrada a las " + a.getHoraEntrada() + " (" + a.getEstado() + ")");
        return "redirect:/mi-asistencia";
    }

    @PostMapping("/salida")
    @Transactional
    public String salida(Authentication auth, RedirectAttributes ra) {
        try {
            Asistencia a = asistencias.findByUsuarioAndFecha(yo(auth), LocalDate.now(reloj))
                    .orElseThrow(() -> new ReglaNegocioException("Primero debes marcar la entrada"));
            if (a.getHoraEntrada() == null) throw new ReglaNegocioException("Hoy estás registrada como " + a.getEstado());
            if (a.getHoraSalida() != null) throw new ReglaNegocioException("Ya marcaste la salida de hoy");
            LocalTime ahora = LocalTime.now(reloj).truncatedTo(ChronoUnit.MINUTES);
            if (!ahora.isAfter(a.getHoraEntrada())) throw new ReglaNegocioException("La salida debe ser posterior a la entrada");
            a.setHoraSalida(ahora);
            asistencias.save(a);
            bitacora.exito("MARCAR_SALIDA", "Salida a las " + ahora);
            ra.addFlashAttribute("ok", "Salida registrada a las " + a.getHoraSalida());
        } catch (ReglaNegocioException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/mi-asistencia";
    }

    /** Las terapeutas entran a la hora de su horario laboral; el resto, a la hora general. */
    private LocalTime horaEsperada(Usuario u) {
        return terapeutas.findByUsuario(u).map(Terapeuta::getHoraInicio).orElse(horaEntradaGeneral);
    }

    private Usuario yo(Authentication auth) {
        return usuarios.findByCorreoIgnoreCase(auth.getName()).orElseThrow();
    }
}
