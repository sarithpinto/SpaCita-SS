package com.spacita.controller;

import com.spacita.dto.TerapeutaForm;
import com.spacita.model.EstadoTerapeuta;
import com.spacita.model.Terapeuta;
import com.spacita.model.Usuario;
import com.spacita.repository.ServicioRepository;
import com.spacita.repository.TerapeutaRepository;
import com.spacita.repository.UsuarioRepository;
import com.spacita.repository.BitacoraRepository;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/** HU-06: terapeutas con especialidades (servicios habilitados) y horario laboral. */
@Controller
@RequestMapping("/terapeutas")
public class TerapeutaController {

    private final TerapeutaRepository terapeutas;
    private final ServicioRepository servicios;
    private final UsuarioRepository usuarios;
    private final BitacoraRepository bitacora;

    public TerapeutaController(TerapeutaRepository terapeutas, ServicioRepository servicios,
                               UsuarioRepository usuarios, BitacoraRepository bitacora) {
        this.terapeutas = terapeutas;
        this.servicios = servicios;
        this.usuarios = usuarios;
        this.bitacora = bitacora;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("terapeutas", terapeutas.findAllByOrderByNombre());
        return "terapeutas/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("form", new TerapeutaForm());
        return cargarForm(model, null);
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("form", TerapeutaForm.de(terapeutas.findById(id).orElseThrow()));
        return cargarForm(model, id);
    }

    @PostMapping("/guardar")
    @Transactional
    public String guardar(@Valid @ModelAttribute("form") TerapeutaForm f, BindingResult br,
                          Model model, RedirectAttributes ra) {
        if (f.getHoraInicio() != null && f.getHoraFin() != null && !f.getHoraFin().isAfter(f.getHoraInicio())) {
            br.rejectValue("horaFin", "orden", "La hora de fin debe ser posterior a la de inicio");
        }
        boolean docRepetido = f.getDocumento() != null && (f.getId() == null ? terapeutas.existsByDocumento(f.getDocumento())
                : terapeutas.existsByDocumentoAndIdNot(f.getDocumento(), f.getId()));
        if (docRepetido) br.rejectValue("documento", "dup", "Ya existe una terapeuta con ese documento");
        if (br.hasErrors()) return cargarForm(model, f.getId());

        Terapeuta t = f.getId() == null ? new Terapeuta() : terapeutas.findById(f.getId()).orElseThrow();
        t.setNombre(f.getNombre().trim());
        t.setDocumento(f.getDocumento());
        t.setTelefono(f.getTelefono());
        t.setHoraInicio(f.getHoraInicio());
        t.setHoraFin(f.getHoraFin());
        t.setEstado(f.getEstado());
        t.setUsuario(f.getUsuarioId() == null ? null : usuarios.findById(f.getUsuarioId()).orElse(null));
        t.setServicios(new HashSet<>(servicios.findAllById(f.getServicioIds())));
        terapeutas.save(t);
        bitacora.exito(f.getId() == null ? "CREAR_TERAPEUTA" : "EDITAR_TERAPEUTA",
                t.getNombre() + " habilitada para " + t.getServicios().size() + " servicio(s)");
        ra.addFlashAttribute("ok", "Terapeuta guardada");
        return "redirect:/terapeutas";
    }

    private String cargarForm(Model model, Long terapeutaId) {
        model.addAttribute("servicios", servicios.findByActivoTrueOrderByNombre());
        model.addAttribute("estados", EstadoTerapeuta.values());
        // Cuentas con rol TERAPEUTA que aún no están vinculadas (o la de esta misma terapeuta)
        List<Usuario> cuentas = usuarios.findByRolNombreOrderByNombre("TERAPEUTA").stream()
                .filter(u -> terapeutas.findByUsuario(u)
                        .map(t -> Objects.equals(t.getId(), terapeutaId)).orElse(true))
                .toList();
        model.addAttribute("cuentas", cuentas);
        return "terapeutas/form";
    }
}
