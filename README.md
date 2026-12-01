# 🌿 SpaCita — Sistema Integral de Gestión de Spas

<div align="center">

**Organizando el bienestar, una cita a la vez.**

Sistema web para la administración integral de un spa, que centraliza la gestión de clientes, servicios, terapeutas, cabinas, citas, pagos y procesos administrativos.

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen?logo=springboot)
![Spring Security](https://img.shields.io/badge/Spring%20Security-Security-green?logo=springsecurity)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Neon-blue?logo=postgresql)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-Template-green?logo=thymeleaf)
![Maven](https://img.shields.io/badge/Maven-Build-red?logo=apachemaven)

</div>

---

## 📖 Descripción del proyecto

**SpaCita** es una aplicación web desarrollada para facilitar la administración y gestión de un centro de spa.

Su objetivo es centralizar las operaciones del establecimiento en una sola plataforma, permitiendo organizar las citas, administrar los servicios, gestionar clientes y terapeutas, controlar los pagos y realizar seguimiento de las actividades del negocio.

El sistema cuenta con un modelo de acceso basado en roles, donde cada usuario dispone de funcionalidades y permisos de acuerdo con sus responsabilidades.

Esta versión corresponde a la **versión final 1.0.0 — Sprint 3**, que incorpora los módulos de agenda, valoración del cliente, caja, devoluciones, trazabilidad, auditoría y reportes.

## ✨ Características principales

| Módulo | Funcionalidades |
|---|---|
| 👥 Usuarios y roles | Acceso diferenciado para 10 roles del sistema. |
| 💆 Servicios | Catálogo de servicios y tarifas según franja horaria. |
| 📅 Agenda de citas | Programación, disponibilidad, llegada y cancelación de citas. |
| 🧑 Clientes | Registro y administración de información de clientes. |
| 🩺 Valoración | Registro de alergias, contraindicaciones, tipo de piel y resultado de aptitud. |
| 🧖 Terapeutas | Administración del personal y consulta de sus agendas. |
| 🏢 Cabinas | Registro y control del estado de las cabinas. |
| 💳 Caja y pagos | Cobro de servicios atendidos y registro de pagos. |
| ↩️ Devoluciones | Solicitud, autorización de Gerencia y entrega por Caja. |
| 📊 Reportes | Indicadores de ingresos, servicios, terapeutas y puntualidad. |
| 🔎 Auditoría | Controles automáticos, accesos denegados y trazabilidad de citas. |
| 🕒 Asistencias | Registro y seguimiento de la asistencia del personal. |

## 👤 Roles del sistema

SpaCita implementa 10 roles con permisos diferenciados:

| Rol | Responsabilidad principal |
|---|---|
| Administrador | Administración general del sistema. |
| Gerente | Supervisión y autorización de devoluciones. |
| Recepcionista | Registro de clientes y gestión de citas. |
| Cajero | Cobros y gestión de devoluciones. |
| Coordinador de terapeutas | Administración y seguimiento de terapeutas. |
| Talento humano | Registro y corrección de asistencias. |
| Mantenimiento | Registro y control de cabinas. |
| Terapeuta | Valoración del cliente y atención del servicio. |
| Auditor | Consulta de auditoría, trazabilidad e informes. |
| Cliente | Consulta de servicios y gestión de sus propias citas. |

## 📅 Flujo de atención de una cita

El sistema implementa un flujo de atención que permite controlar cada etapa del servicio:

```text
PROGRAMADA
    |
    v
  EN_SPA
    |
    v
EN_ATENCION
    |
    v
  ATENDIDA
    |
    v
   PAGADA
```

También contempla situaciones especiales:

- **CANCELADA:** cuando una cita es cancelada.
- **NO_APTA:** cuando la valoración determina que el cliente no puede recibir el servicio.
- **REEMBOLSADA:** cuando se completa el proceso de devolución autorizado.

El proceso de devolución sigue un control de responsabilidades:

1. Caja solicita la devolución.
2. Gerencia autoriza o rechaza la solicitud.
3. Caja entrega el dinero únicamente cuando existe autorización.

Cada cambio de estado queda registrado en el historial de la cita, incluyendo quién realizó la operación y cuándo ocurrió.

## 🖥️ Diseño e interfaz

SpaCita cuenta con una interfaz web que incorpora elementos visuales para mejorar la experiencia de navegación.

Entre sus elementos se encuentran:

- Página principal con carrusel de fotografías.
- Tarjetas visuales para los servicios.
- Galería de imágenes del spa.
- Pantallas de inicio de sesión y registro.
- Paneles de trabajo según el rol del usuario.
- Imágenes asociadas a servicios y secciones de la aplicación.

Las fotografías utilizadas provienen de Pexels y se cargan desde internet.

## 📸 Capturas de pantalla

A continuación se presentarán algunas de las principales interfaces del sistema.

> **Nota:** Agregar aquí capturas reales de SpaCita.

### Página principal

<img width="1920" height="1020" alt="image" src="https://github.com/user-attachments/assets/765351d0-e6a7-400e-baf6-405652e636d9" />

### Inicio de sesión

<img width="1920" height="1020" alt="image" src="https://github.com/user-attachments/assets/64e68cb6-86fb-4a56-855d-3fb8a0165a08" />

### Panel administrativo

<img width="1920" height="1020" alt="image" src="https://github.com/user-attachments/assets/162007ad-cbf6-4d5d-92b2-22d64677717c" />

### Agenda de citas

<img width="1920" height="1020" alt="image" src="https://github.com/user-attachments/assets/63300671-7f92-47d3-b6a4-55753b255312" />

### Servicios y disponibilidad

<img width="1920" height="1020" alt="image" src="https://github.com/user-attachments/assets/e3068f28-3702-4ccd-be2e-337e9236c59d" />

### Caja y devoluciones

<img width="1920" height="1020" alt="image" src="https://github.com/user-attachments/assets/de1fb877-d566-4177-a5f7-e7d002b85654" />

### Auditoría y reportes

<img width="1920" height="1020" alt="image" src="https://github.com/user-attachments/assets/4ac9d539-afa5-4089-9db9-b9e0dea83ba5" />

## 🛠️ Tecnologías utilizadas

| Tecnología | Uso dentro del proyecto |
|---|---|
| Java 21 | Lenguaje principal de programación. |
| Spring Boot 3.5 | Framework para el desarrollo de la aplicación. |
| Spring Security | Autenticación y autorización por roles. |
| Spring Data JPA | Persistencia y acceso a datos. |
| Thymeleaf | Motor de plantillas para las vistas web. |
| Bootstrap | Diseño y estilos de la interfaz. |
| PostgreSQL | Sistema gestor de base de datos. |
| Neon | Alojamiento de PostgreSQL en la nube. |
| Flyway | Gestión de migraciones de base de datos. |
| Maven | Administración de dependencias y construcción del proyecto. |

## 🏗️ Arquitectura del sistema

SpaCita utiliza una arquitectura cliente-servidor implementada en una única aplicación Spring Boot.

**Funcionamiento general:**

1. El usuario interactúa desde el navegador.
2. El servidor recibe y procesa las solicitudes.
3. Spring Security verifica los permisos del usuario.
4. Los controladores gestionan las operaciones del sistema.
5. Spring Data JPA permite interactuar con la base de datos.
6. Thymeleaf genera las vistas HTML que recibe el navegador.

**Características de la arquitectura:**

- Una sola aplicación Spring Boot.
- Arquitectura cliente-servidor.
- Vistas renderizadas mediante Thymeleaf.
- Persistencia mediante PostgreSQL.
- Migraciones administradas con Flyway.
- Sin microservicios ni API REST.
- Sin capa `service`, de acuerdo con las restricciones del proyecto académico.

## 🗄️ Base de datos

El proyecto utiliza **PostgreSQL alojado en Neon**.

Flyway administra las migraciones de la base de datos mediante scripts ubicados en:

```text
src/main/resources/db/migration/
```

La migración `V2__sprint3_citas_auditoria.sql` incorpora las estructuras relacionadas con:

- Citas.
- Historial de citas.
- Valoraciones.
- Pagos.
- Devoluciones.

El historial de citas cuenta con restricciones que impiden modificar o eliminar sus registros, garantizando la trazabilidad de las operaciones.

Hibernate utiliza el modo `validate` para comprobar que las entidades coincidan con la estructura existente de la base de datos.

## 🚀 Instalación y ejecución

### Requisitos previos

Para ejecutar el proyecto se necesita:

- Java 21.
- Maven.
- Una base de datos PostgreSQL.
- Conexión a internet para acceder a Neon y descargar dependencias.

### 1. Clonar el repositorio

```bash
git clone https://github.com/sarithpinto/SpaCita-SS.git
```

### 2. Configurar la base de datos

Crear un archivo `.env` en la carpeta principal del proyecto con las siguientes variables:

```properties
DB_URL=jdbc:postgresql://TU_HOST/TU_BASE?sslmode=require
DB_USER=TU_USUARIO
DB_PASSWORD=TU_PASSWORD
```

Reemplazar los valores de ejemplo por las credenciales correspondientes a la base de datos.

**Importante:** El archivo `.env` contiene información privada y no debe publicarse en GitHub.

### 3. Ejecutar la aplicación

Desde una terminal ubicada en la carpeta del proyecto:

```bash
mvn spring-boot:run
```

También es posible ejecutar el archivo `INICIAR_SPACITA.bat` o iniciar la aplicación desde Spring Tools Suite (STS).

### 4. Acceder al sistema

Una vez iniciada la aplicación, abrir el navegador en:

http://localhost:8081

## 🧪 Pruebas del sistema

El proyecto incluye pruebas automatizadas para verificar el funcionamiento de sus principales módulos y reglas de negocio.

### Sprint1Test

Comprueba aspectos como:

- Inicio de sesión de los 10 roles.
- Menús y permisos.
- Restricciones de acceso.
- Bitácora.
- Catálogo de servicios.
- Clientes.
- Asistencias.
- Disponibilidad.

### Sprint3Test

Comprueba:

- Tarifas al agendar citas.
- Cruces de horarios.
- Disponibilidad de terapeutas.
- Flujo completo de atención.
- Valoración de clientes.
- Pagos y devoluciones.
- Cancelaciones.
- Historial inalterable.
- Permisos de reportes y auditoría.

### RestriccionesTest

Verifica el cumplimiento de las restricciones de arquitectura establecidas para el proyecto académico.

## 🎬 Demostración del sistema

Se propone el siguiente recorrido para mostrar las funcionalidades principales de SpaCita:

1. **Recepción:** consultar disponibilidad y agendar una cita.
2. **Recepción:** registrar la llegada del cliente.
3. **Terapeuta:** realizar la valoración y finalizar el servicio.
4. **Caja:** cobrar el servicio y solicitar una devolución.
5. **Gerencia:** autorizar o rechazar la devolución.
6. **Caja:** realizar la entrega autorizada.
7. **Auditor:** consultar los controles y la trazabilidad.
8. **Gerencia:** consultar informes e indicadores.

## 👩‍💻 Autora

**Sarith Pinto**

Proyecto académico desarrollado con Java, Spring Boot y PostgreSQL.

---

<div align="center">

### 🌿 SpaCita

**Organizando el bienestar, una cita a la vez.**

*Versión 1.0.0 — Sprint 3*

</div>
