package com.spacita.dto;

import com.spacita.model.Cabina;
import com.spacita.model.Franja;
import com.spacita.model.Servicio;
import com.spacita.model.Terapeuta;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** HU-07: lo que se muestra en la pantalla de disponibilidad. */
public record DisponibilidadResultado(Servicio servicio, LocalDate fecha, Franja franja, String festivo,
                                      BigDecimal valor, List<TerapeutaDisponible> terapeutas, List<Cabina> cabinas) {

    /** Una terapeuta libre y las horas de inicio en que puede atender el servicio. */
    public record TerapeutaDisponible(Terapeuta terapeuta, List<LocalTime> horas) {}
}
