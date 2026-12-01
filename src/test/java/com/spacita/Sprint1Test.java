package com.spacita;

import com.spacita.config.Modulo;
import com.spacita.repository.BitacoraRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
// Cada prueba se deshace al terminar: no deja datos nuevos en la base de Neon
@Transactional
class Sprint1Test {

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
    @Autowired BitacoraRepository bitacora;

    // HU-01: los 10 roles inician sesión con correo y contraseña
    @ParameterizedTest(name = "{0} inicia sesión")
    @CsvSource({"admin@spacita.com", "gerente@spacita.com", "recepcion@spacita.com", "caja@spacita.com",
            "coordinacion@spacita.com", "rrhh@spacita.com", "mantenimiento@spacita.com",
            "terapeuta@spacita.com", "auditor@spacita.com", "cliente@spacita.com"})
    void cadaRolIniciaSesion(String correo) throws Exception {
        mvc.perform(formLogin("/login").userParameter("correo").user(correo).password("Spa2026*"))
                .andExpect(authenticated())
                .andExpect(redirectedUrl("/inicio"));
    }

    @Test
    void claveIncorrectaSeRechazaYQuedaEnBitacora() throws Exception {
        long antes = bitacora.count();
        mvc.perform(formLogin("/login").userParameter("correo").user("admin@spacita.com").password("mala"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
        assertThat(bitacora.count()).isEqualTo(antes + 1);
    }

    @Test
    void landingEsPublicaYMuestraServicios() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Masaje relajante")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("$120.000")));
    }

    @Test
    void sinSesionRedirigeAlLogin() throws Exception {
        mvc.perform(get("/clientes")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    // HU-04: cada rol ve en el menú solo sus opciones y el resto responde 403
    @ParameterizedTest(name = "{0} solo ve sus opciones")
    @CsvSource({"ADMIN", "GERENTE", "RECEPCIONISTA", "CAJERO", "COORDINADOR",
            "RRHH", "MANTENIMIENTO", "TERAPEUTA", "AUDITOR", "CLIENTE"})
    void menuYPermisosPorRol(String rol) throws Exception {
        String correo = switch (rol) {
            case "ADMIN" -> "admin@spacita.com";
            case "GERENTE" -> "gerente@spacita.com";
            case "RECEPCIONISTA" -> "recepcion@spacita.com";
            case "CAJERO" -> "caja@spacita.com";
            case "COORDINADOR" -> "coordinacion@spacita.com";
            case "RRHH" -> "rrhh@spacita.com";
            case "MANTENIMIENTO" -> "mantenimiento@spacita.com";
            case "TERAPEUTA" -> "terapeuta@spacita.com";
            case "AUDITOR" -> "auditor@spacita.com";
            default -> "cliente@spacita.com";
        };
        MvcResult r = mvc.perform(get("/inicio").with(user(correo).roles(rol)))
                .andExpect(status().isOk()).andReturn();
        String html = r.getResponse().getContentAsString();

        for (Modulo m : Modulo.values()) {
            boolean debeVer = m.puedeVer(rol);
            assertThat(html.contains("href=\"" + m.getUrl() + "\""))
                    .as(rol + " -> " + m).isEqualTo(debeVer);
            mvc.perform(get(m.getUrl()).with(user(correo).roles(rol)))
                    .andExpect(debeVer ? status().isOk() : status().isForbidden());
        }
    }

    @Test
    void accesoDenegadoQuedaEnBitacora() throws Exception {
        long antes = bitacora.count();
        mvc.perform(get("/usuarios").with(user("caja@spacita.com").roles("CAJERO")))
                .andExpect(status().isForbidden());
        assertThat(bitacora.count()).isEqualTo(antes + 1);
    }

    @Test
    void gerenteConsultaServiciosPeroNoPuedeCrearlos() throws Exception {
        mvc.perform(get("/servicios").with(user("gerente@spacita.com").roles("GERENTE")))
                .andExpect(status().isOk());
        mvc.perform(get("/servicios/nuevo").with(user("gerente@spacita.com").roles("GERENTE")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/servicios/guardar").with(csrf()).with(user("gerente@spacita.com").roles("GERENTE")))
                .andExpect(status().isForbidden());
    }

    // HU-05: el Administrador registra un servicio con sus tres tarifas
    @Test
    void adminRegistraServicioConTarifas() throws Exception {
        mvc.perform(post("/servicios/guardar").with(csrf()).with(user("admin@spacita.com").roles("ADMIN"))
                        .param("nombre", "Masaje prenatal").param("duracionMin", "60")
                        .param("tarifaEntreSemana", "130000").param("tarifaFinDeSemana", "143000")
                        .param("tarifaFestivo", "156000"))
                .andExpect(redirectedUrl("/servicios"));
        mvc.perform(get("/servicios").with(user("admin@spacita.com").roles("ADMIN")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Masaje prenatal")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("$156.000")));
    }

    // Recepcionista registra clientes; documento duplicado se rechaza
    @Test
    void recepcionistaRegistraClienteYRechazaDocumentoDuplicado() throws Exception {
        mvc.perform(post("/clientes/guardar").with(csrf()).with(user("recepcion@spacita.com").roles("RECEPCIONISTA"))
                        .param("nombres", "Laura Prada").param("documento", "1090111222")
                        .param("telefono", "3001112233").param("correo", "laura.prada@correo.com"))
                .andExpect(redirectedUrl("/clientes"));
        mvc.perform(post("/clientes/guardar").with(csrf()).with(user("recepcion@spacita.com").roles("RECEPCIONISTA"))
                        .param("nombres", "Otra persona").param("documento", "1090111222")
                        .param("telefono", "3001112233").param("correo", "otra@correo.com"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Ya existe un cliente con ese documento")));
    }

    // Asistencia: entrada a las 8:25 con hora esperada 8:00 + 10 min => TARDE; no se puede marcar dos veces
    @Test
    void empleadoMarcaEntradaTardeYNoPuedeRepetir() throws Exception {
        mvc.perform(post("/mi-asistencia/entrada").with(csrf()).with(user("caja@spacita.com").roles("CAJERO")))
                .andExpect(flash().attribute("ok", "Entrada registrada a las 08:25 (TARDE)"));
        mvc.perform(post("/mi-asistencia/entrada").with(csrf()).with(user("caja@spacita.com").roles("CAJERO")))
                .andExpect(flash().attribute("error", "Ya registraste tu asistencia de hoy"));
    }

    @Test
    void clienteNoTieneAsistencia() throws Exception {
        mvc.perform(post("/mi-asistencia/entrada").with(csrf()).with(user("cliente@spacita.com").roles("CLIENTE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void rrhhRegistraAusenciaConMotivoObligatorio() throws Exception {
        mvc.perform(post("/asistencias/guardar").with(csrf()).with(user("rrhh@spacita.com").roles("RRHH"))
                        .param("usuarioId", "11").param("fecha", "2026-11-17").param("estado", "AUSENTE"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("escribe el motivo")));
        mvc.perform(post("/asistencias/guardar").with(csrf()).with(user("rrhh@spacita.com").roles("RRHH"))
                        .param("usuarioId", "11").param("fecha", "2026-11-17").param("estado", "AUSENTE")
                        .param("observacion", "Incapacidad médica"))
                .andExpect(redirectedUrl("/asistencias"));
    }

    // HU-07: disponibilidad. El 16-nov fue festivo; el 21-nov es sábado (fin de semana)
    @Test
    void disponibilidadAplicaFranjaFinDeSemana() throws Exception {
        mvc.perform(get("/disponibilidad").param("servicioId", "1").param("fecha", "2026-11-21")
                        .with(user("cliente@spacita.com").roles("CLIENTE")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Fin de semana")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("$132.000")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Valentina Gómez")));
    }

    @Test
    void terapeutaAusenteNoApareceDisponible() throws Exception {
        // Sofía Rojas (usuario 11) queda ausente hoy y ofrece Limpieza facial (servicio 4)
        mvc.perform(post("/asistencias/guardar").with(csrf()).with(user("rrhh@spacita.com").roles("RRHH"))
                .param("usuarioId", "11").param("fecha", "2026-11-17").param("estado", "AUSENTE")
                .param("observacion", "Incapacidad"));
        mvc.perform(get("/disponibilidad").param("servicioId", "4").param("fecha", "2026-11-17")
                        .with(user("recepcion@spacita.com").roles("RECEPCIONISTA")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Sofía Rojas"))))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Natalia Rincón")));
    }

    // HU-08: autorregistro de cliente
    @Test
    void clienteSeRegistraEIniciaSesion() throws Exception {
        mvc.perform(post("/registro").with(csrf())
                        .param("nombres", "Paula Niño").param("documento", "1005556677")
                        .param("telefono", "3209998877").param("correo", "paula@correo.com")
                        .param("password", "Clave1234").param("aceptaDatos", "true"))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(formLogin("/login").userParameter("correo").user("paula@correo.com").password("Clave1234"))
                .andExpect(authenticated().withRoles("CLIENTE"));
    }

    @Test
    void hayDiezRoles() {
        long roles = Arrays.stream(Modulo.values()).flatMap(m -> m.getVerRoles().stream()).distinct().count();
        assertThat(roles).isEqualTo(10);
    }
}
