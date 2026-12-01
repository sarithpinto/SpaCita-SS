package com.spacita.controller;

import com.spacita.model.*;
import com.spacita.repository.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Sprint 3 · Auditoría (solo consulta: Auditor y Administrador).
 * Corre controles automáticos sobre citas, pagos y devoluciones y muestra
 * los movimientos del historial; desde cada hallazgo se abre la trazabilidad completa de la cita.
 */
@Controller
@RequestMapping("/auditoria")
public class AuditoriaController {

    private final CitaRepository citas;
    private final CitaHistorialRepository historial;
    private final PagoRepository pagos;
    private final ValoracionRepository valoraciones;
    private final DevolucionRepository devoluciones;
    private final BitacoraRepository bitacora;
    private final Clock reloj;

    public AuditoriaController(CitaRepository citas, CitaHistorialRepository historial, PagoRepository pagos,
                               ValoracionRepository valoraciones, DevolucionRepository devoluciones,
                               BitacoraRepository bitacora, Clock reloj) {
        this.citas = citas;
        this.historial = historial;
        this.pagos = pagos;
        this.valoraciones = valoraciones;
        this.devoluciones = devoluciones;
        this.bitacora = bitacora;
        this.reloj = reloj;
    }

    /** Un control de auditoría: qué se revisa, cuántos casos fallan y cuáles son. */
    public record Control(String codigo, String nombre, String descripcion, List<Caso> casos) {
        public boolean ok() { return casos.isEmpty(); }
    }

    public record Caso(Long citaId, String detalle) {}

    @GetMapping
    public String auditoria(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                            @RequestParam(required = false) Long citaId,
                            Model model) {
        if (citaId != null) return "redirect:/citas/" + citaId;   // trazabilidad de una cita puntual
        LocalDate hoy = LocalDate.now(reloj);
        if (hasta == null) hasta = hoy;
        if (desde == null || desde.isAfter(hasta)) desde = hasta.minusDays(29);
        LocalDateTime ini = desde.atStartOfDay();
        LocalDateTime fin = hasta.plusDays(1).atStartOfDay();

        List<Cita> lista = citas.findByFechaBetweenOrderByFechaAscHoraInicioAsc(desde, hasta);
        List<Pago> listaPagos = pagos.findByFechaHoraBetweenOrderByFechaHoraDesc(ini, fin);
        Set<Long> conValoracion = valoraciones.findByCitaIdIn(lista.stream().map(Cita::getId).toList()).stream()
                .map(v -> v.getCita().getId()).collect(Collectors.toSet());
        List<Devolucion> listaDev = devoluciones.findBySolicitadaEnBetweenOrderBySolicitadaEnDesc(ini, fin);

        List<Control> controles = new ArrayList<>();

        controles.add(new Control("AUD-01", "Pagos iguales a la tarifa",
                "Cada pago debe coincidir con el valor fijado en la cita según su franja",
                listaPagos.stream().filter(p -> p.getValor().compareTo(p.getCita().getValor()) != 0)
                        .map(p -> new Caso(p.getCita().getId(), "Pagó $" + p.getValor().toBigInteger()
                                + " y la tarifa era $" + p.getCita().getValor().toBigInteger())).toList()));

        controles.add(new Control("AUD-02", "Citas atendidas cobradas",
                "Toda cita atendida de días anteriores debe estar pagada",
                lista.stream().filter(c -> c.getEstado() == EstadoCita.ATENDIDA && c.getFecha().isBefore(hoy))
                        .map(c -> new Caso(c.getId(), "Atendida el " + c.getFecha() + " · " + c.getCliente().getNombres()
                                + " · $" + c.getValor().toBigInteger() + " sin cobrar")).toList()));

        controles.add(new Control("AUD-03", "Valoración antes del servicio",
                "Ningún servicio se presta sin la valoración de la terapeuta",
                lista.stream().filter(c -> List.of(EstadoCita.EN_ATENCION, EstadoCita.ATENDIDA, EstadoCita.PAGADA,
                                EstadoCita.REEMBOLSADA, EstadoCita.NO_APTA).contains(c.getEstado()))
                        .filter(c -> !conValoracion.contains(c.getId()))
                        .map(c -> new Caso(c.getId(), c.getResumen() + " sin valoración")).toList()));

        controles.add(new Control("AUD-04", "Devoluciones con autorización",
                "Ninguna devolución se entrega sin aprobación de la Gerencia ni la aprueba quien la pidió",
                listaDev.stream().filter(d -> d.getEstado() == EstadoDevolucion.ENTREGADA && (d.getAutorizadaPor() == null
                                || d.getAutorizadaPor().getId().equals(d.getSolicitadaPor().getId())))
                        .map(d -> new Caso(d.getCita().getId(), "Devolución #" + d.getId() + " sin autorización válida")).toList()));

        controles.add(new Control("AUD-05", "Devoluciones autorizadas entregadas",
                "Una devolución aprobada debe entregarse en máximo 1 día",
                listaDev.stream().filter(d -> d.getEstado() == EstadoDevolucion.APROBADA
                                && d.getAutorizadaEn().isBefore(LocalDateTime.now(reloj).minusDays(1)))
                        .map(d -> new Caso(d.getCita().getId(), "Devolución #" + d.getId() + " aprobada el "
                                + d.getAutorizadaEn().toLocalDate() + " y aún no se entrega")).toList()));

        controles.add(new Control("AUD-06", "Citas pasadas cerradas",
                "Las citas de días anteriores no deben seguir programadas (registrar llegada o cancelación)",
                lista.stream().filter(c -> c.getEstado() == EstadoCita.PROGRAMADA && c.getFecha().isBefore(hoy))
                        .map(c -> new Caso(c.getId(), c.getResumen() + " sigue programada")).toList()));

        model.addAttribute("controles", controles);
        model.addAttribute("hallazgos", controles.stream().mapToLong(c -> c.casos().size()).sum());
        model.addAttribute("movimientos", historial.findByFechaHoraBetweenOrderByFechaHoraDesc(ini, fin)
                .stream().limit(40).toList());
        List<Bitacora> denegados = bitacora.filtrar("", "ACCESO_DENEGADO", ini, fin);
        List<Bitacora> loginsFallidos = bitacora.filtrar("", "INICIO_SESION", ini, fin).stream()
                .filter(b -> "RECHAZADA".equals(b.getResultado())).toList();
        model.addAttribute("nDenegados", denegados.size());
        model.addAttribute("nLoginsFallidos", loginsFallidos.size());
        model.addAttribute("topDenegados", denegados.stream()
                .collect(Collectors.groupingBy(Bitacora::getUsuario, TreeMap::new, Collectors.counting()))
                .entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()).limit(5).toList());
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "auditoria/panel";
    }
}
