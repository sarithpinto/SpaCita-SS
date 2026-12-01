package com.spacita.controller;

import com.spacita.config.Permisos;
import com.spacita.dto.ValoracionForm;
import com.spacita.excepcion.ReglaNegocioException;
import com.spacita.model.*;
import com.spacita.repository.*;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Sprint 3 · Atención y valoración (el "análisis" del cliente).
 * La terapeuta ve su agenda del día, hace la valoración antes del servicio
 * (EN_SPA → EN_ATENCION o NO_APTA) y cierra la sesión con su nota (EN_ATENCION → ATENDIDA).
 * Solo la terapeuta asignada a la cita puede valorarla o cerrarla.
 * Administrador y Coordinación consultan la agenda de cualquier terapeuta.
 */
@Controller
@RequestMapping("/atencion")
public class AtencionController {

    private final CitaRepository citas;
    private final CitaHistorialRepository historial;
    private final ValoracionRepository valoraciones;
    private final TerapeutaRepository terapeutas;
    private final UsuarioRepository usuarios;
    private final BitacoraRepository bitacora;
    private final Permisos permisos;
    private final Clock reloj;

    public AtencionController(CitaRepository citas, CitaHistorialRepository historial,
                              ValoracionRepository valoraciones, TerapeutaRepository terapeutas,
                              UsuarioRepository usuarios, BitacoraRepository bitacora,
                              Permisos permisos, Clock reloj) {
        this.citas = citas;
        this.historial = historial;
        this.valoraciones = valoraciones;
        this.terapeutas = terapeutas;
        this.usuarios = usuarios;
        this.bitacora = bitacora;
        this.permisos = permisos;
        this.reloj = reloj;
    }

    @GetMapping
    public String agenda(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                         @RequestParam(required = false) Long terapeutaId,
                         Authentication auth, Model model) {
        LocalDate hoy = LocalDate.now(reloj);
        if (fecha == null) fecha = hoy;
        Terapeuta terapeuta;
        if (esTerapeuta()) {
            terapeuta = terapeutas.findByUsuario(usuario(auth)).orElse(null);
        } else {
            List<Terapeuta> todas = terapeutas.findAllByOrderByNombre();
            model.addAttribute("terapeutas", todas);
            terapeuta = terapeutaId == null ? (todas.isEmpty() ? null : todas.get(0))
                    : terapeutas.findById(terapeutaId).orElse(null);
        }
        List<Cita> lista = terapeuta == null ? List.of()
                : citas.findByTerapeutaIdAndFechaOrderByHoraInicioAsc(terapeuta.getId(), fecha);
        model.addAttribute("terapeuta", terapeuta);
        model.addAttribute("fecha", fecha);
        model.addAttribute("hoy", hoy);
        model.addAttribute("citas", lista);
        model.addAttribute("esTerapeuta", esTerapeuta());
        return "atencion/agenda";
    }

    @GetMapping("/{id}")
    public String ficha(@PathVariable Long id, Authentication auth, Model model) {
        Cita c = cita(id);
        if (esTerapeuta()) verificarAsignada(c, auth);
        model.addAttribute("form", new ValoracionForm());
        return cargarFicha(c, model, auth);
    }

    /** Valoración: solo la terapeuta asignada, con la cita EN_SPA. Si no es apta, el motivo es obligatorio. */
    @PostMapping("/{id}/valoracion")
    @Transactional
    public String valorar(@PathVariable Long id, @Valid @ModelAttribute("form") ValoracionForm f, BindingResult br,
                          Authentication auth, Model model, RedirectAttributes ra) {
        Cita c = cita(id);
        Usuario yo = verificarAsignada(c, auth);
        if (br.hasErrors()) return cargarFicha(c, model, auth);
        try {
            if (valoraciones.existsByCitaId(id)) throw new ReglaNegocioException("La cita ya tiene valoración");
            if (c.getEstado() != EstadoCita.EN_SPA) {
                throw new ReglaNegocioException("Para valorar, recepción debe registrar primero la llegada del cliente");
            }
            if (!f.getApto() && vacio(f.getObservaciones())) {
                throw new ReglaNegocioException("Si el cliente no es apto, escribe el motivo en las observaciones");
            }
            if (f.getApto() && !vacio(f.getContraindicaciones()) && vacio(f.getObservaciones())) {
                throw new ReglaNegocioException("Hay contraindicaciones: explica en las observaciones por qué sí es apto");
            }
            Valoracion v = new Valoracion();
            v.setCita(c);
            v.setTipoPiel(f.getTipoPiel());
            v.setAlergias(limpio(f.getAlergias()));
            v.setContraindicaciones(limpio(f.getContraindicaciones()));
            v.setPresionArterial(limpio(f.getPresionArterial()));
            v.setObservaciones(limpio(f.getObservaciones()));
            v.setApto(f.getApto());
            v.setRegistradaPor(yo);
            v.setFechaHora(LocalDateTime.now(reloj));
            valoraciones.save(v);

            EstadoCita anterior = c.cambiarEstado(f.getApto() ? EstadoCita.EN_ATENCION : EstadoCita.NO_APTA);
            citas.save(c);
            historial.registrar(c, anterior, CitaController.firma(yo), LocalDateTime.now(reloj),
                    f.getApto() ? "Valoración: apto · piel " + f.getTipoPiel().getEtiqueta().toLowerCase()
                            : "Valoración: NO apto · " + f.getObservaciones().trim());
            bitacora.exito("VALORAR_CLIENTE", "Cita #" + id + " · " + (f.getApto() ? "APTO" : "NO APTO"));
            ra.addFlashAttribute("ok", f.getApto() ? "Valoración guardada: puedes iniciar el servicio"
                    : "Valoración guardada: el cliente no es apto y la cita queda cerrada sin cobro");
        } catch (ReglaNegocioException e) {
            bitacora.rechazo("VALORAR_CLIENTE", e.getMessage());
            model.addAttribute("error", e.getMessage());
            return cargarFicha(c, model, auth);
        }
        return "redirect:/atencion/" + id;
    }

    /** Cierre de la sesión: EN_ATENCION → ATENDIDA con productos usados y recomendaciones (obligatorias). */
    @PostMapping("/{id}/finalizar")
    @Transactional
    public String finalizar(@PathVariable Long id, @RequestParam(required = false) String productosUsados,
                            @RequestParam(required = false) String recomendaciones,
                            Authentication auth, RedirectAttributes ra) {
        Cita c = cita(id);
        Usuario yo = verificarAsignada(c, auth);
        try {
            if (vacio(recomendaciones)) throw new ReglaNegocioException("Escribe las recomendaciones para el cliente");
            EstadoCita anterior = c.cambiarEstado(EstadoCita.ATENDIDA);
            c.setProductosUsados(limpio(productosUsados));
            c.setRecomendaciones(recomendaciones.trim());
            citas.save(c);
            historial.registrar(c, anterior, CitaController.firma(yo), LocalDateTime.now(reloj),
                    "Servicio terminado; pasa a caja");
            bitacora.exito("FINALIZAR_ATENCION", "Cita #" + id);
            ra.addFlashAttribute("ok", "Servicio terminado. La cita quedó lista para cobrar en caja.");
        } catch (ReglaNegocioException e) {
            bitacora.rechazo("FINALIZAR_ATENCION", e.getMessage());
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/atencion/" + id;
    }

    // ------------------------------------------------------------------

    private String cargarFicha(Cita c, Model model, Authentication auth) {
        model.addAttribute("cita", c);
        model.addAttribute("valoracion", valoraciones.findByCitaId(c.getId()).orElse(null));
        // Alertas: alergias y contraindicaciones registradas en visitas anteriores del cliente
        model.addAttribute("anteriores", valoraciones.findByCitaClienteOrderByFechaHoraDesc(c.getCliente()).stream()
                .filter(v -> !v.getCita().getId().equals(c.getId()))
                .filter(v -> !vacio(v.getAlergias()) || !vacio(v.getContraindicaciones()) || !v.isApto())
                .toList());
        model.addAttribute("historial", historial.findByCitaIdOrderByFechaHoraAscIdAsc(c.getId()));
        model.addAttribute("tiposPiel", TipoPiel.values());
        model.addAttribute("esAsignada", esTerapeuta() && c.getTerapeuta().getUsuario() != null
                && c.getTerapeuta().getUsuario().getCorreo().equalsIgnoreCase(auth.getName()));
        return "atencion/ficha";
    }

    /** Solo la terapeuta de la cita puede valorarla o cerrarla; si no, 403 y queda en la bitácora. */
    private Usuario verificarAsignada(Cita c, Authentication auth) {
        Usuario yo = usuario(auth);
        Usuario asignada = c.getTerapeuta().getUsuario();
        if (asignada == null || !Objects.equals(asignada.getId(), yo.getId())) {
            throw new AccessDeniedException("La cita #" + c.getId() + " es de " + c.getTerapeuta().getNombre());
        }
        return yo;
    }

    private boolean esTerapeuta() {
        return "TERAPEUTA".equals(permisos.rolActual());
    }

    private Cita cita(Long id) {
        return citas.findById(id).orElseThrow(() -> new ReglaNegocioException("La cita no existe"));
    }

    private Usuario usuario(Authentication auth) {
        return usuarios.findByCorreoIgnoreCase(auth.getName()).orElseThrow();
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    private static String limpio(String s) {
        return vacio(s) ? null : s.trim();
    }
}
