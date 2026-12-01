# SpaCita — versión final (Sprint 3)

Sistema web para la gestión de un spa: acceso por rol (10 roles), catálogo con tarifas por franja, terapeutas, cabinas, clientes, asistencias del personal y, en el Sprint 3, **agenda de citas, valoración del cliente, caja, devoluciones autorizadas por la Gerencia, trazabilidad, auditoría y reportes**.

Java 21 · Spring Boot 3.5 · Spring Security · Spring Data JPA · Thymeleaf · Bootstrap · **PostgreSQL en Neon** · Flyway

## Qué trae el Sprint 3

| Lo que pide el sprint | Cómo quedó en SpaCita | Dónde |
|---|---|---|
| Análisis pericial y digital | **Valoración del cliente** antes del servicio: tipo de piel, alergias, contraindicaciones, presión y resultado apto/no apto, con alerta de antecedentes de visitas anteriores; al terminar, **nota de la sesión** (productos y recomendaciones). **Reportes e indicadores** con ingresos, servicios, terapeutas y puntualidad | `/atencion`, `/reportes` |
| Auditoría | **Panel de auditoría** con 6 controles automáticos (AUD-01 a AUD-06), accesos denegados, inicios fallidos y **trazabilidad completa** de cada cita (historial que no se puede editar ni borrar) | `/auditoria`, `/citas/{id}` |
| Entrega autorizada por el Fiscal | **Devoluciones autorizadas por la Gerencia**: Caja solicita, solo la Gerencia autoriza (nunca quien solicitó) y Caja entrega únicamente lo autorizado | `/devoluciones` |
| Versión final | Agenda de citas completa, caja, disponibilidad que descuenta citas, pruebas automáticas, especificación v3 y versión 1.0.0 | todo el proyecto |

### Diseño con fotos

- **Página principal:** portada con fotos que cambian solas (carrusel con efecto de acercamiento), frase que va rotando, tarjetas de servicios con foto, galería "Conoce el spa", fondo con foto en "Por qué SpaCita" y bloques que aparecen al bajar.
- **Inicio de sesión y registro:** panel con fotos que se alternan a la izquierda.
- **Dentro de la app:** saludo con foto y fecha en el inicio, foto de cada servicio en Servicios, Disponibilidad y Mis citas.

Las fotos son de [Pexels](https://www.pexels.com) (uso libre) y se cargan desde internet, igual que Bootstrap. Las direcciones están en `config/Fotos.java`; si alguna no carga se ve un fondo verde. Para usar fotos propias, ponlas en `src/main/resources/static/img/` y cambia las direcciones en esa clase.

### Flujo de una cita

```
PROGRAMADA ──(recepción: llegada)──► EN_SPA ──(terapeuta: valoración)──► EN_ATENCION ──(terapeuta: terminar)──► ATENDIDA ──(caja: cobro)──► PAGADA
     │                                  │                                     └──► NO_APTA (no se cobra, libera la hora)                    │
     └──────────── CANCELADA ◄──────────┘                                                                                                   ▼
                                                                       (caja solicita → gerencia autoriza → caja entrega)  ──►  REEMBOLSADA
```

Cada flecha queda en el **historial de la cita** (quién, cuándo, de qué estado a cuál) y en la **bitácora**.

### Base de datos

El script nuevo `src/main/resources/db/migration/V2__sprint3_citas_auditoria.sql` agrega las tablas `citas`, `cita_historial` (con trigger que impide editarla o borrarla), `valoraciones`, `pagos` y `devoluciones` (con restricciones que impiden que quien solicita autorice y que se entregue dinero sin autorización). **No borra nada**: en tu base de Neon solo agrega lo nuevo la primera vez que arranques la app.

`config/DatosSprint3.java` carga citas de prueba alrededor de la fecha en que arranques (semana anterior, hoy y próximos días), con valoraciones, pagos, una devolución entregada, otra pendiente de autorización y dos casos que la auditoría detecta como hallazgo.

## Arquitectura y restricciones del curso

- **Cliente-servidor:** una sola aplicación Spring Boot. El navegador pide páginas y el servidor responde con HTML (Thymeleaf).
- **Sin microservicios y sin API REST:** solo `@Controller` que devuelven vistas.
- **Base de datos:** PostgreSQL en Neon. Sin H2 y sin MongoDB. Tablas con Flyway; Hibernate solo valida (`ddl-auto=validate`).
- **Sin capa `service`:** los controladores usan directamente los repositorios JPA.
- **Configuración** en `application.properties` y credenciales en `.env`.

## Cómo correrlo

1. Revisa que en la carpeta del proyecto esté el archivo **`.env`** con los datos de Neon (ejemplo en `.env.example`).
2. **Opción rápida:** doble clic en `INICIAR_SPACITA.bat` y abre http://localhost:8081 .
3. **Desde Spring Tools (STS):** File → Import → Maven → Existing Maven Projects → carpeta `spacita` → clic derecho → Maven → Update Project → Run As → Spring Boot App → http://localhost:8081

**Volver a los datos iniciales:** en el SQL Editor de Neon ejecuta `drop schema public cascade; create schema public;` y vuelve a arrancar la app.

## Usuarios de prueba (contraseña de todos: `Spa2026*`)

| Rol | Correo | Qué hace en la versión final |
|---|---|---|
| Administrador | admin@spacita.com | Todo: usuarios, catálogo, agenda, atención (consulta), caja (consulta), reportes, auditoría, bitácora |
| Gerente | gerente@spacita.com | Consulta agenda, caja y asistencias; **autoriza o rechaza devoluciones**; reportes |
| Recepcionista | recepcion@spacita.com | Registra clientes; **agenda, registra llegada y cancela citas** |
| Cajero | caja@spacita.com | **Cobra citas atendidas; solicita y entrega devoluciones** |
| Coordinador de terapeutas | coordinacion@spacita.com | Registra terapeutas; consulta agenda y atención de cada terapeuta |
| Talento humano | rrhh@spacita.com | Registra y corrige asistencias |
| Mantenimiento | mantenimiento@spacita.com | Registra cabinas y su estado |
| Terapeuta | terapeuta@spacita.com | **Su agenda del día: valoración del cliente y cierre del servicio** |
| Auditor | auditor@spacita.com | Solo consulta: **auditoría, trazabilidad**, caja, devoluciones, reportes, bitácora |
| Cliente | cliente@spacita.com | **Agenda y cancela sus citas**; perfil; catálogo; disponibilidad |

Otras terapeutas: sofia.rojas@, camila.duarte@ y natalia.rincon@spacita.com (misma contraseña).

## Demo sugerida (5 minutos)

1. **Recepción** → Disponibilidad → elige servicio y fecha → clic en una hora → agenda la cita.
2. Recepción → Agenda → abre la cita de hoy → **Registrar llegada**.
3. **Terapeuta** → Atención → **Valorar** (apto / no apto) → **Terminar servicio** con recomendaciones.
4. **Caja** → Caja y pagos → **Cobrar**. Luego Devoluciones → **Solicitar devolución**.
5. **Gerente** → Devoluciones → **Autorizar**. Caja → **Entregar**.
6. **Auditor** → Auditoría: controles, hallazgos y trazabilidad de la cita.
7. **Gerente** → Reportes e indicadores.

## Pruebas

En STS: clic derecho en `src/test/java` → Run As → JUnit Test. Cada prueba se deshace al terminar.

- `Sprint1Test`: inicio de sesión de los 10 roles, menú y 403 por rol, bitácora, catálogo, clientes, asistencias, disponibilidad, autorregistro.
- `Sprint3Test`: tarifa al agendar, cruces de horario, terapeuta no habilitada o fuera de horario, disponibilidad que descuenta citas, flujo completo (llegada → valoración → atención → pago → devolución autorizada), cliente no apto, cobro indebido, cancelación del cliente (propia, ajena y con menos de 2 horas), historial inalterable, permisos de reportes y auditoría.
- `RestriccionesTest`: sin API REST, cliente-servidor, una sola aplicación, PostgreSQL sin H2 ni MongoDB y sin capa `service`.
