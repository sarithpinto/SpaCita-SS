package com.spacita.controller;

import com.spacita.model.Cabina;
import com.spacita.model.EstadoCabina;
import com.spacita.repository.CabinaRepository;
import com.spacita.repository.BitacoraRepository;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cabinas")
public class CabinaController {

    private final CabinaRepository cabinas;
    private final BitacoraRepository bitacora;

    public CabinaController(CabinaRepository cabinas, BitacoraRepository bitacora) {
        this.cabinas = cabinas;
        this.bitacora = bitacora;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("cabinas", cabinas.findAllByOrderByNombre());
        return "cabinas/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("cabina", new Cabina());
        model.addAttribute("estados", EstadoCabina.values());
        return "cabinas/form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("cabina", cabinas.findById(id).orElseThrow());
        model.addAttribute("estados", EstadoCabina.values());
        return "cabinas/form";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid @ModelAttribute("cabina") Cabina c, BindingResult br,
                          Model model, RedirectAttributes ra) {
        boolean repetida = c.getNombre() != null && (c.getId() == null ? cabinas.existsByNombreIgnoreCase(c.getNombre())
                : cabinas.existsByNombreIgnoreCaseAndIdNot(c.getNombre(), c.getId()));
        if (repetida) br.rejectValue("nombre", "dup", "Ya existe una cabina con ese nombre");
        if (br.hasErrors()) {
            model.addAttribute("estados", EstadoCabina.values());
            return "cabinas/form";
        }
        boolean nueva = c.getId() == null;
        cabinas.save(c);
        bitacora.exito(nueva ? "CREAR_CABINA" : "EDITAR_CABINA", c.getNombre() + " - " + c.getEstado());
        ra.addFlashAttribute("ok", "Cabina guardada");
        return "redirect:/cabinas";
    }

    @PostMapping("/{id}/estado")
    @Transactional
    public String cambiarEstado(@PathVariable Long id, RedirectAttributes ra) {
        Cabina c = cabinas.findById(id).orElseThrow();
        c.setEstado(c.getEstado() == EstadoCabina.DISPONIBLE ? EstadoCabina.MANTENIMIENTO : EstadoCabina.DISPONIBLE);
        bitacora.exito("CAMBIAR_ESTADO_CABINA", c.getNombre() + " -> " + c.getEstado());
        ra.addFlashAttribute("ok", c.getNombre() + " ahora está " + c.getEstado());
        return "redirect:/cabinas";
    }
}
