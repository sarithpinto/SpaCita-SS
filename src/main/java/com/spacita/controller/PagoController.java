package com.spacita.controller;

import com.spacita.excepcion.ReglaNegocioException;
import com.spacita.model.*;
import com.spacita.repository.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Sprint 3 · Caja. El Cajero cobra las citas ATENDIDAS por el valor de la tarifa
 * que quedó fijada al agendar (no se puede escribir otro valor). ATENDIDA → PAGADA.
 */
@Controller
@RequestMapping("/pagos")
public class PagoController {

    private final CitaRepository citas;
    private final CitaHistorialRepository historial;
    private final PagoRepository pagos;
    private final UsuarioRepository usuarios;
    private final BitacoraRepository bitacora;
    private final Clock reloj;

    public PagoController(CitaRepository citas, CitaHistorialRepository historial, PagoRepository pagos,
                          UsuarioRepository usuarios, BitacoraRepository bitacora, Clock reloj) {
        this.citas = citas;
        this.historial = historial;
        this.pagos = pagos;
        this.usuarios = usuarios;
        this.bitacora = bitacora;
        this.reloj = reloj;
    }

    @GetMapping
    public String caja(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                       Model model) {
        LocalDate hoy = LocalDate.now(reloj);
        if (hasta == null) hasta = hoy;
        if (desde == null || desde.isAfter(hasta)) desde = hasta;
        List<Pago> lista = pagos.findByFechaHoraBetweenOrderByFechaHoraDesc(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay());
        model.addAttribute("pendientes", citas.findByEstadoOrderByFechaAscHoraInicioAsc(EstadoCita.ATENDIDA));
        model.addAttribute("pagos", lista);
        model.addAttribute("total", lista.stream().map(Pago::getValor).reduce(BigDecimal.ZERO, BigDecimal::add));
        for (MetodoPago m : MetodoPago.values()) {
            model.addAttribute("total" + m.name(), lista.stream().filter(p -> p.getMetodo() == m)
                    .map(Pago::getValor).reduce(BigDecimal.ZERO, BigDecimal::add));
        }
        model.addAttribute("metodos", MetodoPago.values());
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "pagos/caja";
    }

    /** Cobro de una cita atendida. Tarjeta y transferencia exigen el número de aprobación. */
    @PostMapping("/{citaId}/cobrar")
    @Transactional
    public String cobrar(@PathVariable Long citaId, @RequestParam(required = false) MetodoPago metodo,
                         @RequestParam(required = false) String referencia,
                         Authentication auth, RedirectAttributes ra) {
        Cita c = citas.findById(citaId).orElseThrow(() -> new ReglaNegocioException("La cita no existe"));
        Usuario cajero = usuarios.findByCorreoIgnoreCase(auth.getName()).orElseThrow();
        try {
            if (metodo == null) throw new ReglaNegocioException("Elige el método de pago");
            if (metodo != MetodoPago.EFECTIVO && (referencia == null || referencia.isBlank())) {
                throw new ReglaNegocioException("Para " + metodo.getEtiqueta().toLowerCase()
                        + " escribe el número de aprobación");
            }
            if (pagos.existsByCitaId(citaId)) throw new ReglaNegocioException("La cita #" + citaId + " ya fue pagada");
            EstadoCita anterior = c.cambiarEstado(EstadoCita.PAGADA);   // solo desde ATENDIDA
            Pago p = new Pago();
            p.setCita(c);
            p.setValor(c.getValor());
            p.setMetodo(metodo);
            p.setReferencia(referencia == null || referencia.isBlank() ? null : referencia.trim());
            p.setCajero(cajero);
            p.setFechaHora(LocalDateTime.now(reloj));
            pagos.save(p);
            citas.save(c);
            historial.registrar(c, anterior, CitaController.firma(cajero), LocalDateTime.now(reloj),
                    "Pago $" + c.getValor().toBigInteger() + " en " + metodo.getEtiqueta().toLowerCase());
            bitacora.exito("REGISTRAR_PAGO", "Cita #" + citaId + " · $" + c.getValor().toBigInteger() + " · " + metodo);
            ra.addFlashAttribute("ok", "Pago registrado: cita #" + citaId + " por $" + c.getValor().toBigInteger());
        } catch (ReglaNegocioException e) {
            bitacora.rechazo("REGISTRAR_PAGO", e.getMessage());
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/pagos";
    }
}
