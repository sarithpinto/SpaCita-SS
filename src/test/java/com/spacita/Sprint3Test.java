package com.spacita;

import com.spacita.dto.DisponibilidadResultado;
import com.spacita.model.*;
import com.spacita.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Sprint 3: agenda de citas, valoración (análisis), cierre de la sesión, caja,
 * devoluciones autorizadas por la Gerencia, trazabilidad, reportes y auditoría.
 * Cada prueba se deshace al terminar (@Transactional).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class Sprint3Test {

    /** Reloj fijo: martes 17 de noviembre de 2026, 8:25 a. m. (hora Colombia). */
    @TestConfiguration
    static class RelojFijo {
        @Bean
        @Primary
        Clock relojFijo() {
            return Clock.fixed(LocalDateTime.of(2026, 11, 17, 8, 25)
                    .atZone(ZoneId.of("America/Bogota")).toInstant(), ZoneId.of("America/Bogota"));
        }
    }

    @Autowired MockMvc mvc;
    @Autowired CitaRepository citas;
    @Autowired CitaHistorialRepository historial;
    @Autowired PagoRepository pagos;
    @Autowired DevolucionRepository devoluciones;
    @Autowired ClienteRepository clientes;
    @Autowired ServicioRepository servicios;
    @Autowired TerapeutaRepository terapeutas;
    @Autowired JdbcTemplate jdbc;

    // ------------------------------------------------------------------ REQ-12: agendar

    @Test
    void recepcionAgendaConTarifaDeFinDeSemanaYQuedaEnHistorial() throws Exception {
        Long id = agendar("Ricardo Fuentes", "Masaje relajante", "Camila Duarte", "2026-11-21", "10:00");
        Cita c = citas.findById(id).orElseThrow();
        assertThat(c.getEstado()).isEqualTo(EstadoCita.PROGRAMADA);
        assertThat(c.getFranja()).isEqualTo(Franja.FIN_DE_SEMANA);
        assertThat(c.getValor()).isEqualByComparingTo("132000");
        assertThat(c.getHoraFin()).isEqualTo(LocalTime.of(11, 0));
        assertThat(historial.findByCitaIdOrderByFechaHoraAscIdAsc(id)).hasSize(1);
    }

    @Test
    void noSeAgendaSiLaTerapeutaYaTieneCitaQueSeCruza() throws Exception {
        agendar("Ricardo Fuentes", "Masaje relajante", "Camila Duarte", "2026-11-21", "10:00");
        postAgendar("Diana Castellanos", "Reflexología podal", "Camila Duarte", "2026-11-21", "10:30")
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("ya tiene una cita que se cruza")));
    }

    @Test
    void noSeAgendaConTerapeutaNoHabilitadaNiFueraDeHorario() throws Exception {
        postAgendar("Ricardo Fuentes", "Masaje relajante", "Sofía Rojas", "2026-11-23", "11:00")
                .andExpect(content().string(containsString("no está habilitada")));
        postAgendar("Ricardo Fuentes", "Masaje relajante", "Camila Duarte", "2026-11-23", "15:30")
                .andExpect(content().string(containsString("dentro del horario")));
        postAgendar("Ricardo Fuentes", "Masaje relajante", "Camila Duarte", "2026-11-17", "08:00")
                .andExpect(content().string(containsString("ya pasó")));
    }

    @Test
    void disponibilidadYaNoMuestraLaHoraAgendada() throws Exception {
        agendar("Ricardo Fuentes", "Masaje relajante", "Camila Duarte", "2026-11-21", "10:00");
        MvcResult r = mvc.perform(get("/disponibilidad").param("servicioId", servicio("Masaje relajante").toString())
                        .param("fecha", "2026-11-21").with(user("recepcion@spacita.com").roles("RECEPCIONISTA")))
                .andExpect(status().isOk()).andReturn();
        DisponibilidadResultado res = (DisponibilidadResultado) r.getModelAndView().getModel().get("r");
        var camila = res.terapeutas().stream().filter(t -> t.terapeuta().getNombre().equals("Camila Duarte")).findFirst().orElseThrow();
        assertThat(camila.horas()).doesNotContain(LocalTime.of(10, 0)).contains(LocalTime.of(11, 0));
    }

    // ------------------------------------------------------------------ Flujo completo

    @Test
    void flujoCompletoValoracionAtencionPagoYDevolucionAutorizada() throws Exception {
        Long id = agendar("Tatiana Ardila", "Reflexología podal", "Camila Duarte", "2026-11-17", "10:00");

        // Recepción registra la llegada
        mvc.perform(post("/citas/" + id + "/llegada").with(csrf()).with(user("recepcion@spacita.com").roles("RECEPCIONISTA")))
                .andExpect(redirectedUrl("/citas/" + id));
        assertThat(estado(id)).isEqualTo(EstadoCita.EN_SPA);

        // Otra terapeuta no puede valorar la cita (403)
        mvc.perform(post("/atencion/" + id + "/valoracion").with(csrf()).with(user("terapeuta@spacita.com").roles("TERAPEUTA"))
                        .param("tipoPiel", "NORMAL").param("apto", "true"))
                .andExpect(status().isForbidden());

        // La terapeuta asignada valora: apto
        mvc.perform(post("/atencion/" + id + "/valoracion").with(csrf()).with(user("camila.duarte@spacita.com").roles("TERAPEUTA"))
                        .param("tipoPiel", "SECA").param("presionArterial", "120/80").param("apto", "true"))
                .andExpect(redirectedUrl("/atencion/" + id));
        assertThat(estado(id)).isEqualTo(EstadoCita.EN_ATENCION);

        // Termina el servicio: las recomendaciones son obligatorias
        mvc.perform(post("/atencion/" + id + "/finalizar").with(csrf()).with(user("camila.duarte@spacita.com").roles("TERAPEUTA")))
                .andExpect(flash().attribute("error", containsString("recomendaciones")));
        mvc.perform(post("/atencion/" + id + "/finalizar").with(csrf()).with(user("camila.duarte@spacita.com").roles("TERAPEUTA"))
                        .param("productosUsados", "Crema de menta").param("recomendaciones", "Caminar descalzo 10 minutos"))
                .andExpect(redirectedUrl("/atencion/" + id));
        assertThat(estado(id)).isEqualTo(EstadoCita.ATENDIDA);

        // Caja cobra: tarjeta exige número de aprobación; el valor es el de la tarifa
        mvc.perform(post("/pagos/" + id + "/cobrar").with(csrf()).with(user("caja@spacita.com").roles("CAJERO"))
                        .param("metodo", "TARJETA"))
                .andExpect(flash().attribute("error", containsString("número de aprobación")));
        mvc.perform(post("/pagos/" + id + "/cobrar").with(csrf()).with(user("caja@spacita.com").roles("CAJERO"))
                        .param("metodo", "TARJETA").param("referencia", "APR-1234"))
                .andExpect(redirectedUrl("/pagos"));
        assertThat(estado(id)).isEqualTo(EstadoCita.PAGADA);
        assertThat(pagos.findByCitaId(id).orElseThrow().getValor()).isEqualByComparingTo("70000");

        // Devolución: Caja solicita, Caja NO puede autorizar, Gerencia autoriza, Caja entrega
        mvc.perform(post("/devoluciones/solicitar").with(csrf()).with(user("caja@spacita.com").roles("CAJERO"))
                        .param("citaId", id.toString()).param("valor", "80000").param("motivo", "Cliente inconforme con el servicio"))
                .andExpect(content().string(containsString("No se puede devolver más de lo pagado")));
        mvc.perform(post("/devoluciones/solicitar").with(csrf()).with(user("caja@spacita.com").roles("CAJERO"))
                        .param("citaId", id.toString()).param("valor", "30000").param("motivo", "Cliente inconforme con el servicio"))
                .andExpect(redirectedUrl("/devoluciones"));
        Devolucion d = devoluciones.findByCitaIdOrderBySolicitadaEnAsc(id).get(0);
        assertThat(d.getEstado()).isEqualTo(EstadoDevolucion.SOLICITADA);

        mvc.perform(post("/devoluciones/" + d.getId() + "/entregar").with(csrf()).with(user("caja@spacita.com").roles("CAJERO")))
                .andExpect(flash().attribute("error", containsString("no está autorizada")));
        mvc.perform(post("/devoluciones/" + d.getId() + "/aprobar").with(csrf()).with(user("caja@spacita.com").roles("CAJERO")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/devoluciones/" + d.getId() + "/aprobar").with(csrf()).with(user("gerente@spacita.com").roles("GERENTE"))
                        .param("comentario", "Se aprueba"))
                .andExpect(redirectedUrl("/devoluciones"));
        mvc.perform(post("/devoluciones/" + d.getId() + "/entregar").with(csrf()).with(user("caja@spacita.com").roles("CAJERO")))
                .andExpect(redirectedUrl("/devoluciones"));

        assertThat(devoluciones.findById(d.getId()).orElseThrow().getEstado()).isEqualTo(EstadoDevolucion.ENTREGADA);
        assertThat(estado(id)).isEqualTo(EstadoCita.REEMBOLSADA);
        // Trazabilidad: agendada, llegada, valoración, atendida, pagada, reembolsada
        assertThat(historial.findByCitaIdOrderByFechaHoraAscIdAsc(id)).hasSize(6);
    }

    @Test
    void clienteNoAptoExigeMotivoYLiberaElHorario() throws Exception {
        Long id = agendar("Tatiana Ardila", "Reflexología podal", "Camila Duarte", "2026-11-17", "11:00");
        mvc.perform(post("/citas/" + id + "/llegada").with(csrf()).with(user("recepcion@spacita.com").roles("RECEPCIONISTA")));
        mvc.perform(post("/atencion/" + id + "/valoracion").with(csrf()).with(user("camila.duarte@spacita.com").roles("TERAPEUTA"))
                        .param("tipoPiel", "NORMAL").param("apto", "false"))
                .andExpect(content().string(containsString("escribe el motivo")));
        mvc.perform(post("/atencion/" + id + "/valoracion").with(csrf()).with(user("camila.duarte@spacita.com").roles("TERAPEUTA"))
                        .param("tipoPiel", "NORMAL").param("apto", "false").param("observaciones", "Herida abierta en el pie"))
                .andExpect(redirectedUrl("/atencion/" + id));
        assertThat(estado(id)).isEqualTo(EstadoCita.NO_APTA);
        // La hora queda libre para otro cliente
        agendar("Julián Pinto", "Reflexología podal", "Camila Duarte", "2026-11-17", "11:00");
    }

    @Test
    void noSeCobraUnaCitaQueNoFueAtendida() throws Exception {
        Long id = agendar("Ricardo Fuentes", "Masaje relajante", "Camila Duarte", "2026-11-23", "09:00");
        mvc.perform(post("/pagos/" + id + "/cobrar").with(csrf()).with(user("caja@spacita.com").roles("CAJERO"))
                        .param("metodo", "EFECTIVO"))
                .andExpect(flash().attribute("error", containsString("no puede pasar a pagada")));
        assertThat(pagos.existsByCitaId(id)).isFalse();
    }

    // ------------------------------------------------------------------ Cliente

    @Test
    void clienteAgendaYCancelaSuCitaPeroNoLaDeOtro() throws Exception {
        mvc.perform(post("/mis-citas/guardar").with(csrf()).with(user("cliente@spacita.com").roles("CLIENTE"))
                        .param("servicioId", servicio("Masaje relajante").toString()).param("fecha", "2026-11-24")
                        .param("terapeutaId", terapeuta("Valentina Gómez").toString()).param("horaInicio", "09:00"))
                .andExpect(redirectedUrl("/mis-citas"));
        Cita propia = citas.findByClienteOrderByFechaDescHoraInicioDesc(cliente("Mariana López")).stream()
                .filter(c -> c.getFecha().equals(LocalDate.of(2026, 11, 24))).findFirst().orElseThrow();
        mvc.perform(post("/mis-citas/" + propia.getId() + "/cancelar").with(csrf()).with(user("cliente@spacita.com").roles("CLIENTE")))
                .andExpect(redirectedUrl("/mis-citas"));
        assertThat(estado(propia.getId())).isEqualTo(EstadoCita.CANCELADA);

        Long ajena = agendar("Ricardo Fuentes", "Masaje relajante", "Camila Duarte", "2026-11-24", "10:00");
        mvc.perform(post("/mis-citas/" + ajena + "/cancelar").with(csrf()).with(user("cliente@spacita.com").roles("CLIENTE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void clienteNoCancelaConMenosDeDosHorasDeAnticipacion() throws Exception {
        mvc.perform(post("/mis-citas/guardar").with(csrf()).with(user("cliente@spacita.com").roles("CLIENTE"))
                        .param("servicioId", servicio("Reflexología podal").toString()).param("fecha", "2026-11-17")
                        .param("terapeutaId", terapeuta("Camila Duarte").toString()).param("horaInicio", "10:00"))
                .andExpect(redirectedUrl("/mis-citas"));
        Cita c = citas.findByClienteOrderByFechaDescHoraInicioDesc(cliente("Mariana López")).stream()
                .filter(x -> x.getFecha().equals(LocalDate.of(2026, 11, 17)) && x.getHoraInicio().equals(LocalTime.of(10, 0)))
                .findFirst().orElseThrow();
        mvc.perform(post("/mis-citas/" + c.getId() + "/cancelar").with(csrf()).with(user("cliente@spacita.com").roles("CLIENTE")))
                .andExpect(flash().attribute("error", containsString("2 horas antes")));
        assertThat(estado(c.getId())).isEqualTo(EstadoCita.PROGRAMADA);
    }

    // ------------------------------------------------------------------ Auditoría y reportes

    @Test
    void elHistorialDeUnaCitaNoSePuedeModificar() throws Exception {
        Long id = agendar("Ricardo Fuentes", "Masaje relajante", "Camila Duarte", "2026-11-23", "09:00");
        assertThatThrownBy(() -> jdbc.update("update cita_historial set usuario = 'otro' where cita_id = ?", id))
                .hasMessageContaining("no se puede modificar");
    }

    @Test
    void reportesYAuditoriaSoloParaSusRoles() throws Exception {
        mvc.perform(get("/reportes").with(user("gerente@spacita.com").roles("GERENTE")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Ingresos cobrados")));
        mvc.perform(get("/auditoria").with(user("auditor@spacita.com").roles("AUDITOR")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("AUD-01")));
        mvc.perform(get("/auditoria").with(user("gerente@spacita.com").roles("GERENTE")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/citas/nuevo").with(user("auditor@spacita.com").roles("AUDITOR")))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ apoyo

    private org.springframework.test.web.servlet.ResultActions postAgendar(String cliente, String servicio, String terapeuta,
                                                                           String fecha, String hora) throws Exception {
        return mvc.perform(post("/citas/guardar").with(csrf()).with(user("recepcion@spacita.com").roles("RECEPCIONISTA"))
                .param("clienteId", cliente(cliente).getId().toString())
                .param("servicioId", servicio(servicio).toString())
                .param("terapeutaId", terapeuta(terapeuta).toString())
                .param("fecha", fecha).param("horaInicio", hora));
    }

    /** Agenda con Recepción y devuelve el id de la cita creada. */
    private Long agendar(String cliente, String servicio, String terapeuta, String fecha, String hora) throws Exception {
        String url = postAgendar(cliente, servicio, terapeuta, fecha, hora)
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        assertThat(url).startsWith("/citas/");
        return Long.valueOf(url.substring("/citas/".length()));
    }

    private EstadoCita estado(Long id) {
        return citas.findById(id).orElseThrow().getEstado();
    }

    private Cliente cliente(String nombres) {
        return clientes.findAllByOrderByNombres().stream().filter(c -> c.getNombres().equals(nombres)).findFirst().orElseThrow();
    }

    private Long servicio(String nombre) {
        return servicios.findByActivoTrueOrderByNombre().stream().filter(s -> s.getNombre().equals(nombre))
                .findFirst().orElseThrow().getId();
    }

    private Long terapeuta(String nombre) {
        return terapeutas.findAllByOrderByNombre().stream().filter(t -> t.getNombre().equals(nombre))
                .findFirst().orElseThrow().getId();
    }
}
