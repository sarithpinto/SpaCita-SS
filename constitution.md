# Constitución de SpaCita

1. La especificación (`specs/001-spacita/spec.md`) es la fuente de verdad; el código implementa solo lo aprobado.
2. Cada rol hace únicamente lo que su función exige; toda acción rechazada queda en la bitácora.
3. La bitácora solo admite inserciones: no se edita ni se borra.
4. Contraseñas cifradas con BCrypt; ningún secreto ni dato real de clientes en el repositorio (Ley 1581 de 2012).
5. Los permisos se definen en un único lugar (`Modulo`) para que menú y seguridad no se contradigan.
6. Cada criterio de aceptación tiene una prueba automatizada.
7. Arquitectura cliente-servidor (Spring MVC + Thymeleaf), sin microservicios ni API REST. Base de datos aparte en PostgreSQL (Neon), sin H2 ni MongoDB: las tablas las crea Flyway con los scripts de `db/migration` y los datos de prueba salen de `DatosIniciales` y `DatosSprint3`. Sin capa `service`: los controladores usan directamente los repositorios JPA.
8. Ninguna cita cambia de estado sin respetar su ciclo de vida (`EstadoCita`); cada cambio queda en un historial que solo admite inserciones (trazabilidad).
9. Separación de funciones: el dinero solo se devuelve con autorización de la Gerencia, y quien solicita una devolución nunca puede autorizarla.
