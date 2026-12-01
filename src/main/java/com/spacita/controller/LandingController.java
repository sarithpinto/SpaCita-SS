package com.spacita.controller;

import com.spacita.model.EstadoCabina;
import com.spacita.model.EstadoTerapeuta;
import com.spacita.model.Franja;
import com.spacita.repository.CabinaRepository;
import com.spacita.repository.ServicioRepository;
import com.spacita.repository.TerapeutaRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Página pública de presentación del spa (landing page). */
@Controller
public class LandingController {

    private final ServicioRepository servicios;
    private final TerapeutaRepository terapeutas;
    private final CabinaRepository cabinas;

    public LandingController(ServicioRepository servicios, TerapeutaRepository terapeutas, CabinaRepository cabinas) {
        this.servicios = servicios;
        this.terapeutas = terapeutas;
        this.cabinas = cabinas;
    }

    @GetMapping("/")
    public String landing(Authentication auth, Model model) {
        model.addAttribute("logueado", auth != null && auth.isAuthenticated()
                && !(auth instanceof AnonymousAuthenticationToken));
        model.addAttribute("servicios", servicios.findByActivoTrueOrderByNombre());
        model.addAttribute("franja", Franja.ENTRE_SEMANA);
        model.addAttribute("nTerapeutas", terapeutas.findAllByOrderByNombre().stream()
                .filter(t -> t.getEstado() == EstadoTerapeuta.ACTIVA).count());
        model.addAttribute("nCabinas", cabinas.findByEstadoOrderByNombre(EstadoCabina.DISPONIBLE).size());
        return "landing";
    }
}
