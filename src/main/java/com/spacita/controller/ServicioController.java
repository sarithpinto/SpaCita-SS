package com.spacita.controller;

import com.spacita.dto.ServicioForm;
import com.spacita.model.Franja;
import com.spacita.model.Servicio;
import com.spacita.model.Tarifa;
import com.spacita.repository.ServicioRepository;
import com.spacita.repository.BitacoraRepository;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;

/** HU-05: servicios con su duración y tarifa por franja. */
@Controller
@RequestMapping("/servicios")
public class ServicioController {

    private final ServicioRepository servicios;
    private final BitacoraRepository bitacora;

    public ServicioController(ServicioRepository servicios, BitacoraRepository bitacora) {
        this.servicios = servicios;
        this.bitacora = bitacora;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("servicios", servicios.findAllByOrderByNombre());
        model.addAttribute("franjas", Franja.values());
        return "servicios/lista";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("form", new ServicioForm());
        return "servicios/form";
    }

    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Long id, Model model) {
        model.addAttribute("form", ServicioForm.de(servicios.findById(id).orElseThrow()));
        return "servicios/form";
    }

    @PostMapping("/guardar")
    @Transactional
    public String guardar(@Valid @ModelAttribute("form") ServicioForm f, BindingResult br,
                          Model model, RedirectAttributes ra) {
        boolean repetido = f.getNombre() != null && (f.getId() == null
                ? servicios.existsByNombreIgnoreCase(f.getNombre().trim())
                : servicios.existsByNombreIgnoreCaseAndIdNot(f.getNombre().trim(), f.getId()));
        if (repetido) br.rejectValue("nombre", "dup", "Ya existe un servicio con ese nombre");
        if (br.hasErrors()) return "servicios/form";

        Servicio s = f.getId() == null ? new Servicio() : servicios.findById(f.getId()).orElseThrow();
        s.setNombre(f.getNombre().trim());
        s.setDescripcion(f.getDescripcion());
        s.setDuracionMin(f.getDuracionMin());
        s.setPrecioBase(f.getTarifaEntreSemana());
        fijarTarifa(s, Franja.ENTRE_SEMANA, f.getTarifaEntreSemana());
        fijarTarifa(s, Franja.FIN_DE_SEMANA, f.getTarifaFinDeSemana());
        fijarTarifa(s, Franja.FESTIVO, f.getTarifaFestivo());
        servicios.save(s);
        bitacora.exito(f.getId() == null ? "CREAR_SERVICIO" : "EDITAR_SERVICIO",
                s.getNombre() + " (" + s.getDuracionMin() + " min)");
        ra.addFlashAttribute("ok", "Servicio guardado");
        return "redirect:/servicios";
    }

    @PostMapping("/{id}/estado")
    @Transactional
    public String cambiarEstado(@PathVariable Long id, RedirectAttributes ra) {
        Servicio s = servicios.findById(id).orElseThrow();
        s.setActivo(!s.isActivo());
        bitacora.exito(s.isActivo() ? "ACTIVAR_SERVICIO" : "DESACTIVAR_SERVICIO", s.getNombre());
        ra.addFlashAttribute("ok", "Estado del servicio actualizado");
        return "redirect:/servicios";
    }

    private void fijarTarifa(Servicio s, Franja franja, BigDecimal valor) {
        s.getTarifas().stream().filter(t -> t.getFranja() == franja).findFirst()
                .ifPresentOrElse(t -> t.setValor(valor), () -> s.getTarifas().add(new Tarifa(s, franja, valor)));
    }
}
