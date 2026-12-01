package com.spacita.model;

import java.util.List;
import java.util.Map;

/**
 * Ciclo de vida de una cita (de qué estado a cuál se puede pasar):
 * PROGRAMADA → EN_SPA → (valoración) EN_ATENCION o NO_APTA → ATENDIDA → PAGADA → REEMBOLSADA.
 * PROGRAMADA y EN_SPA también pueden pasar a CANCELADA.
 */
public enum EstadoCita {
    PROGRAMADA("Programada", "text-bg-secondary"),
    EN_SPA("Cliente en el spa", "text-bg-info"),
    EN_ATENCION("En atención", "text-bg-primary"),
    NO_APTA("No apta", "text-bg-warning"),
    ATENDIDA("Atendida (por cobrar)", "text-bg-dark"),
    PAGADA("Pagada", "text-bg-success"),
    CANCELADA("Cancelada", "text-bg-light border"),
    REEMBOLSADA("Con devolución", "text-bg-danger");

    private static final Map<EstadoCita, List<EstadoCita>> SIGUIENTES = Map.of(
            PROGRAMADA, List.of(EN_SPA, CANCELADA),
            EN_SPA, List.of(EN_ATENCION, NO_APTA, CANCELADA),
            EN_ATENCION, List.of(ATENDIDA),
            ATENDIDA, List.of(PAGADA),
            PAGADA, List.of(REEMBOLSADA));

    /** Estados en los que la cita ya no ocupa a la terapeuta ni la cabina. */
    public static final List<EstadoCita> LIBERAN_HORARIO = List.of(CANCELADA, NO_APTA);

    private final String etiqueta;
    private final String color;

    EstadoCita(String etiqueta, String color) {
        this.etiqueta = etiqueta;
        this.color = color;
    }

    public boolean puedePasarA(EstadoCita nuevo) {
        return SIGUIENTES.getOrDefault(this, List.of()).contains(nuevo);
    }

    public String getEtiqueta() { return etiqueta; }
    public String getColor() { return color; }
}
