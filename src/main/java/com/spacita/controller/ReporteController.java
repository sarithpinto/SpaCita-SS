package com.spacita.controller;

import com.spacita.model.*;
import com.spacita.repository.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.util.*;

/**
 * Sprint 3 · Reportes e indicadores para la Gerencia (y consulta del Auditor):
 * citas por estado, ingresos, devoluciones, servicios más vendidos y productividad por terapeuta.
 */
@Controller
@RequestMapping("/reportes")
public class ReporteController {

    private static final List<EstadoCita> ATENDIDAS = List.of(EstadoCita.ATENDIDA, EstadoCita.PAGADA, EstadoCita.REEMBOLSADA);

    private final CitaRepository citas;
    private final PagoRepository pagos;
    private final DevolucionRepository devoluciones;
    private final AsistenciaRepository asistencias;
    private final Clock reloj;

    public ReporteController(CitaRepository citas, PagoRepository pagos, DevolucionRepository devoluciones,
                             AsistenciaRepository asistencias, Clock reloj) {
        this.citas = citas;
        this.pagos = pagos;
        this.devoluciones = devoluciones;
        this.asistencias = asistencias;
        this.reloj = reloj;
    }

    public record Fila(String nombre, long citas, double horas, BigDecimal ingresos, int porcentaje) {}
    public record EstadoConteo(EstadoCita estado, long cantidad, int porcentaje) {}

    @GetMapping
    public String reporte(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                          Model model) {
        LocalDate hoy = LocalDate.now(reloj);
        if (hasta == null) hasta = hoy;
        if (desde == null || desde.isAfter(hasta)) desde = hasta.minusDays(29);

        List<Cita> lista = citas.findByFechaBetweenOrderByFechaAscHoraInicioAsc(desde, hasta);
        List<Pago> listaPagos = pagos.findByFechaHoraBetweenOrderByFechaHoraDesc(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay());
        BigDecimal ingresos = suma(listaPagos.stream().map(Pago::getValor).toList());
        BigDecimal devuelto = suma(devoluciones.findByEstadoAndEntregadaEnBetween(EstadoDevolucion.ENTREGADA,
                desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay()).stream().map(Devolucion::getValor).toList());
        long atendidas = lista.stream().filter(c -> ATENDIDAS.contains(c.getEstado())).count();
        long canceladas = lista.stream().filter(c -> c.getEstado() == EstadoCita.CANCELADA).count();
        long noAptas = lista.stream().filter(c -> c.getEstado() == EstadoCita.NO_APTA).count();

        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("totalCitas", lista.size());
        model.addAttribute("atendidas", atendidas);
        model.addAttribute("canceladas", canceladas);
        model.addAttribute("noAptas", noAptas);
        model.addAttribute("tasaCancelacion", lista.isEmpty() ? 0 : Math.round(canceladas * 100.0 / lista.size()));
        model.addAttribute("ingresos", ingresos);
        model.addAttribute("devuelto", devuelto);
        model.addAttribute("neto", ingresos.subtract(devuelto));
        model.addAttribute("ticketPromedio", listaPagos.isEmpty() ? BigDecimal.ZERO
                : ingresos.divide(BigDecimal.valueOf(listaPagos.size()), 0, java.math.RoundingMode.HALF_UP));

        // Citas por estado
        model.addAttribute("porEstado", Arrays.stream(EstadoCita.values())
                .map(e -> {
                    long n = lista.stream().filter(c -> c.getEstado() == e).count();
                    return new EstadoConteo(e, n, lista.isEmpty() ? 0 : (int) Math.round(n * 100.0 / lista.size()));
                })
                .filter(e -> e.cantidad() > 0).toList());

        // Servicios y terapeutas: citas atendidas e ingresos cobrados
        model.addAttribute("porServicio", agrupar(lista, listaPagos, c -> c.getServicio().getNombre()));
        model.addAttribute("porTerapeuta", agrupar(lista, listaPagos, c -> c.getTerapeuta().getNombre()));

        // Pagos por método
        Map<MetodoPago, BigDecimal> porMetodo = new EnumMap<>(MetodoPago.class);
        for (MetodoPago m : MetodoPago.values()) {
            porMetodo.put(m, suma(listaPagos.stream().filter(p -> p.getMetodo() == m).map(Pago::getValor).toList()));
        }
        model.addAttribute("porMetodo", porMetodo);

        // Puntualidad del personal en el mismo rango
        var asis = asistencias.filtrar(desde, hasta, 0, List.of(EstadoAsistencia.values()));
        long conEntrada = asis.stream().filter(a -> a.getEstado() == EstadoAsistencia.PRESENTE
                || a.getEstado() == EstadoAsistencia.TARDE).count();
        long tardes = asis.stream().filter(a -> a.getEstado() == EstadoAsistencia.TARDE).count();
        model.addAttribute("puntualidad", conEntrada == 0 ? 100 : Math.round((conEntrada - tardes) * 100.0 / conEntrada));
        model.addAttribute("ausencias", asis.stream().filter(a -> a.getEstado() == EstadoAsistencia.AUSENTE).count());
        return "reportes/indicadores";
    }

    private List<Fila> agrupar(List<Cita> lista, List<Pago> listaPagos, java.util.function.Function<Cita, String> clave) {
        Map<String, long[]> conteo = new TreeMap<>();
        Map<String, Long> minutos = new HashMap<>();
        Map<String, BigDecimal> dinero = new HashMap<>();
        for (Cita c : lista) {
            if (!ATENDIDAS.contains(c.getEstado())) continue;
            String k = clave.apply(c);
            conteo.computeIfAbsent(k, x -> new long[1])[0]++;
            minutos.merge(k, Duration.between(c.getHoraInicio(), c.getHoraFin()).toMinutes(), Long::sum);
        }
        for (Pago p : listaPagos) {
            dinero.merge(clave.apply(p.getCita()), p.getValor(), BigDecimal::add);
        }
        Set<String> nombres = new TreeSet<>(conteo.keySet());
        nombres.addAll(dinero.keySet());
        BigDecimal max = dinero.values().stream().max(BigDecimal::compareTo).orElse(BigDecimal.ONE);
        if (max.signum() == 0) max = BigDecimal.ONE;
        List<Fila> filas = new ArrayList<>();
        for (String n : nombres) {
            BigDecimal ing = dinero.getOrDefault(n, BigDecimal.ZERO);
            filas.add(new Fila(n, conteo.containsKey(n) ? conteo.get(n)[0] : 0,
                    Math.round(minutos.getOrDefault(n, 0L) / 6.0) / 10.0, ing,
                    ing.multiply(BigDecimal.valueOf(100)).divide(max, 0, java.math.RoundingMode.HALF_UP).intValue()));
        }
        filas.sort(Comparator.comparing(Fila::ingresos).reversed());
        return filas;
    }

    private static BigDecimal suma(List<BigDecimal> valores) {
        return valores.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
