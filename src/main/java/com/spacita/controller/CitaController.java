package com.spacita.controller;

import com.spacita.dto.CitaForm;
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
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

/**
 * Sprint 3 · Agenda de citas.
 * /citas      → Recepción y Administrador agendan, registran la llegada y cancelan; los demás roles consultan.
 * /mis-citas  → el Cliente agenda y cancela sus propias citas.
 * Cada cambio de estado queda en el historial de la cita y en la bitácora.
 */
@Controller
public class CitaController {

    private static final List<EstadoAsistencia> NO_TRABAJA = List.of(EstadoAsistencia.AUSENTE, EstadoAsistencia.PERMISO);
    /** El cliente puede cancelar su cita hasta 2 horas antes. */
    private static final int HORAS_MINIMAS_CANCELACION = 2;

    private final CitaRepository citas;
    private final CitaHistorialRepository historial;
    private final ClienteRepository clientes;
    private final ServicioRepository servicios;
    private final TerapeutaRepository terapeutas;
    private final CabinaRepository cabinas;
    private final AsistenciaRepository asistencias;
    private final FestivoRepository festivos;
    private final ValoracionRepository valoraciones;
    private final PagoRepository pagos;
    private final DevolucionRepository devoluciones;
    private final UsuarioRepository usuarios;
    private final BitacoraRepository bitacora;
    private final Clock reloj;

    public CitaController(CitaRepository citas, CitaHistorialRepository historial, ClienteRepository clientes,
                          ServicioRepository servicios, TerapeutaRepository terapeutas, CabinaRepository cabinas,
                          AsistenciaRepository asistencias, FestivoRepository festivos,
                          ValoracionRepository valoraciones, PagoRepository pagos,
                          DevolucionRepository devoluciones, UsuarioRepository usuarios,
                          BitacoraRepository bitacora, Clock reloj) {
        this.citas = citas;
        this.historial = historial;
        this.clientes = clientes;
        this.servicios = servicios;
        this.terapeutas = terapeutas;
        this.cabinas = cabinas;
        this.asistencias = asistencias;
        this.festivos = festivos;
        this.valoraciones = valoraciones;
        this.pagos = pagos;
        this.devoluciones = devoluciones;
        this.usuarios = usuarios;
        this.bitacora = bitacora;
        this.reloj = reloj;
    }

    // =====================================================================
    //  Agenda (personal del spa)
    // =====================================================================

    @GetMapping("/citas")
    public String agenda(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                         @RequestParam(required = false) EstadoCita estado,
                         @RequestParam(required = false) Long terapeutaId,
                         Model model) {
        LocalDate hoy = LocalDate.now(reloj);
        if (desde == null) desde = hoy;
        if (hasta == null || hasta.isBefore(desde)) hasta = desde;
        List<Cita> lista = citas.findByFechaBetweenOrderByFechaAscHoraInicioAsc(desde, hasta).stream()
                .filter(c -> estado == null || c.getEstado() == estado)
                .filter(c -> terapeutaId == null || c.getTerapeuta().getId().equals(terapeutaId))
                .toList();
        model.addAttribute("citas", lista);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("estado", estado);
        model.addAttribute("terapeutaId", terapeutaId);
        model.addAttribute("estados", EstadoCita.values());
        model.addAttribute("terapeutas", terapeutas.findAllByOrderByNombre());
        model.addAttribute("hoy", hoy);
        model.addAttribute("conteo", Arrays.stream(EstadoCita.values())
                .map(e -> new Conteo(e, lista.stream().filter(c -> c.getEstado() == e).count()))
                .filter(c -> c.cantidad() > 0).toList());
        return "citas/lista";
    }

    public record Conteo(EstadoCita estado, long cantidad) {}

    @GetMapping("/citas/nuevo")
    public String nueva(@RequestParam(required = false) Long servicioId,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                        @RequestParam(required = false) Long terapeutaId,
                        @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime hora,
                        @RequestParam(required = false) Long clienteId,
                        Model model) {
        model.addAttribute("form", formPrellenado(servicioId, fecha, terapeutaId, hora, clienteId));
        return cargarForm(model, false);
    }

    @PostMapping("/citas/guardar")
    @Transactional
    public String guardar(@Valid @ModelAttribute("form") CitaForm f, BindingResult br,
                          Authentication auth, Model model, RedirectAttributes ra) {
        if (f.getClienteId() == null) br.rejectValue("clienteId", "obligatorio", "Elige el cliente");
        if (br.hasErrors()) return cargarForm(model, false);
        try {
            Cliente cliente = clientes.findById(f.getClienteId())
                    .orElseThrow(() -> new ReglaNegocioException("El cliente no existe"));
            Cita c = agendar(f, cliente, usuario(auth));
            ra.addFlashAttribute("ok", "Cita #" + c.getId() + " agendada: " + c.getServicio().getNombre() + " con "
                    + c.getTerapeuta().getNombre() + " el " + c.getFecha() + " a las " + c.getHoraInicio()
                    + " en " + c.getCabina().getNombre());
            return "redirect:/citas/" + c.getId();
        } catch (ReglaNegocioException e) {
            bitacora.rechazo("AGENDAR_CITA", e.getMessage());
            model.addAttribute("error", e.getMessage());
            return cargarForm(model, false);
        }
    }

    @GetMapping("/citas/{id}")
    public String detalle(@PathVariable Long id, Model model) {
        Cita c = citas.findById(id).orElseThrow(() -> new ReglaNegocioException("La cita no existe"));
        model.addAttribute("cita", c);
        model.addAttribute("valoracion", valoraciones.findByCitaId(id).orElse(null));
        model.addAttribute("pago", pagos.findByCitaId(id).orElse(null));
        model.addAttribute("devoluciones", devoluciones.findByCitaIdOrderBySolicitadaEnAsc(id));
        model.addAttribute("historial", historial.findByCitaIdOrderByFechaHoraAscIdAsc(id));
        model.addAttribute("hoy", LocalDate.now(reloj));
        return "citas/detalle";
    }

    /** Recepción registra que el cliente llegó: PROGRAMADA → EN_SPA (solo el día de la cita). */
    @PostMapping("/citas/{id}/llegada")
    @Transactional
    public String llegada(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        Cita c = citas.findById(id).orElseThrow(() -> new ReglaNegocioException("La cita no existe"));
        try {
            if (!c.getFecha().equals(LocalDate.now(reloj))) {
                throw new ReglaNegocioException("Solo se registra la llegada el mismo día de la cita (" + c.getFecha() + ")");
            }
            EstadoCita anterior = c.cambiarEstado(EstadoCita.EN_SPA);
            citas.save(c);
            historial.registrar(c, anterior, firma(usuario(auth)), ahora(), "El cliente llegó al spa");
            bitacora.exito("REGISTRAR_LLEGADA", "Cita #" + id + " · " + c.getCliente().getNombres());
            ra.addFlashAttribute("ok", "Llegada registrada. La terapeuta ya puede hacer la valoración.");
        } catch (ReglaNegocioException e) {
            bitacora.rechazo("REGISTRAR_LLEGADA", e.getMessage());
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/citas/" + id;
    }

    /** Recepción cancela una cita PROGRAMADA o EN_SPA con motivo obligatorio. */
    @PostMapping("/citas/{id}/cancelar")
    @Transactional
    public String cancelar(@PathVariable Long id, @RequestParam(required = false) String motivo,
                           Authentication auth, RedirectAttributes ra) {
        Cita c = citas.findById(id).orElseThrow(() -> new ReglaNegocioException("La cita no existe"));
        try {
            if (motivo == null || motivo.isBlank()) throw new ReglaNegocioException("Escribe el motivo de la cancelación");
            cancelarCita(c, motivo.trim(), usuario(auth));
            ra.addFlashAttribute("ok", "Cita #" + id + " cancelada");
        } catch (ReglaNegocioException e) {
            bitacora.rechazo("CANCELAR_CITA", e.getMessage());
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/citas/" + id;
    }

    // =====================================================================
    //  Mis citas (Cliente)
    // =====================================================================

    @GetMapping("/mis-citas")
    public String misCitas(Authentication auth, Model model) {
        Cliente cliente = clienteDeLaSesion(auth);
        LocalDate hoy = LocalDate.now(reloj);
        List<Cita> todas = citas.findByClienteOrderByFechaDescHoraInicioDesc(cliente);
        model.addAttribute("proximas", todas.stream()
                .filter(c -> !c.getFecha().isBefore(hoy) && c.getEstado() == EstadoCita.PROGRAMADA)
                .sorted((a, b) -> a.getFecha().equals(b.getFecha())
                        ? a.getHoraInicio().compareTo(b.getHoraInicio()) : a.getFecha().compareTo(b.getFecha()))
                .toList());
        model.addAttribute("historialCitas", todas.stream()
                .filter(c -> c.getFecha().isBefore(hoy) || c.getEstado() != EstadoCita.PROGRAMADA).toList());
        model.addAttribute("cliente", cliente);
        return "citas/mis-citas";
    }

    @GetMapping("/mis-citas/nueva")
    public String nuevaPropia(@RequestParam(required = false) Long servicioId,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                              @RequestParam(required = false) Long terapeutaId,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime hora,
                              Model model) {
        model.addAttribute("form", formPrellenado(servicioId, fecha, terapeutaId, hora, null));
        return cargarForm(model, true);
    }

    @PostMapping("/mis-citas/guardar")
    @Transactional
    public String guardarPropia(@Valid @ModelAttribute("form") CitaForm f, BindingResult br,
                                Authentication auth, Model model, RedirectAttributes ra) {
        if (br.hasErrors()) return cargarForm(model, true);
        try {
            f.setCabinaId(null);   // el cliente no elige cabina: la asigna el sistema
            Cita c = agendar(f, clienteDeLaSesion(auth), usuario(auth));
            ra.addFlashAttribute("ok", "¡Listo! Tu cita de " + c.getServicio().getNombre() + " quedó para el "
                    + c.getFecha() + " a las " + c.getHoraInicio() + " con " + c.getTerapeuta().getNombre());
            return "redirect:/mis-citas";
        } catch (ReglaNegocioException e) {
            bitacora.rechazo("AGENDAR_CITA", e.getMessage());
            model.addAttribute("error", e.getMessage());
            return cargarForm(model, true);
        }
    }

    /** El cliente cancela su propia cita PROGRAMADA hasta 2 horas antes. */
    @PostMapping("/mis-citas/{id}/cancelar")
    @Transactional
    public String cancelarPropia(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        Cita c = citas.findById(id).orElseThrow(() -> new ReglaNegocioException("La cita no existe"));
        Cliente cliente = clienteDeLaSesion(auth);
        if (!c.getCliente().getId().equals(cliente.getId())) {
            throw new AccessDeniedException("La cita #" + id + " no es del cliente de la sesión");
        }
        try {
            if (c.getEstado() != EstadoCita.PROGRAMADA) {
                throw new ReglaNegocioException("Solo puedes cancelar citas programadas");
            }
            LocalDateTime inicio = LocalDateTime.of(c.getFecha(), c.getHoraInicio());
            if (inicio.isBefore(ahora().plusHours(HORAS_MINIMAS_CANCELACION))) {
                throw new ReglaNegocioException("Solo puedes cancelar hasta " + HORAS_MINIMAS_CANCELACION
                        + " horas antes de la cita; comunícate con recepción");
            }
            cancelarCita(c, "Cancelada por el cliente", usuario(auth));
            ra.addFlashAttribute("ok", "Cancelaste tu cita del " + c.getFecha() + " a las " + c.getHoraInicio());
        } catch (ReglaNegocioException e) {
            bitacora.rechazo("CANCELAR_CITA", e.getMessage());
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/mis-citas";
    }

    // =====================================================================
    //  Reglas para agendar (REQ-12)
    // =====================================================================

    private Cita agendar(CitaForm f, Cliente cliente, Usuario quien) {
        LocalDate hoy = LocalDate.now(reloj);
        Servicio servicio = servicios.findById(f.getServicioId())
                .filter(Servicio::isActivo)
                .orElseThrow(() -> new ReglaNegocioException("El servicio no existe o no está activo"));
        Terapeuta terapeuta = terapeutas.findById(f.getTerapeutaId())
                .orElseThrow(() -> new ReglaNegocioException("La terapeuta no existe"));
        LocalTime inicio = f.getHoraInicio();
        LocalTime fin = inicio.plusMinutes(servicio.getDuracionMin());

        if (f.getFecha().isBefore(hoy)) {
            throw new ReglaNegocioException("No se pueden agendar citas en fechas pasadas");
        }
        if (f.getFecha().equals(hoy) && !inicio.isAfter(LocalTime.now(reloj))) {
            throw new ReglaNegocioException("Esa hora de hoy ya pasó; elige una hora posterior");
        }
        if (terapeuta.getEstado() != EstadoTerapeuta.ACTIVA) {
            throw new ReglaNegocioException(terapeuta.getNombre() + " no está activa");
        }
        if (terapeuta.getServicios().stream().noneMatch(s -> s.getId().equals(servicio.getId()))) {
            throw new ReglaNegocioException(terapeuta.getNombre() + " no está habilitada para " + servicio.getNombre());
        }
        if (terapeuta.getUsuario() != null && asistencias.existsByUsuarioIdAndFechaAndEstadoIn(
                terapeuta.getUsuario().getId(), f.getFecha(), NO_TRABAJA)) {
            throw new ReglaNegocioException(terapeuta.getNombre() + " tiene ausencia o permiso el " + f.getFecha());
        }
        if (inicio.isBefore(terapeuta.getHoraInicio()) || fin.isAfter(terapeuta.getHoraFin()) || !fin.isAfter(inicio)) {
            throw new ReglaNegocioException("El servicio dura " + servicio.getDuracionMin() + " min y debe quedar dentro del horario de "
                    + terapeuta.getNombre() + " (" + terapeuta.getHoraInicio() + " a " + terapeuta.getHoraFin() + ")");
        }
        if (citas.terapeutaOcupada(terapeuta.getId(), f.getFecha(), inicio, fin)) {
            throw new ReglaNegocioException(terapeuta.getNombre() + " ya tiene una cita que se cruza con "
                    + inicio + " - " + fin);
        }
        if (citas.clienteOcupado(cliente.getId(), f.getFecha(), inicio, fin)) {
            throw new ReglaNegocioException(cliente.getNombres() + " ya tiene otra cita que se cruza con ese horario");
        }
        Cabina cabina = elegirCabina(f.getCabinaId(), servicio, f.getFecha(), inicio, fin);

        Cita c = new Cita();
        c.setCliente(cliente);
        c.setServicio(servicio);
        c.setTerapeuta(terapeuta);
        c.setCabina(cabina);
        c.setFecha(f.getFecha());
        c.setHoraInicio(inicio);
        c.setHoraFin(fin);
        c.setFranja(festivos.franjaDe(f.getFecha()));
        c.setValor(servicio.valorPara(c.getFranja()));
        c.setEstado(EstadoCita.PROGRAMADA);
        c.setCreadaPor(quien);
        c.setCreadaEn(ahora());
        citas.save(c);
        historial.registrar(c, null, firma(quien), ahora(),
                "Agendada · tarifa " + c.getFranja().getEtiqueta().toLowerCase() + " $" + c.getValor().toBigInteger());
        bitacora.exito("AGENDAR_CITA", "Cita #" + c.getId() + " · " + c.getResumen());
        return c;
    }

    /** La cabina elegida debe estar disponible y libre; si no se elige, se asigna la primera libre. */
    private Cabina elegirCabina(Long cabinaId, Servicio servicio, LocalDate fecha, LocalTime inicio, LocalTime fin) {
        if (cabinaId != null) {
            Cabina cabina = cabinas.findById(cabinaId).orElseThrow(() -> new ReglaNegocioException("La cabina no existe"));
            if (cabina.getEstado() != EstadoCabina.DISPONIBLE) {
                throw new ReglaNegocioException(cabina.getNombre() + " está en mantenimiento");
            }
            if (citas.cabinaOcupada(cabina.getId(), fecha, inicio, fin)) {
                throw new ReglaNegocioException(cabina.getNombre() + " ya está ocupada en ese horario");
            }
            return cabina;
        }
        boolean facial = servicio.getNombre().toLowerCase().contains("facial");
        return cabinas.findByEstadoOrderByNombre(EstadoCabina.DISPONIBLE).stream()
                .filter(cb -> !citas.cabinaOcupada(cb.getId(), fecha, inicio, fin))
                .sorted((a, b) -> Boolean.compare(!esFacial(a, facial), !esFacial(b, facial)))
                .findFirst()
                .orElseThrow(() -> new ReglaNegocioException("No hay cabinas libres en ese horario"));
    }

    private boolean esFacial(Cabina c, boolean servicioFacial) {
        return c.getTipo().equalsIgnoreCase("Facial") == servicioFacial;
    }

    private void cancelarCita(Cita c, String motivo, Usuario quien) {
        EstadoCita anterior = c.cambiarEstado(EstadoCita.CANCELADA);
        c.setMotivoCancelacion(motivo);
        citas.save(c);
        historial.registrar(c, anterior, firma(quien), ahora(), "Cancelada: " + motivo);
        bitacora.exito("CANCELAR_CITA", "Cita #" + c.getId() + " · " + motivo);
    }

    // =====================================================================
    //  Apoyo
    // =====================================================================

    private CitaForm formPrellenado(Long servicioId, LocalDate fecha, Long terapeutaId, LocalTime hora, Long clienteId) {
        CitaForm f = new CitaForm();
        f.setServicioId(servicioId);
        f.setFecha(fecha == null ? LocalDate.now(reloj) : fecha);
        f.setTerapeutaId(terapeutaId);
        f.setHoraInicio(hora);
        f.setClienteId(clienteId);
        return f;
    }

    private String cargarForm(Model model, boolean esCliente) {
        model.addAttribute("esCliente", esCliente);
        model.addAttribute("accion", esCliente ? "/mis-citas/guardar" : "/citas/guardar");
        model.addAttribute("volver", esCliente ? "/mis-citas" : "/citas");
        model.addAttribute("clientes", clientes.findAllByOrderByNombres());
        model.addAttribute("servicios", servicios.findByActivoTrueOrderByNombre());
        model.addAttribute("terapeutas", terapeutas.findAllByOrderByNombre().stream()
                .filter(t -> t.getEstado() == EstadoTerapeuta.ACTIVA).toList());
        model.addAttribute("cabinas", cabinas.findByEstadoOrderByNombre(EstadoCabina.DISPONIBLE));
        model.addAttribute("hoy", LocalDate.now(reloj));
        return "citas/form";
    }

    private Cliente clienteDeLaSesion(Authentication auth) {
        return clientes.findByUsuario(usuario(auth))
                .orElseThrow(() -> new AccessDeniedException("La cuenta no tiene ficha de cliente"));
    }

    private Usuario usuario(Authentication auth) {
        return usuarios.findByCorreoIgnoreCase(auth.getName()).orElseThrow();
    }

    private LocalDateTime ahora() {
        return LocalDateTime.now(reloj);
    }

    static String firma(Usuario u) {
        return u.getNombre() + " (" + u.getRol().getEtiqueta() + ")";
    }
}
