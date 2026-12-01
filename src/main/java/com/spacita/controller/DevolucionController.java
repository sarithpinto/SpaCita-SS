package com.spacita.controller;

import com.spacita.config.Permisos;
import com.spacita.excepcion.ReglaNegocioException;
import com.spacita.model.*;
import com.spacita.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Sprint 3 · Devoluciones autorizadas (equivalente a la "entrega autorizada").
 * 1) Caja SOLICITA la devolución de una cita pagada, con valor y motivo.
 * 2) Solo la Gerencia la APRUEBA o la RECHAZA (y nunca quien la solicitó).
 * 3) Caja ENTREGA el dinero únicamente si fue aprobada → la cita queda REEMBOLSADA.
 * Cada paso queda en el historial de la cita y en la bitácora.
 */
@Controller
@RequestMapping("/devoluciones")
public class DevolucionController {

    private static final List<EstadoDevolucion> ACTIVAS = List.of(EstadoDevolucion.SOLICITADA, EstadoDevolucion.APROBADA);

    private final DevolucionRepository devoluciones;
    private final CitaRepository citas;
    private final CitaHistorialRepository historial;
    private final PagoRepository pagos;
    private final UsuarioRepository usuarios;
    private final BitacoraRepository bitacora;
    private final Permisos permisos;
    private final Clock reloj;

    public DevolucionController(DevolucionRepository devoluciones, CitaRepository citas,
                                CitaHistorialRepository historial, PagoRepository pagos,
                                UsuarioRepository usuarios, BitacoraRepository bitacora,
                                Permisos permisos, Clock reloj) {
        this.devoluciones = devoluciones;
        this.citas = citas;
        this.historial = historial;
        this.pagos = pagos;
        this.usuarios = usuarios;
        this.bitacora = bitacora;
        this.permisos = permisos;
        this.reloj = reloj;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) EstadoDevolucion estado, Model model) {
        model.addAttribute("devoluciones", estado == null ? devoluciones.findAllByOrderBySolicitadaEnDesc()
                : devoluciones.findByEstadoOrderBySolicitadaEnDesc(estado));
        model.addAttribute("estado", estado);
        model.addAttribute("estados", EstadoDevolucion.values());
        model.addAttribute("rol", permisos.rolActual());
        java.util.Map<EstadoDevolucion, Long> conteos = new java.util.EnumMap<>(EstadoDevolucion.class);
        for (EstadoDevolucion e : EstadoDevolucion.values()) conteos.put(e, devoluciones.countByEstado(e));
        model.addAttribute("conteos", conteos);
        return "devoluciones/lista";
    }

    @GetMapping("/nuevo")
    public String nueva(@RequestParam(required = false) Long citaId, Model model) {
        soloRol("CAJERO", "solicitar devoluciones");
        model.addAttribute("citaId", citaId);
        return cargarForm(model);
    }

    @PostMapping("/solicitar")
    @Transactional
    public String solicitar(@RequestParam(required = false) Long citaId, @RequestParam(required = false) BigDecimal valor,
                            @RequestParam(required = false) String motivo, Authentication auth,
                            Model model, RedirectAttributes ra) {
        soloRol("CAJERO", "solicitar devoluciones");
        try {
            if (citaId == null) throw new ReglaNegocioException("Elige la cita pagada");
            Cita c = citas.findById(citaId).orElseThrow(() -> new ReglaNegocioException("La cita no existe"));
            Pago pago = pagos.findByCitaId(citaId).orElse(null);
            if (c.getEstado() != EstadoCita.PAGADA || pago == null) {
                throw new ReglaNegocioException("Solo se pueden devolver citas pagadas");
            }
            if (devoluciones.existsByCitaIdAndEstadoIn(citaId, ACTIVAS)) {
                throw new ReglaNegocioException("La cita #" + citaId + " ya tiene una devolución en trámite");
            }
            if (valor == null || valor.signum() <= 0) throw new ReglaNegocioException("El valor debe ser mayor que cero");
            if (valor.compareTo(pago.getValor()) > 0) {
                throw new ReglaNegocioException("No se puede devolver más de lo pagado ($" + pago.getValor().toBigInteger() + ")");
            }
            if (motivo == null || motivo.trim().length() < 10) {
                throw new ReglaNegocioException("Explica el motivo (mínimo 10 caracteres)");
            }
            Usuario cajero = usuario(auth);
            Devolucion d = new Devolucion();
            d.setCita(c);
            d.setValor(valor);
            d.setMotivo(motivo.trim());
            d.setEstado(EstadoDevolucion.SOLICITADA);
            d.setSolicitadaPor(cajero);
            d.setSolicitadaEn(LocalDateTime.now(reloj));
            devoluciones.save(d);
            bitacora.exito("SOLICITAR_DEVOLUCION", "Devolución #" + d.getId() + " · cita #" + citaId + " · $" + valor.toBigInteger());
            ra.addFlashAttribute("ok", "Devolución #" + d.getId() + " enviada a la Gerencia para autorización");
            return "redirect:/devoluciones";
        } catch (ReglaNegocioException e) {
            bitacora.rechazo("SOLICITAR_DEVOLUCION", e.getMessage());
            model.addAttribute("error", e.getMessage());
            model.addAttribute("citaId", citaId);
            model.addAttribute("valor", valor);
            model.addAttribute("motivo", motivo);
            return cargarForm(model);
        }
    }

    /** Solo la Gerencia autoriza, y nunca quien la solicitó (separación de funciones). */
    @PostMapping("/{id}/aprobar")
    @Transactional
    public String aprobar(@PathVariable Long id, @RequestParam(required = false) String comentario,
                          Authentication auth, RedirectAttributes ra) {
        return decidir(id, true, comentario, auth, ra);
    }

    @PostMapping("/{id}/rechazar")
    @Transactional
    public String rechazar(@PathVariable Long id, @RequestParam(required = false) String comentario,
                           Authentication auth, RedirectAttributes ra) {
        return decidir(id, false, comentario, auth, ra);
    }

    private String decidir(Long id, boolean aprobar, String comentario, Authentication auth, RedirectAttributes ra) {
        soloRol("GERENTE", "autorizar devoluciones");
        Devolucion d = devolucion(id);
        Usuario gerente = usuario(auth);
        String accion = aprobar ? "APROBAR_DEVOLUCION" : "RECHAZAR_DEVOLUCION";
        try {
            if (d.getEstado() != EstadoDevolucion.SOLICITADA) {
                throw new ReglaNegocioException("La devolución #" + id + " ya fue " + d.getEstado().getEtiqueta().toLowerCase());
            }
            if (Objects.equals(d.getSolicitadaPor().getId(), gerente.getId())) {
                throw new ReglaNegocioException("Quien solicita una devolución no puede autorizarla");
            }
            if (!aprobar && (comentario == null || comentario.isBlank())) {
                throw new ReglaNegocioException("Para rechazar escribe el motivo en el comentario");
            }
            d.setEstado(aprobar ? EstadoDevolucion.APROBADA : EstadoDevolucion.RECHAZADA);
            d.setAutorizadaPor(gerente);
            d.setAutorizadaEn(LocalDateTime.now(reloj));
            d.setComentario(comentario == null || comentario.isBlank() ? null : comentario.trim());
            devoluciones.save(d);
            bitacora.exito(accion, "Devolución #" + id + " · cita #" + d.getCita().getId());
            ra.addFlashAttribute("ok", "Devolución #" + id + (aprobar ? " autorizada: Caja ya puede entregarla"
                    : " rechazada"));
        } catch (ReglaNegocioException e) {
            bitacora.rechazo(accion, e.getMessage());
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/devoluciones";
    }

    /** Caja entrega el dinero solo si la Gerencia lo autorizó: la cita pasa a REEMBOLSADA. */
    @PostMapping("/{id}/entregar")
    @Transactional
    public String entregar(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        soloRol("CAJERO", "entregar devoluciones");
        Devolucion d = devolucion(id);
        Usuario cajero = usuario(auth);
        try {
            if (d.getEstado() != EstadoDevolucion.APROBADA) {
                throw new ReglaNegocioException("La devolución #" + id + " no está autorizada por la Gerencia");
            }
            Cita c = d.getCita();
            EstadoCita anterior = c.cambiarEstado(EstadoCita.REEMBOLSADA);
            citas.save(c);
            d.setEstado(EstadoDevolucion.ENTREGADA);
            d.setEntregadaPor(cajero);
            d.setEntregadaEn(LocalDateTime.now(reloj));
            devoluciones.save(d);
            historial.registrar(c, anterior, CitaController.firma(cajero), LocalDateTime.now(reloj),
                    "Devolución #" + id + " de $" + d.getValor().toBigInteger() + " entregada (autorizó "
                            + d.getAutorizadaPor().getNombre() + ")");
            bitacora.exito("ENTREGAR_DEVOLUCION", "Devolución #" + id + " · $" + d.getValor().toBigInteger());
            ra.addFlashAttribute("ok", "Devolución #" + id + " entregada al cliente");
        } catch (ReglaNegocioException e) {
            bitacora.rechazo("ENTREGAR_DEVOLUCION", e.getMessage());
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/devoluciones";
    }

    // ------------------------------------------------------------------

    private String cargarForm(Model model) {
        // Citas pagadas sin devolución en trámite
        model.addAttribute("pagadas", citas.findByEstadoOrderByFechaAscHoraInicioAsc(EstadoCita.PAGADA).stream()
                .filter(c -> !devoluciones.existsByCitaIdAndEstadoIn(c.getId(), ACTIVAS)).toList());
        return "devoluciones/form";
    }

    /** Si el rol no corresponde: 403 y queda en la bitácora (lo maneja SecurityConfig). */
    private void soloRol(String rol, String accion) {
        if (!rol.equals(permisos.rolActual())) {
            throw new AccessDeniedException("Solo el rol " + rol + " puede " + accion);
        }
    }

    private Devolucion devolucion(Long id) {
        return devoluciones.findById(id).orElseThrow(() -> new ReglaNegocioException("La devolución no existe"));
    }

    private Usuario usuario(Authentication auth) {
        return usuarios.findByCorreoIgnoreCase(auth.getName()).orElseThrow();
    }
}
