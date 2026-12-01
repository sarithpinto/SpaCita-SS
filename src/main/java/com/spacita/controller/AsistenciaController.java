package com.spacita.controller;

import com.spacita.dto.AsistenciaForm;
import com.spacita.excepcion.ReglaNegocioException;
import com.spacita.model.Asistencia;
import com.spacita.model.EstadoAsistencia;
import com.spacita.model.Usuario;
import com.spacita.repository.AsistenciaRepository;
import com.spacita.repository.BitacoraRepository;
import com.spacita.repository.UsuarioRepository;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/** Consulta de asistencias del personal y registro/corrección manual (RRHH y Administrador). */
@Controller
@RequestMapping("/asistencias")
public class AsistenciaController {

    private static final List<String> NO_PERSONAL = List.of("CLIENTE", "AUDITOR");

    private final AsistenciaRepository asistencias;
    private final UsuarioRepository usuarios;
    private final BitacoraRepository bitacora;
    private final Clock reloj;

    public AsistenciaController(AsistenciaRepository asistencias, UsuarioRepository usuarios,
                                BitacoraRepository bitacora, Clock reloj) {
        this.asistencias = asistencias;
        this.usuarios = usuarios;
        this.bitacora = bitacora;
        this.reloj = reloj;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                         @RequestParam(required = false) Long usuarioId,
                         @RequestParam(required = false) EstadoAsistencia estado,
                         Model model) {
        LocalDate hoy = LocalDate.now(reloj);
        if (hasta == null) hasta = hoy;
        if (desde == null) desde = hasta.minusDays(7);
        var lista = asistencias.filtrar(desde, hasta, usuarioId == null ? 0 : usuarioId,
                estado == null ? List.of(EstadoAsistencia.values()) : List.of(estado));
        model.addAttribute("asistencias", lista);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("usuarioId", usuarioId);
        model.addAttribute("estado", estado);
        model.addAttribute("estados", EstadoAsistencia.values());
        model.addAttribute("personal", usuarios.findByRolNombreNotInAndActivoTrueOrderByNombre(NO_PERSONAL));
        for (EstadoAsistencia e : EstadoAsistencia.values()) {
            model.addAttribute("n" + e.name(), lista.stream().filter(a -> a.getEstado() == e).count());
        }
        return "asistencias/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        AsistenciaForm f = new AsistenciaForm();
        f.setFecha(LocalDate.now(reloj));
        model.addAttribute("form", f);
        return cargarForm(model);
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("form", AsistenciaForm.de(asistencias.findById(id).orElseThrow()));
        return cargarForm(model);
    }

    /** Registro o corrección manual por Talento humano o Administrador. */
    @PostMapping("/guardar")
    @Transactional
    public String guardar(@Valid @ModelAttribute("form") AsistenciaForm f, BindingResult br,
                          Authentication auth, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) return cargarForm(model);
        try {
            guardarManual(f, usuarios.findByCorreoIgnoreCase(auth.getName()).orElseThrow());
        } catch (ReglaNegocioException e) {
            model.addAttribute("error", e.getMessage());
            return cargarForm(model);
        }
        ra.addFlashAttribute("ok", "Asistencia guardada");
        return "redirect:/asistencias";
    }

    private void guardarManual(AsistenciaForm f, Usuario quienRegistra) {
        Usuario empleado = usuarios.findById(f.getUsuarioId())
                .orElseThrow(() -> new ReglaNegocioException("Empleado no existe"));
        if (NO_PERSONAL.contains(empleado.getRol().getNombre())) {
            throw new ReglaNegocioException("Ese usuario no pertenece al personal del spa");
        }
        if (f.getFecha().isAfter(LocalDate.now(reloj))) {
            throw new ReglaNegocioException("No se puede registrar asistencia en una fecha futura");
        }
        boolean conHoras = f.getEstado() == EstadoAsistencia.PRESENTE || f.getEstado() == EstadoAsistencia.TARDE;
        if (conHoras && f.getHoraEntrada() == null) {
            throw new ReglaNegocioException("Para PRESENTE o TARDE la hora de entrada es obligatoria");
        }
        if (conHoras && f.getHoraSalida() != null && !f.getHoraSalida().isAfter(f.getHoraEntrada())) {
            throw new ReglaNegocioException("La hora de salida debe ser posterior a la de entrada");
        }
        if (!conHoras && (f.getObservacion() == null || f.getObservacion().isBlank())) {
            throw new ReglaNegocioException("Para AUSENTE o PERMISO escribe el motivo en la observación");
        }
        Asistencia a = f.getId() != null
                ? asistencias.findById(f.getId()).orElseThrow(() -> new ReglaNegocioException("Registro no existe"))
                : asistencias.findByUsuarioAndFecha(empleado, f.getFecha()).orElse(null);
        if (a != null && f.getId() == null) {
            throw new ReglaNegocioException(empleado.getNombre() + " ya tiene asistencia el " + f.getFecha() + "; edítala");
        }
        if (a == null) a = new Asistencia();
        a.setUsuario(empleado);
        a.setFecha(f.getFecha());
        a.setEstado(f.getEstado());
        a.setHoraEntrada(conHoras ? f.getHoraEntrada() : null);
        a.setHoraSalida(conHoras ? f.getHoraSalida() : null);
        a.setObservacion(f.getObservacion());
        a.setRegistradoPor(quienRegistra);
        asistencias.save(a);
        bitacora.exito(f.getId() == null ? "REGISTRAR_ASISTENCIA" : "CORREGIR_ASISTENCIA",
                f.getEstado() + " para " + empleado.getNombre() + " el " + f.getFecha());
    }

    private String cargarForm(Model model) {
        model.addAttribute("personal", usuarios.findByRolNombreNotInAndActivoTrueOrderByNombre(NO_PERSONAL));
        model.addAttribute("estados", EstadoAsistencia.values());
        model.addAttribute("hoy", LocalDate.now(reloj));
        return "asistencias/form";
    }
}
