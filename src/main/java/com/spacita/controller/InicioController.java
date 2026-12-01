package com.spacita.controller;

import com.spacita.config.Permisos;
import com.spacita.model.EstadoCabina;
import com.spacita.model.EstadoCita;
import com.spacita.model.EstadoDevolucion;
import com.spacita.model.EstadoTerapeuta;
import com.spacita.repository.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import java.time.Clock;
import java.time.LocalDate;

@Controller
public class InicioController {

    private final Permisos permisos;
    private final ServicioRepository servicios;
    private final TerapeutaRepository terapeutas;
    private final CabinaRepository cabinas;
    private final ClienteRepository clientes;
    private final AsistenciaRepository asistencias;
    private final UsuarioRepository usuarios;
    private final BitacoraRepository bitacora;
    private final CitaRepository citas;
    private final DevolucionRepository devoluciones;
    private final Clock reloj;

    public InicioController(Permisos permisos, ServicioRepository servicios, TerapeutaRepository terapeutas,
                            CabinaRepository cabinas, ClienteRepository clientes, AsistenciaRepository asistencias,
                            UsuarioRepository usuarios, BitacoraRepository bitacora, CitaRepository citas,
                            DevolucionRepository devoluciones, Clock reloj) {
        this.permisos = permisos;
        this.servicios = servicios;
        this.terapeutas = terapeutas;
        this.cabinas = cabinas;
        this.clientes = clientes;
        this.asistencias = asistencias;
        this.usuarios = usuarios;
        this.bitacora = bitacora;
        this.citas = citas;
        this.devoluciones = devoluciones;
        this.reloj = reloj;
    }

    @GetMapping("/inicio")
    public String inicio(Authentication auth, Model model) {
        String rol = permisos.rolActual();
        model.addAttribute("rol", rol);
        model.addAttribute("hoy", LocalDate.now(reloj));
        // Solo se calculan los indicadores de los módulos que el rol puede ver
        for (var m : permisos.menu()) {
            switch (m) {
                case USUARIOS -> model.addAttribute("nUsuarios", usuarios.count());
                case SERVICIOS -> model.addAttribute("nServicios", servicios.findByActivoTrueOrderByNombre().size());
                case TERAPEUTAS -> model.addAttribute("nTerapeutas", terapeutas.findAllByOrderByNombre().stream()
                        .filter(t -> t.getEstado() == EstadoTerapeuta.ACTIVA).count());
                case CABINAS -> model.addAttribute("nCabinasMant",
                        cabinas.findByEstadoOrderByNombre(EstadoCabina.MANTENIMIENTO).size());
                case CLIENTES -> model.addAttribute("nClientes", clientes.count());
                case ASISTENCIAS -> model.addAttribute("nAsistHoy", asistencias.countByFecha(LocalDate.now(reloj)));
                case BITACORA -> model.addAttribute("nBitacora", bitacora.count());
                // Sprint 3
                case CITAS -> model.addAttribute("nCitasHoy", citas.countByFecha(LocalDate.now(reloj)));
                case MIS_CITAS -> usuarios.findByCorreoIgnoreCase(auth.getName())
                        .flatMap(clientes::findByUsuario)
                        .ifPresent(c -> model.addAttribute("nMisCitas", citas.countByClienteAndFechaGreaterThanEqualAndEstado(
                                c, LocalDate.now(reloj), EstadoCita.PROGRAMADA)));
                case ATENCION -> usuarios.findByCorreoIgnoreCase(auth.getName())
                        .flatMap(terapeutas::findByUsuario)
                        .ifPresent(t -> model.addAttribute("nAgendaHoy", citas.findByTerapeutaIdAndFechaOrderByHoraInicioAsc(
                                t.getId(), LocalDate.now(reloj)).stream()
                                .filter(c -> !EstadoCita.LIBERAN_HORARIO.contains(c.getEstado())).count()));
                case PAGOS -> model.addAttribute("nPorCobrar", citas.countByEstado(EstadoCita.ATENDIDA));
                case DEVOLUCIONES -> model.addAttribute("nDevPendientes", devoluciones.countByEstado(EstadoDevolucion.SOLICITADA));
                default -> { }
            }
        }
        return "inicio";
    }
}
