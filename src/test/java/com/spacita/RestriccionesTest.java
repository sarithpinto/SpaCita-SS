package com.spacita;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Controller;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica las condiciones del proyecto:
 * cliente-servidor (Spring MVC + Thymeleaf), sin API REST, sin microservicios,
 * sin MongoDB ni H2: base de datos aparte en PostgreSQL (Neon) y sin capa service.
 */
@SpringBootTest
class RestriccionesTest {

    @Autowired ApplicationContext ctx;
    @Autowired javax.sql.DataSource dataSource;

    @Test
    void noHayApiRest() {
        assertThat(ctx.getBeansWithAnnotation(RestController.class)).isEmpty();
        for (Object c : ctx.getBeansWithAnnotation(Controller.class).values()) {
            Class<?> clase = org.springframework.aop.support.AopUtils.getTargetClass(c);
            assertThat(clase.isAnnotationPresent(ResponseBody.class)).as(clase.getSimpleName()).isFalse();
            for (Method m : clase.getDeclaredMethods()) {
                assertThat(m.isAnnotationPresent(ResponseBody.class))
                        .as(clase.getSimpleName() + "." + m.getName()).isFalse();
            }
        }
    }

    @Test
    void esClienteServidorConVistasThymeleaf() {
        assertThat(ctx.getBeansWithAnnotation(Controller.class)).hasSizeGreaterThanOrEqualTo(10);
        assertThat(ctx.containsBean("thymeleafViewResolver")).isTrue();
    }

    @Test
    void usaPostgresqlSinH2NiMongo() throws Exception {
        try (var c = dataSource.getConnection()) {
            assertThat(c.getMetaData().getURL()).startsWith("jdbc:postgresql:");
            assertThat(c.getMetaData().getDatabaseProductName()).isEqualTo("PostgreSQL");
        }
        String pom = Files.readString(Path.of("pom.xml"));
        assertThat(pom).contains("<artifactId>postgresql</artifactId>")
                .doesNotContainIgnoringCase("h2database")
                .doesNotContainIgnoringCase("mysql-connector")
                .doesNotContainIgnoringCase("mongodb")
                .doesNotContainIgnoringCase("spring-cloud");
        assertThat(clasePresente("org.h2.Driver")).isFalse();
        assertThat(clasePresente("com.mongodb.client.MongoClient")).isFalse();
    }

    @Test
    void noHayCapaService() throws Exception {
        assertThat(ctx.getBeansWithAnnotation(Service.class)).isEmpty();
        try (var archivos = Files.walk(Path.of("src/main/java"))) {
            assertThat(archivos.filter(f -> f.getFileName().toString().endsWith("Service.java")).toList()).isEmpty();
        }
        assertThat(Files.exists(Path.of("src/main/java/com/spacita/service"))).isFalse();
    }

    @Test
    void esUnaSolaAplicacionSinMicroservicios() {
        // Un solo @SpringBootApplication y sin clientes de descubrimiento/Feign
        assertThat(ctx.getBeanNamesForAnnotation(org.springframework.boot.autoconfigure.SpringBootApplication.class))
                .hasSize(1);
        assertThat(clasePresente("org.springframework.cloud.client.discovery.DiscoveryClient")).isFalse();
        assertThat(Arrays.stream(ctx.getBeanDefinitionNames()).anyMatch(n -> n.toLowerCase().contains("feign"))).isFalse();
    }

    private boolean clasePresente(String nombre) {
        try {
            Class.forName(nombre);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
