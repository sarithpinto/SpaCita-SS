package com.spacita.controller;

import com.spacita.repository.BitacoraRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.time.LocalDate;
import java.time.LocalTime;

/** Solo lectura: Administrador y Auditor. */
@Controller
@RequestMapping("/bitacora")
public class BitacoraController {

    private final BitacoraRepository bitacora;

    public BitacoraController(BitacoraRepository bitacora) {
        this.bitacora = bitacora;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) String usuario,
                         @RequestParam(required = false) String accion,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                         Model model) {
        LocalDate d = desde == null ? LocalDate.of(2026, 1, 1) : desde;
        LocalDate h = hasta == null ? LocalDate.of(2100, 1, 1) : hasta;
        model.addAttribute("registros", bitacora.filtrar(
                usuario == null ? "" : usuario.trim(),     // vacío = todos los usuarios
                accion == null ? "" : accion.trim(),       // vacío = todas las acciones
                d.atStartOfDay(), h.atTime(LocalTime.MAX)));
        model.addAttribute("acciones", bitacora.acciones());
        model.addAttribute("usuario", usuario);
        model.addAttribute("accion", accion);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "bitacora/lista";
    }
}
