package com.spacita.config;

import com.spacita.model.*;
import com.spacita.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * Datos de prueba de SpaCita. Las tablas las crea Flyway (db/migration/V1__esquema_inicial.sql)
 * en PostgreSQL (Neon); esta clase solo carga los datos ficticios la primera vez que arranca la app
 * (si la tabla de roles está vacía). Contraseña de todos los usuarios: Spa2026*
 */
@Component
@org.springframework.core.annotation.Order(1)
public class DatosIniciales implements CommandLineRunner {

    private final RolRepository roles;
    private final UsuarioRepository usuarios;
    private final ServicioRepository servicios;
    private final TerapeutaRepository terapeutas;
    private final CabinaRepository cabinas;
    private final ClienteRepository clientes;
    private final AsistenciaRepository asistencias;
    private final FestivoRepository festivos;
    private final BitacoraRepository bitacora;
    private final PasswordEncoder encoder;

    private final Map<String, Rol> rolPorNombre = new HashMap<>();
    private final Map<String, Usuario> usuarioPorCorreo = new HashMap<>();
    private final Map<String, Servicio> servicioPorNombre = new HashMap<>();
    private String claveCifrada;

    public DatosIniciales(RolRepository roles, UsuarioRepository usuarios, ServicioRepository servicios,
                          TerapeutaRepository terapeutas, CabinaRepository cabinas, ClienteRepository clientes,
                          AsistenciaRepository asistencias, FestivoRepository festivos,
                          BitacoraRepository bitacora, PasswordEncoder encoder) {
        this.roles = roles;
        this.usuarios = usuarios;
        this.servicios = servicios;
        this.terapeutas = terapeutas;
        this.cabinas = cabinas;
        this.clientes = clientes;
        this.asistencias = asistencias;
        this.festivos = festivos;
        this.bitacora = bitacora;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (roles.count() > 0) return;   // ya hay datos: no se vuelve a cargar
        claveCifrada = encoder.encode("Spa2026*");
        cargarRoles();
        cargarUsuarios();
        cargarServicios();
        cargarTerapeutas();
        cargarCabinas();
        cargarClientes();
        cargarFestivos();
        cargarAsistencias();
        bitacora.save(new Bitacora("sistema", "CARGA_INICIAL", "Carga de datos ficticios del Sprint 1", "EXITOSA"));
    }

    // ---------------------------------------------------------------- Roles (10)
    private void cargarRoles() {
        rol("ADMIN", "Administrador", "Gestiona usuarios, catálogo, terapeutas, cabinas, citas y asistencias; ve todo");
        rol("GERENTE", "Gerente", "Consulta catálogo, citas y asistencias, autoriza devoluciones y revisa los reportes");
        rol("RECEPCIONISTA", "Recepcionista", "Registra clientes, agenda y cancela citas y registra la llegada del cliente");
        rol("CAJERO", "Cajero", "Cobra las citas atendidas, solicita devoluciones y entrega las autorizadas");
        rol("COORDINADOR", "Coordinador de terapeutas", "Registra terapeutas, sus especialidades y horarios");
        rol("RRHH", "Talento humano", "Registra y corrige las asistencias del personal");
        rol("MANTENIMIENTO", "Mantenimiento", "Registra cabinas y cambia su estado (disponible o en mantenimiento)");
        rol("TERAPEUTA", "Terapeuta", "Atiende su agenda: valoración del cliente antes del servicio y nota de la sesión");
        rol("AUDITOR", "Auditor", "Solo consulta: bitácora, auditoría, trazabilidad de citas, pagos y reportes");
        rol("CLIENTE", "Cliente", "Agenda y cancela sus citas, consulta servicios y edita su perfil");
    }

    private void rol(String nombre, String etiqueta, String descripcion) {
        Rol r = new Rol();
        r.setNombre(nombre);
        r.setEtiqueta(etiqueta);
        r.setDescripcion(descripcion);
        rolPorNombre.put(nombre, roles.save(r));
    }

    // ---------------------------------------------------------------- Usuarios
    private void cargarUsuarios() {
        usuario("Laura Méndez", "admin@spacita.com", "ADMIN");
        usuario("Carlos Rueda", "gerente@spacita.com", "GERENTE");
        usuario("Daniela Ortiz", "recepcion@spacita.com", "RECEPCIONISTA");
        usuario("Juliana Pabón", "recepcion2@spacita.com", "RECEPCIONISTA");
        usuario("Andrés Villamizar", "caja@spacita.com", "CAJERO");
        usuario("Paola Serrano", "coordinacion@spacita.com", "COORDINADOR");
        usuario("Mónica Arenas", "rrhh@spacita.com", "RRHH");
        usuario("Jorge Plata", "mantenimiento@spacita.com", "MANTENIMIENTO");
        usuario("Felipe Cáceres", "auditor@spacita.com", "AUDITOR");
        usuario("Valentina Gómez", "terapeuta@spacita.com", "TERAPEUTA");
        usuario("Sofía Rojas", "sofia.rojas@spacita.com", "TERAPEUTA");
        usuario("Camila Duarte", "camila.duarte@spacita.com", "TERAPEUTA");
        usuario("Natalia Rincón", "natalia.rincon@spacita.com", "TERAPEUTA");
        usuario("Mariana López", "cliente@spacita.com", "CLIENTE");
        usuario("Julián Pinto", "julian.pinto@correo.com", "CLIENTE");
        usuario("Ana Suárez", "ana.suarez@correo.com", "CLIENTE");
    }

    private void usuario(String nombre, String correo, String rol) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setCorreo(correo);
        u.setPassword(claveCifrada);
        u.setRol(rolPorNombre.get(rol));
        u.setCreadoEn(LocalDateTime.of(2026, 11, 11, 8, 0));
        usuarioPorCorreo.put(correo, usuarios.save(u));
    }

    // ---------------------------------------------------------------- Servicios y tarifas
    private void cargarServicios() {
        servicio("Masaje relajante", "Masaje de cuerpo completo con aceites esenciales", 60, 120000);
        servicio("Masaje descontracturante", "Masaje de presión profunda para espalda y cuello", 90, 165000);
        servicio("Masaje con piedras calientes", "Masaje con piedras volcánicas a temperatura controlada", 90, 180000);
        servicio("Limpieza facial profunda", "Limpieza, extracción, mascarilla e hidratación", 60, 110000);
        servicio("Exfoliación corporal", "Exfoliación con sales marinas y crema hidratante", 45, 95000);
        servicio("Reflexología podal", "Masaje en puntos reflejos de los pies", 30, 70000);
        servicio("Sauna y jacuzzi", "Acceso a zona húmeda por persona", 30, 60000);
        servicio("Manicure spa", "Manicure con exfoliación e hidratación de manos", 45, 55000);
    }

    /** Fin de semana = base + 10 %; festivo = base + 20 %. */
    private void servicio(String nombre, String descripcion, int minutos, long precioBase) {
        Servicio s = new Servicio();
        s.setNombre(nombre);
        s.setDescripcion(descripcion);
        s.setDuracionMin(minutos);
        s.setPrecioBase(BigDecimal.valueOf(precioBase));
        s.getTarifas().add(new Tarifa(s, Franja.ENTRE_SEMANA, BigDecimal.valueOf(precioBase)));
        s.getTarifas().add(new Tarifa(s, Franja.FIN_DE_SEMANA, BigDecimal.valueOf(Math.round(precioBase * 1.1))));
        s.getTarifas().add(new Tarifa(s, Franja.FESTIVO, BigDecimal.valueOf(Math.round(precioBase * 1.2))));
        servicioPorNombre.put(nombre, servicios.save(s));
    }

    // ---------------------------------------------------------------- Terapeutas
    private void cargarTerapeutas() {
        terapeuta("terapeuta@spacita.com", "1098765432", "3104567890", "08:00", "16:00",
                "Masaje relajante", "Masaje descontracturante", "Masaje con piedras calientes", "Reflexología podal");
        terapeuta("sofia.rojas@spacita.com", "1095123456", "3159876543", "10:00", "18:00",
                "Limpieza facial profunda", "Exfoliación corporal", "Manicure spa");
        terapeuta("camila.duarte@spacita.com", "1102345678", "3201234567", "08:00", "16:00",
                "Masaje relajante", "Exfoliación corporal", "Reflexología podal", "Sauna y jacuzzi");
        terapeuta("natalia.rincon@spacita.com", "1100987654", "3007654321", "12:00", "20:00",
                "Masaje descontracturante", "Masaje con piedras calientes", "Limpieza facial profunda");
    }

    private void terapeuta(String correo, String documento, String telefono, String inicio, String fin,
                           String... serviciosHabilitados) {
        Usuario u = usuarioPorCorreo.get(correo);
        Terapeuta t = new Terapeuta();
        t.setUsuario(u);
        t.setNombre(u.getNombre());
        t.setDocumento(documento);
        t.setTelefono(telefono);
        t.setHoraInicio(LocalTime.parse(inicio));
        t.setHoraFin(LocalTime.parse(fin));
        t.setEstado(EstadoTerapeuta.ACTIVA);
        t.setServicios(new HashSet<>());
        for (String s : serviciosHabilitados) t.getServicios().add(servicioPorNombre.get(s));
        terapeutas.save(t);
    }

    // ---------------------------------------------------------------- Cabinas
    private void cargarCabinas() {
        cabina("Cabina Loto", "Individual", 1, EstadoCabina.DISPONIBLE);
        cabina("Cabina Bambú", "Individual", 1, EstadoCabina.DISPONIBLE);
        cabina("Cabina Orquídea", "Pareja", 2, EstadoCabina.DISPONIBLE);
        cabina("Cabina Facial", "Facial", 1, EstadoCabina.DISPONIBLE);
        cabina("Zona húmeda", "Sauna y jacuzzi", 6, EstadoCabina.MANTENIMIENTO);
    }

    private void cabina(String nombre, String tipo, int capacidad, EstadoCabina estado) {
        Cabina c = new Cabina();
        c.setNombre(nombre);
        c.setTipo(tipo);
        c.setCapacidad(capacidad);
        c.setEstado(estado);
        cabinas.save(c);
    }

    // ---------------------------------------------------------------- Clientes
    private void cargarClientes() {
        cliente("cliente@spacita.com", "Mariana López", "1098111222", "3115556677", "cliente@spacita.com", "1995-04-12");
        cliente("julian.pinto@correo.com", "Julián Pinto", "1095222333", "3128889900", "julian.pinto@correo.com", "1988-09-30");
        cliente("ana.suarez@correo.com", "Ana Suárez", "1097333444", "3014443322", "ana.suarez@correo.com", "2000-01-21");
        cliente(null, "Ricardo Fuentes", "91234567", "3172223344", "ricardo.fuentes@correo.com", "1979-06-05");
        cliente(null, "Diana Castellanos", "63456789", "3186667788", "diana.castellanos@correo.com", "1985-11-14");
        cliente(null, "Tatiana Ardila", "1099444555", "3021112233", "tatiana.ardila@correo.com", "1998-03-08");
    }

    private void cliente(String cuenta, String nombres, String documento, String telefono, String correo, String nacimiento) {
        Cliente c = new Cliente();
        c.setUsuario(cuenta == null ? null : usuarioPorCorreo.get(cuenta));
        c.setNombres(nombres);
        c.setDocumento(documento);
        c.setTelefono(telefono);
        c.setCorreo(correo);
        c.setFechaNacimiento(LocalDate.parse(nacimiento));
        c.setCreadoEn(LocalDateTime.of(2026, 11, 11, 9, 0));
        clientes.save(c);
    }

    // ---------------------------------------------------------------- Festivos de Colombia 2026
    private void cargarFestivos() {
        List<String[]> lista = List.of(
                new String[]{"2026-01-01", "Año Nuevo"}, new String[]{"2026-01-12", "Día de los Reyes Magos"},
                new String[]{"2026-03-23", "Día de San José"}, new String[]{"2026-04-02", "Jueves Santo"},
                new String[]{"2026-04-03", "Viernes Santo"}, new String[]{"2026-05-01", "Día del Trabajo"},
                new String[]{"2026-05-18", "Ascensión del Señor"}, new String[]{"2026-06-08", "Corpus Christi"},
                new String[]{"2026-06-15", "Sagrado Corazón"}, new String[]{"2026-06-29", "San Pedro y San Pablo"},
                new String[]{"2026-07-20", "Día de la Independencia"}, new String[]{"2026-08-07", "Batalla de Boyacá"},
                new String[]{"2026-08-17", "Asunción de la Virgen"}, new String[]{"2026-10-12", "Día de la Raza"},
                new String[]{"2026-11-02", "Todos los Santos"}, new String[]{"2026-11-16", "Independencia de Cartagena"},
                new String[]{"2026-12-08", "Inmaculada Concepción"}, new String[]{"2026-12-25", "Navidad"});
        for (String[] f : lista) {
            Festivo festivo = new Festivo();
            festivo.setFecha(LocalDate.parse(f[0]));
            festivo.setNombre(f[1]);
            festivos.save(festivo);
        }
    }

    // ---------------------------------------------------------------- Asistencias (11 al 17 de noviembre)
    private void cargarAsistencias() {
        asistencia("admin@spacita.com", "2026-11-11", "07:49", "17:12", EstadoAsistencia.PRESENTE, null, "admin@spacita.com");
        asistencia("gerente@spacita.com", "2026-11-11", "07:47", "17:17", EstadoAsistencia.PRESENTE, null, "gerente@spacita.com");
        asistencia("recepcion@spacita.com", "2026-11-11", "08:30", "17:01", EstadoAsistencia.TARDE, null, "recepcion@spacita.com");
        asistencia("recepcion2@spacita.com", "2026-11-11", "07:51", "17:01", EstadoAsistencia.PRESENTE, null, "recepcion2@spacita.com");
        asistencia("caja@spacita.com", "2026-11-11", "08:25", "17:02", EstadoAsistencia.TARDE, null, "caja@spacita.com");
        asistencia("coordinacion@spacita.com", "2026-11-11", "08:02", "17:13", EstadoAsistencia.PRESENTE, null, "coordinacion@spacita.com");
        asistencia("rrhh@spacita.com", "2026-11-11", "08:30", "17:03", EstadoAsistencia.TARDE, null, "rrhh@spacita.com");
        asistencia("mantenimiento@spacita.com", "2026-11-11", "08:05", "17:20", EstadoAsistencia.PRESENTE, null, "mantenimiento@spacita.com");
        asistencia("terapeuta@spacita.com", "2026-11-11", "07:46", "16:18", EstadoAsistencia.PRESENTE, null, "terapeuta@spacita.com");
        asistencia("sofia.rojas@spacita.com", "2026-11-11", "09:46", "18:07", EstadoAsistencia.PRESENTE, null, "sofia.rojas@spacita.com");
        asistencia("camila.duarte@spacita.com", "2026-11-11", "08:16", "16:09", EstadoAsistencia.TARDE, null, "camila.duarte@spacita.com");
        asistencia("natalia.rincon@spacita.com", "2026-11-11", "12:02", "20:03", EstadoAsistencia.PRESENTE, null, "natalia.rincon@spacita.com");
        asistencia("admin@spacita.com", "2026-11-12", "08:02", "17:05", EstadoAsistencia.PRESENTE, null, "admin@spacita.com");
        asistencia("gerente@spacita.com", "2026-11-12", "08:30", "17:20", EstadoAsistencia.TARDE, null, "gerente@spacita.com");
        asistencia("recepcion@spacita.com", "2026-11-12", "07:48", "17:17", EstadoAsistencia.PRESENTE, null, "recepcion@spacita.com");
        asistencia("recepcion2@spacita.com", "2026-11-12", "08:03", "17:01", EstadoAsistencia.PRESENTE, null, "recepcion2@spacita.com");
        asistencia("caja@spacita.com", "2026-11-12", null, null, EstadoAsistencia.AUSENTE, "No se presentó ni avisó", "rrhh@spacita.com");
        asistencia("coordinacion@spacita.com", "2026-11-12", "08:02", "17:13", EstadoAsistencia.PRESENTE, null, "coordinacion@spacita.com");
        asistencia("rrhh@spacita.com", "2026-11-12", "07:59", "17:18", EstadoAsistencia.PRESENTE, null, "rrhh@spacita.com");
        asistencia("mantenimiento@spacita.com", "2026-11-12", "07:56", "17:09", EstadoAsistencia.PRESENTE, null, "mantenimiento@spacita.com");
        asistencia("terapeuta@spacita.com", "2026-11-12", "07:50", "16:07", EstadoAsistencia.PRESENTE, null, "terapeuta@spacita.com");
        asistencia("sofia.rojas@spacita.com", "2026-11-12", "10:21", "18:16", EstadoAsistencia.TARDE, null, "sofia.rojas@spacita.com");
        asistencia("camila.duarte@spacita.com", "2026-11-12", "07:55", "16:14", EstadoAsistencia.PRESENTE, null, "camila.duarte@spacita.com");
        asistencia("natalia.rincon@spacita.com", "2026-11-12", "11:47", "20:03", EstadoAsistencia.PRESENTE, null, "natalia.rincon@spacita.com");
        asistencia("admin@spacita.com", "2026-11-13", "07:50", "17:10", EstadoAsistencia.PRESENTE, null, "admin@spacita.com");
        asistencia("gerente@spacita.com", "2026-11-13", "08:27", "17:13", EstadoAsistencia.TARDE, null, "gerente@spacita.com");
        asistencia("recepcion@spacita.com", "2026-11-13", "08:33", "17:02", EstadoAsistencia.TARDE, null, "recepcion@spacita.com");
        asistencia("recepcion2@spacita.com", "2026-11-13", "08:03", "17:10", EstadoAsistencia.PRESENTE, null, "recepcion2@spacita.com");
        asistencia("caja@spacita.com", "2026-11-13", "07:56", "17:19", EstadoAsistencia.PRESENTE, null, "caja@spacita.com");
        asistencia("coordinacion@spacita.com", "2026-11-13", "07:59", "17:02", EstadoAsistencia.PRESENTE, null, "coordinacion@spacita.com");
        asistencia("rrhh@spacita.com", "2026-11-13", "07:53", "17:15", EstadoAsistencia.PRESENTE, null, "rrhh@spacita.com");
        asistencia("mantenimiento@spacita.com", "2026-11-13", "07:47", "17:01", EstadoAsistencia.PRESENTE, null, "mantenimiento@spacita.com");
        asistencia("terapeuta@spacita.com", "2026-11-13", "07:54", "16:20", EstadoAsistencia.PRESENTE, null, "terapeuta@spacita.com");
        asistencia("sofia.rojas@spacita.com", "2026-11-13", "10:06", "18:14", EstadoAsistencia.PRESENTE, null, "sofia.rojas@spacita.com");
        asistencia("camila.duarte@spacita.com", "2026-11-13", null, null, EstadoAsistencia.PERMISO, "Cita médica (permiso aprobado)", "rrhh@spacita.com");
        asistencia("natalia.rincon@spacita.com", "2026-11-13", "12:06", "20:11", EstadoAsistencia.PRESENTE, null, "natalia.rincon@spacita.com");
        asistencia("admin@spacita.com", "2026-11-14", "08:26", "17:11", EstadoAsistencia.TARDE, null, "admin@spacita.com");
        asistencia("gerente@spacita.com", "2026-11-14", "08:15", "17:15", EstadoAsistencia.TARDE, null, "gerente@spacita.com");
        asistencia("recepcion@spacita.com", "2026-11-14", "08:21", "17:04", EstadoAsistencia.TARDE, null, "recepcion@spacita.com");
        asistencia("recepcion2@spacita.com", "2026-11-14", "07:57", "17:12", EstadoAsistencia.PRESENTE, null, "recepcion2@spacita.com");
        asistencia("mantenimiento@spacita.com", "2026-11-14", "08:00", "17:02", EstadoAsistencia.PRESENTE, null, "mantenimiento@spacita.com");
        asistencia("terapeuta@spacita.com", "2026-11-14", "08:24", "16:17", EstadoAsistencia.TARDE, null, "terapeuta@spacita.com");
        asistencia("sofia.rojas@spacita.com", "2026-11-14", "09:49", "18:13", EstadoAsistencia.PRESENTE, null, "sofia.rojas@spacita.com");
        asistencia("camila.duarte@spacita.com", "2026-11-14", "07:53", "16:13", EstadoAsistencia.PRESENTE, null, "camila.duarte@spacita.com");
        asistencia("natalia.rincon@spacita.com", "2026-11-14", "12:06", "20:12", EstadoAsistencia.PRESENTE, null, "natalia.rincon@spacita.com");
        asistencia("admin@spacita.com", "2026-11-17", "07:57", null, EstadoAsistencia.PRESENTE, null, "admin@spacita.com");
        asistencia("recepcion@spacita.com", "2026-11-17", "07:54", null, EstadoAsistencia.PRESENTE, null, "recepcion@spacita.com");
        asistencia("terapeuta@spacita.com", "2026-11-17", "07:52", null, EstadoAsistencia.PRESENTE, null, "terapeuta@spacita.com");
        asistencia("mantenimiento@spacita.com", "2026-11-17", "07:55", null, EstadoAsistencia.PRESENTE, null, "mantenimiento@spacita.com");
    }

    private void asistencia(String correo, String fecha, String entrada, String salida,
                            EstadoAsistencia estado, String observacion, String registradoPor) {
        Asistencia a = new Asistencia();
        a.setUsuario(usuarioPorCorreo.get(correo));
        a.setFecha(LocalDate.parse(fecha));
        a.setHoraEntrada(entrada == null ? null : LocalTime.parse(entrada));
        a.setHoraSalida(salida == null ? null : LocalTime.parse(salida));
        a.setEstado(estado);
        a.setObservacion(observacion);
        a.setRegistradoPor(usuarioPorCorreo.get(registradoPor));
        asistencias.save(a);
    }
}
