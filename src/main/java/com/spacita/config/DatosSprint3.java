package com.spacita.config;

import com.spacita.model.*;
import com.spacita.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Datos de prueba del Sprint 3: citas de la última semana, de hoy y de los próximos días,
 * con sus valoraciones, pagos, devoluciones e historial. Las fechas se calculan a partir de HOY,
 * así la demo siempre tiene agenda. Solo se cargan si la tabla de citas está vacía.
 */
@Component
@Order(2)
public class DatosSprint3 implements CommandLineRunner {

    private final CitaRepository citas;
    private final CitaHistorialRepository historial;
    private final ValoracionRepository valoraciones;
    private final PagoRepository pagos;
    private final DevolucionRepository devoluciones;
    private final ClienteRepository clientes;
    private final ServicioRepository servicios;
    private final TerapeutaRepository terapeutas;
    private final CabinaRepository cabinas;
    private final UsuarioRepository usuarios;
    private final FestivoRepository festivos;
    private final BitacoraRepository bitacora;
    private final Clock reloj;

    private final Map<String, Cliente> clientePorNombre = new HashMap<>();
    private final Map<String, Servicio> servicioPorNombre = new HashMap<>();
    private final Map<String, Cabina> cabinaPorNombre = new HashMap<>();
    private LocalDate hoy;
    private LocalDateTime ahora;

    public DatosSprint3(CitaRepository citas, CitaHistorialRepository historial, ValoracionRepository valoraciones,
                        PagoRepository pagos, DevolucionRepository devoluciones, ClienteRepository clientes,
                        ServicioRepository servicios, TerapeutaRepository terapeutas, CabinaRepository cabinas,
                        UsuarioRepository usuarios, FestivoRepository festivos, BitacoraRepository bitacora,
                        Clock reloj) {
        this.citas = citas;
        this.historial = historial;
        this.valoraciones = valoraciones;
        this.pagos = pagos;
        this.devoluciones = devoluciones;
        this.clientes = clientes;
        this.servicios = servicios;
        this.terapeutas = terapeutas;
        this.cabinas = cabinas;
        this.usuarios = usuarios;
        this.festivos = festivos;
        this.bitacora = bitacora;
        this.reloj = reloj;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (citas.count() > 0 || clientes.count() == 0) return;
        hoy = LocalDate.now(reloj);
        ahora = LocalDateTime.now(reloj);
        clientes.findAll().forEach(c -> clientePorNombre.put(c.getNombres(), c));
        servicios.findAll().forEach(s -> servicioPorNombre.put(s.getNombre(), s));
        cabinas.findAll().forEach(c -> cabinaPorNombre.put(c.getNombre(), c));

        // ---------------- Semana anterior ----------------
        Cita c1 = cita(-6, "10:00", "terapeuta@spacita.com", "Masaje relajante", "Mariana López", "Cabina Loto");
        atender(c1, TipoPiel.NORMAL, null, null, "120/80", "Tensión en hombros", "Aceite de lavanda", "Hidratarse y estirar cuello dos veces al día");
        pagar(c1, MetodoPago.EFECTIVO, null);

        Cita c2 = cita(-6, "14:00", "sofia.rojas@spacita.com", "Limpieza facial profunda", "Ana Suárez", "Cabina Facial");
        atender(c2, TipoPiel.SENSIBLE, "Látex", null, "110/70", "Usar guantes de nitrilo", "Gel de aloe, mascarilla de arcilla blanca", "Protector solar FPS 50 y no exfoliar en 5 días");
        pagar(c2, MetodoPago.TARJETA, "APR-482913");

        Cita c3 = cita(-5, "09:00", "camila.duarte@spacita.com", "Reflexología podal", "Julián Pinto", "Cabina Bambú");
        atender(c3, TipoPiel.SECA, null, null, "125/82", null, "Crema de menta", "Caminar descalzo sobre superficie lisa 10 minutos");
        pagar(c3, MetodoPago.TRANSFERENCIA, "NEQ-77120");

        Cita c4 = cita(-5, "15:00", "natalia.rincon@spacita.com", "Masaje con piedras calientes", "Diana Castellanos", "Cabina Orquídea");
        atender(c4, TipoPiel.MIXTA, null, null, "118/76", "Sin novedades", "Piedras volcánicas, aceite de almendras", "Servicio interrumpido a los 40 minutos por corte de energía");
        pagar(c4, MetodoPago.TARJETA, "APR-500231");
        devolucion(c4, 90000, "Corte de energía: el servicio se interrumpió a los 40 de 90 minutos", true, true);

        Cita c5 = cita(-4, "11:00", "terapeuta@spacita.com", "Masaje descontracturante", "Ricardo Fuentes", "Cabina Loto");
        noApta(c5, "Hipertensión no controlada", "165/105",
                "Presión arterial alta; se recomienda valoración médica antes de masaje de presión profunda");

        Cita c6 = cita(-4, "16:00", "sofia.rojas@spacita.com", "Manicure spa", "Tatiana Ardila", "Cabina Bambú");
        cancelar(c6, "Cancelada por el cliente", "cliente");

        Cita c7 = cita(-3, "08:00", "camila.duarte@spacita.com", "Masaje relajante", "Ana Suárez", "Cabina Bambú");
        atender(c7, TipoPiel.SENSIBLE, "Látex", null, "112/72", "Se usaron guantes de nitrilo", "Aceite de coco", "Repetir en 15 días");
        pagar(c7, MetodoPago.EFECTIVO, null);

        Cita c8 = cita(-3, "13:00", "natalia.rincon@spacita.com", "Masaje descontracturante", "Julián Pinto", "Cabina Orquídea");
        atender(c8, TipoPiel.NORMAL, null, "Lesión antigua en rodilla", "128/84", "Evitar presión en rodilla izquierda; apto", "Árnica", "Compresas tibias en la espalda por la noche");
        pagar(c8, MetodoPago.TARJETA, "APR-511870");
        devolucion(c8, 55000, "El cliente reclama que el servicio duró 60 de los 90 minutos pagados", false, false);

        Cita c9 = cita(-2, "10:00", "terapeuta@spacita.com", "Masaje con piedras calientes", "Mariana López", "Cabina Loto");
        atender(c9, TipoPiel.NORMAL, null, null, "119/79", null, "Piedras volcánicas", "Tomar agua y evitar el sol 24 horas");
        pagar(c9, MetodoPago.TRANSFERENCIA, "BAN-90311");

        Cita c10 = cita(-2, "12:00", "sofia.rojas@spacita.com", "Exfoliación corporal", "Diana Castellanos", "Cabina Bambú");
        atender(c10, TipoPiel.SECA, null, null, "116/74", null, "Sales marinas, crema de karité", "Hidratar la piel dos veces al día");
        pagar(c10, MetodoPago.EFECTIVO, null);

        Cita c11 = cita(-1, "09:00", "camila.duarte@spacita.com", "Exfoliación corporal", "Tatiana Ardila", "Cabina Bambú");
        atender(c11, TipoPiel.GRASA, null, null, "114/70", null, "Sales marinas", "Evitar piscina con cloro 48 horas");
        // queda ATENDIDA sin pagar: la auditoría lo muestra como hallazgo

        Cita c12 = cita(-1, "14:00", "natalia.rincon@spacita.com", "Limpieza facial profunda", "Ricardo Fuentes", "Cabina Facial");
        atender(c12, TipoPiel.GRASA, null, null, "130/85", null, "Ácido salicílico suave", "Limpieza con jabón neutro mañana y noche");
        pagar(c12, MetodoPago.EFECTIVO, null);

        cita(-1, "14:00", "terapeuta@spacita.com", "Reflexología podal", "Julián Pinto", "Cabina Loto");
        // sigue PROGRAMADA aunque ya pasó: hallazgo de auditoría (no se registró llegada ni cancelación)

        // ---------------- Hoy ----------------
        Cita h1 = cita(0, "09:00", "terapeuta@spacita.com", "Masaje relajante", "Ana Suárez", "Cabina Loto");
        atender(h1, TipoPiel.SENSIBLE, "Látex", null, "110/70", "Guantes de nitrilo", "Aceite de lavanda", "Repetir en 15 días");
        // ATENDIDA: lista para cobrar en caja

        Cita h2 = cita(0, "11:00", "terapeuta@spacita.com", "Masaje descontracturante", "Diana Castellanos", "Cabina Loto");
        llegada(h2);   // EN_SPA: lista para la valoración de la terapeuta

        cita(0, "14:00", "terapeuta@spacita.com", "Reflexología podal", "Mariana López", "Cabina Loto");

        Cita h4 = cita(0, "12:00", "natalia.rincon@spacita.com", "Limpieza facial profunda", "Julián Pinto", "Cabina Facial");
        llegada(h4);
        valorar(h4, TipoPiel.MIXTA, null, null, "122/80", null, true);   // EN_ATENCION

        cita(0, "15:00", "sofia.rojas@spacita.com", "Manicure spa", "Tatiana Ardila", "Cabina Bambú");

        // ---------------- Próximos días ----------------
        cita(1, "09:00", "terapeuta@spacita.com", "Masaje relajante", "Julián Pinto", "Cabina Loto");
        cita(1, "10:00", "camila.duarte@spacita.com", "Masaje relajante", "Ricardo Fuentes", "Cabina Bambú");
        cita(2, "15:00", "natalia.rincon@spacita.com", "Masaje con piedras calientes", "Mariana López", "Cabina Orquídea");
        cita(3, "11:00", "sofia.rojas@spacita.com", "Limpieza facial profunda", "Ana Suárez", "Cabina Facial");

        bitacora.save(new Bitacora("sistema", "CARGA_INICIAL", "Carga de citas, pagos y devoluciones del Sprint 3", "EXITOSA"));
    }

    // ------------------------------------------------------------------ apoyo

    private Cita cita(int dias, String hora, String correoTerapeuta, String servicio, String cliente, String cabina) {
        Usuario recepcion = usuario(dias >= 0 && cliente.equals("Mariana López") ? "cliente@spacita.com" : "recepcion@spacita.com");
        Servicio s = servicioPorNombre.get(servicio);
        Cita c = new Cita();
        c.setCliente(clientePorNombre.get(cliente));
        c.setServicio(s);
        c.setTerapeuta(terapeutas.findByUsuario(usuario(correoTerapeuta)).orElseThrow());
        c.setCabina(cabinaPorNombre.get(cabina));
        c.setFecha(hoy.plusDays(dias));
        c.setHoraInicio(LocalTime.parse(hora));
        c.setHoraFin(c.getHoraInicio().plusMinutes(s.getDuracionMin()));
        c.setFranja(festivos.franjaDe(c.getFecha()));
        c.setValor(s.valorPara(c.getFranja()));
        c.setEstado(EstadoCita.PROGRAMADA);
        c.setCreadaPor(recepcion);
        c.setCreadaEn(momento(c.getFecha().minusDays(2).atTime(9, 30)));
        citas.save(c);
        historial.registrar(c, null, firma(recepcion), c.getCreadaEn(),
                "Agendada · tarifa " + c.getFranja().getEtiqueta().toLowerCase() + " $" + c.getValor().toBigInteger());
        return c;
    }

    private void llegada(Cita c) {
        cambiar(c, EstadoCita.EN_SPA, usuario("recepcion@spacita.com"), inicio(c).minusMinutes(10), "El cliente llegó al spa");
    }

    private void valorar(Cita c, TipoPiel piel, String alergias, String contraindicaciones, String presion,
                         String observaciones, boolean apto) {
        Usuario t = c.getTerapeuta().getUsuario();
        Valoracion v = new Valoracion();
        v.setCita(c);
        v.setTipoPiel(piel);
        v.setAlergias(alergias);
        v.setContraindicaciones(contraindicaciones);
        v.setPresionArterial(presion);
        v.setObservaciones(observaciones);
        v.setApto(apto);
        v.setRegistradaPor(t);
        v.setFechaHora(momento(inicio(c).plusMinutes(5)));
        valoraciones.save(v);
        cambiar(c, apto ? EstadoCita.EN_ATENCION : EstadoCita.NO_APTA, t, inicio(c).plusMinutes(5),
                apto ? "Valoración: apto · piel " + piel.getEtiqueta().toLowerCase() : "Valoración: NO apto · " + observaciones);
    }

    private void atender(Cita c, TipoPiel piel, String alergias, String contraindicaciones, String presion,
                         String observaciones, String productos, String recomendaciones) {
        llegada(c);
        valorar(c, piel, alergias, contraindicaciones, presion, observaciones, true);
        c.setProductosUsados(productos);
        c.setRecomendaciones(recomendaciones);
        cambiar(c, EstadoCita.ATENDIDA, c.getTerapeuta().getUsuario(), LocalDateTime.of(c.getFecha(), c.getHoraFin()),
                "Servicio terminado; pasa a caja");
    }

    private void noApta(Cita c, String contraindicaciones, String presion, String observaciones) {
        llegada(c);
        valorar(c, TipoPiel.NORMAL, null, contraindicaciones, presion, observaciones, false);
    }

    private void pagar(Cita c, MetodoPago metodo, String referencia) {
        Usuario cajero = usuario("caja@spacita.com");
        LocalDateTime cuando = LocalDateTime.of(c.getFecha(), c.getHoraFin()).plusMinutes(10);
        Pago p = new Pago();
        p.setCita(c);
        p.setValor(c.getValor());
        p.setMetodo(metodo);
        p.setReferencia(referencia);
        p.setCajero(cajero);
        p.setFechaHora(momento(cuando));
        pagos.save(p);
        cambiar(c, EstadoCita.PAGADA, cajero, cuando,
                "Pago $" + c.getValor().toBigInteger() + " en " + metodo.getEtiqueta().toLowerCase());
    }

    private void devolucion(Cita c, long valor, String motivo, boolean aprobada, boolean entregada) {
        Usuario cajero = usuario("caja@spacita.com");
        Usuario gerente = usuario("gerente@spacita.com");
        LocalDateTime pedida = LocalDateTime.of(c.getFecha(), c.getHoraFin()).plusMinutes(30);
        Devolucion d = new Devolucion();
        d.setCita(c);
        d.setValor(BigDecimal.valueOf(valor));
        d.setMotivo(motivo);
        d.setSolicitadaPor(cajero);
        d.setSolicitadaEn(momento(pedida));
        d.setEstado(EstadoDevolucion.SOLICITADA);
        if (aprobada) {
            d.setEstado(EstadoDevolucion.APROBADA);
            d.setAutorizadaPor(gerente);
            d.setAutorizadaEn(momento(pedida.plusHours(2)));
            d.setComentario("Se aprueba: falla atribuible al spa");
        }
        if (entregada) {
            d.setEstado(EstadoDevolucion.ENTREGADA);
            d.setEntregadaPor(cajero);
            d.setEntregadaEn(momento(pedida.plusHours(3)));
        }
        devoluciones.save(d);
        if (entregada) {
            cambiar(c, EstadoCita.REEMBOLSADA, cajero, pedida.plusHours(3),
                    "Devolución #" + d.getId() + " de $" + valor + " entregada (autorizó " + gerente.getNombre() + ")");
        }
    }

    private void cancelar(Cita c, String motivo, String quien) {
        c.setMotivoCancelacion(motivo);
        Usuario u = quien.equals("cliente") && c.getCliente().getUsuario() != null
                ? c.getCliente().getUsuario() : usuario("recepcion@spacita.com");
        cambiar(c, EstadoCita.CANCELADA, u, inicio(c).minusDays(1), "Cancelada: " + motivo);
    }

    private void cambiar(Cita c, EstadoCita nuevo, Usuario quien, LocalDateTime cuando, String detalle) {
        EstadoCita anterior = c.cambiarEstado(nuevo);
        citas.save(c);
        historial.registrar(c, anterior, firma(quien), momento(cuando), detalle);
    }

    private LocalDateTime inicio(Cita c) {
        return LocalDateTime.of(c.getFecha(), c.getHoraInicio());
    }

    /** Ningún registro de prueba queda con fecha posterior al momento de la carga. */
    private LocalDateTime momento(LocalDateTime t) {
        return t.isAfter(ahora) ? ahora : t;
    }

    private Usuario usuario(String correo) {
        return usuarios.findByCorreoIgnoreCase(correo).orElseThrow();
    }

    private static String firma(Usuario u) {
        return u.getNombre() + " (" + u.getRol().getEtiqueta() + ")";
    }
}
