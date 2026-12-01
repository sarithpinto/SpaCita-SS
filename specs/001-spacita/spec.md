# Especificación SpaCita — versión final (v3.0, Sprint 3)

## Roles (10)
ADMIN, GERENTE, RECEPCIONISTA, CAJERO, COORDINADOR, RRHH, MANTENIMIENTO, TERAPEUTA, AUDITOR, CLIENTE.
La matriz de permisos está en `src/main/java/com/spacita/config/Modulo.java`.

## Alcance por sprint
| Sprint | Entrega |
|---|---|
| 1 | Los 10 roles inician sesión y ven solo sus opciones; registro de servicios, tarifas, terapeutas, cabinas, clientes y asistencias |
| 2 | Base de datos aparte en PostgreSQL (Neon) con Flyway; bitácora protegida por trigger; controladores con repositorios JPA (sin capa service) |
| 3 | Agenda de citas, valoración del cliente (análisis), cierre de la sesión, caja, devoluciones autorizadas por la Gerencia, trazabilidad, auditoría, reportes y versión final |

## Requisitos Sprint 1 y 2 (EARS)
- **REQ-01** Cuando un usuario envía correo y contraseña válidos y su cuenta está activa, el sistema iniciará la sesión y mostrará el inicio de su rol.
- **REQ-02** Si las credenciales son inválidas o la cuenta está inactiva, el sistema rechazará el acceso y lo registrará en la bitácora.
- **REQ-03** El sistema mostrará en el menú únicamente las opciones permitidas al rol de la sesión.
- **REQ-04** Si un usuario solicita una opción no permitida para su rol, el sistema responderá 403 y registrará el intento.
- **REQ-05** Cuando el Administrador registre un servicio, el sistema exigirá duración (15–240 min) y tarifa para las tres franjas.
- **REQ-06** Cuando se registre una terapeuta, el sistema exigirá al menos un servicio habilitado y una hora de fin posterior a la de inicio.
- **REQ-07** Mientras una fecha sea festivo, el sistema aplicará la tarifa de festivo; si es sábado o domingo, la de fin de semana.
- **REQ-08** Si una terapeuta tiene AUSENTE o PERMISO en una fecha, el sistema no la mostrará como disponible ese día.
- **REQ-09** Cuando un empleado marque su entrada después de su hora esperada más 10 minutos, el sistema la registrará como TARDE.
- **REQ-10** El sistema no permitirá dos registros de asistencia del mismo empleado en la misma fecha.
- **REQ-11** Cuando RRHH registre AUSENTE o PERMISO, el sistema exigirá el motivo.

## Requisitos Sprint 3 (EARS)
- **REQ-12** Cuando Recepción o el Cliente agenden una cita, el sistema exigirá fecha y hora futuras, terapeuta activa, habilitada para el servicio, sin ausencia ese día y con el servicio completo dentro de su horario; rechazará cruces con otra cita de la terapeuta, de la cabina o del cliente, y fijará el valor según la franja de la fecha.
- **REQ-13** El sistema solo permitirá cambiar el estado de una cita según su ciclo de vida: PROGRAMADA → EN_SPA → EN_ATENCION o NO_APTA → ATENDIDA → PAGADA → REEMBOLSADA; PROGRAMADA y EN_SPA pueden pasar a CANCELADA.
- **REQ-14** Cuando Recepción cancele una cita, el sistema exigirá el motivo; el Cliente solo podrá cancelar sus propias citas programadas y hasta 2 horas antes.
- **REQ-15** Cuando la terapeuta asignada valore al cliente (solo con la cita EN_SPA), el sistema registrará tipo de piel, alergias, contraindicaciones y presión; si el cliente no es apto exigirá el motivo y la cita pasará a NO_APTA sin cobro y liberando el horario.
- **REQ-16** Si una terapeuta distinta a la asignada intenta valorar o cerrar una cita, el sistema responderá 403 y lo registrará en la bitácora.
- **REQ-17** Cuando la terapeuta termine el servicio, el sistema exigirá las recomendaciones para el cliente y la cita pasará a ATENDIDA.
- **REQ-18** Cuando Caja cobre una cita ATENDIDA, el sistema registrará el valor de la tarifa de la cita (no editable); tarjeta y transferencia exigen número de aprobación.
- **REQ-19** Cuando Caja solicite una devolución, el sistema exigirá una cita pagada sin otra devolución en trámite, un valor entre 1 y lo pagado y un motivo de al menos 10 caracteres.
- **REQ-20** Solo la Gerencia podrá autorizar o rechazar una devolución (el rechazo exige comentario) y nunca quien la solicitó; Caja solo podrá entregar devoluciones autorizadas, y la cita pasará a REEMBOLSADA.
- **REQ-21** Cada cambio de estado de una cita quedará en un historial con usuario, fecha y hora, estado anterior y nuevo; el historial no se podrá modificar ni borrar (trigger en PostgreSQL).
- **REQ-22** El panel de auditoría verificará: pagos iguales a la tarifa (AUD-01), citas atendidas cobradas (AUD-02), valoración antes del servicio (AUD-03), devoluciones con autorización válida (AUD-04), devoluciones aprobadas entregadas en máximo 1 día (AUD-05) y citas pasadas cerradas (AUD-06).
- **REQ-23** Los reportes mostrarán ingresos, ingreso neto, devoluciones, citas por estado, ingresos por servicio, productividad por terapeuta, recaudo por método de pago y puntualidad del personal en un rango de fechas.
- **REQ-24** La disponibilidad descontará las horas ya agendadas y, si la fecha es hoy, las horas que ya pasaron.

## Criterios de aceptación (ejemplos)
- Given el usuario caja@spacita.com (Cajero), when abre /usuarios, then recibe 403 y la bitácora suma un registro ACCESO_DENEGADO.
- Given el servicio Masaje relajante ($120.000 entre semana, $132.000 fin de semana), when Recepción agenda con Camila Duarte el sábado 21/11/2026 a las 10:00, then la cita queda PROGRAMADA por $132.000 hasta las 11:00 y con un registro en el historial.
- Given esa cita, when se intenta agendar con Camila a las 10:30 del mismo día, then se rechaza por cruce de horario y esa hora ya no aparece en la disponibilidad.
- Given una cita EN_SPA de Camila Duarte, when Valentina Gómez intenta valorarla, then recibe 403.
- Given una cita ATENDIDA de Reflexología podal (martes 17/11/2026), when Caja cobra con tarjeta sin número de aprobación, then se rechaza; con número de aprobación queda PAGADA por $70.000.
- Given esa cita pagada, when Caja pide devolver $80.000, then se rechaza por superar lo pagado; con $30.000 queda SOLICITADA, Caja no puede entregarla ni autorizarla (403) y, después de que la Gerencia la autoriza, Caja la entrega y la cita queda REEMBOLSADA con 6 registros de historial.
- Given una cita del cliente a las 10:00 de hoy y la hora actual 08:25, when el cliente intenta cancelarla, then se rechaza por tener menos de 2 horas de anticipación.
- Given un registro del historial de una cita, when se intenta modificar directamente en la base, then PostgreSQL lo impide.
