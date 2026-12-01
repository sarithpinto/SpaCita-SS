package com.spacita.config;

import java.util.List;

/**
 * Fuente única de permisos (HU-04): de aquí salen tanto el menú de cada rol
 * como las reglas de Spring Security. Si un rol no está en "verRoles", la
 * opción no aparece en su menú y la URL responde 403.
 */
public enum Modulo {

    USUARIOS("/usuarios", "Usuarios y roles", "bi-person-gear",
            List.of("ADMIN"),
            List.of("ADMIN")),

    SERVICIOS("/servicios", "Servicios y tarifas", "bi-flower1",
            List.of("ADMIN", "GERENTE", "RECEPCIONISTA", "CAJERO", "COORDINADOR", "CLIENTE"),
            List.of("ADMIN")),

    TERAPEUTAS("/terapeutas", "Terapeutas", "bi-person-hearts",
            List.of("ADMIN", "GERENTE", "RECEPCIONISTA", "COORDINADOR", "RRHH"),
            List.of("ADMIN", "COORDINADOR")),

    CABINAS("/cabinas", "Cabinas", "bi-door-open",
            List.of("ADMIN", "GERENTE", "RECEPCIONISTA", "MANTENIMIENTO"),
            List.of("ADMIN", "MANTENIMIENTO")),

    CLIENTES("/clientes", "Clientes", "bi-people",
            List.of("ADMIN", "GERENTE", "RECEPCIONISTA", "CAJERO"),
            List.of("ADMIN", "RECEPCIONISTA")),

    // ------------------------- Sprint 3 -------------------------
    CITAS("/citas", "Agenda de citas", "bi-calendar3",
            List.of("ADMIN", "GERENTE", "RECEPCIONISTA", "CAJERO", "COORDINADOR", "AUDITOR"),
            List.of("ADMIN", "RECEPCIONISTA")),

    MIS_CITAS("/mis-citas", "Mis citas", "bi-calendar-heart",
            List.of("CLIENTE"),
            List.of("CLIENTE")),

    ATENCION("/atencion", "Atención y valoración", "bi-clipboard2-pulse",
            List.of("ADMIN", "COORDINADOR", "TERAPEUTA"),
            List.of("TERAPEUTA")),

    PAGOS("/pagos", "Caja y pagos", "bi-cash-coin",
            List.of("ADMIN", "GERENTE", "CAJERO", "AUDITOR"),
            List.of("CAJERO")),

    DEVOLUCIONES("/devoluciones", "Devoluciones autorizadas", "bi-arrow-counterclockwise",
            List.of("ADMIN", "GERENTE", "CAJERO", "AUDITOR"),
            List.of("CAJERO", "GERENTE")),

    DISPONIBILIDAD("/disponibilidad", "Disponibilidad", "bi-calendar-check",
            List.of("ADMIN", "GERENTE", "RECEPCIONISTA", "CAJERO", "COORDINADOR",
                    "RRHH", "MANTENIMIENTO", "TERAPEUTA", "AUDITOR", "CLIENTE"),
            List.of()),

    MI_ASISTENCIA("/mi-asistencia", "Mi asistencia", "bi-clock-history",
            List.of("ADMIN", "GERENTE", "RECEPCIONISTA", "CAJERO", "COORDINADOR",
                    "RRHH", "MANTENIMIENTO", "TERAPEUTA"),
            List.of("ADMIN", "GERENTE", "RECEPCIONISTA", "CAJERO", "COORDINADOR",
                    "RRHH", "MANTENIMIENTO", "TERAPEUTA")),

    ASISTENCIAS("/asistencias", "Asistencias del personal", "bi-clipboard-check",
            List.of("ADMIN", "GERENTE", "COORDINADOR", "RRHH", "AUDITOR"),
            List.of("ADMIN", "RRHH")),

    MI_PERFIL("/mi-perfil", "Mi perfil", "bi-person-circle",
            List.of("CLIENTE"),
            List.of("CLIENTE")),

    REPORTES("/reportes", "Reportes e indicadores", "bi-bar-chart-line",
            List.of("ADMIN", "GERENTE", "AUDITOR"),
            List.of()),

    AUDITORIA("/auditoria", "Auditoría", "bi-shield-check",
            List.of("ADMIN", "AUDITOR"),
            List.of()),

    BITACORA("/bitacora", "Bitácora", "bi-journal-text",
            List.of("ADMIN", "AUDITOR"),
            List.of());

    private final String url;
    private final String etiqueta;
    private final String icono;
    private final List<String> verRoles;
    private final List<String> editarRoles;

    Modulo(String url, String etiqueta, String icono, List<String> verRoles, List<String> editarRoles) {
        this.url = url;
        this.etiqueta = etiqueta;
        this.icono = icono;
        this.verRoles = verRoles;
        this.editarRoles = editarRoles;
    }

    public boolean puedeVer(String rol) { return verRoles.contains(rol); }
    public boolean puedeEditar(String rol) { return editarRoles.contains(rol); }

    public String getUrl() { return url; }
    public String getEtiqueta() { return etiqueta; }
    public String getIcono() { return icono; }
    public List<String> getVerRoles() { return verRoles; }
    public List<String> getEditarRoles() { return editarRoles; }
}
