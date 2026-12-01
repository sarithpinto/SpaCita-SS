package com.spacita.repository;

import com.spacita.model.Cita;
import com.spacita.model.CitaHistorial;
import com.spacita.model.EstadoCita;
import org.springframework.data.repository.Repository;

import java.time.LocalDateTime;
import java.util.List;

/** Solo guardar y consultar: el historial de una cita no se edita ni se borra. */
public interface CitaHistorialRepository extends Repository<CitaHistorial, Long> {

    CitaHistorial save(CitaHistorial h);

    long count();

    List<CitaHistorial> findByCitaIdOrderByFechaHoraAscIdAsc(Long citaId);

    List<CitaHistorial> findByFechaHoraBetweenOrderByFechaHoraDesc(LocalDateTime desde, LocalDateTime hasta);

    /** Registra el cambio de estado de la cita (quién, cuándo, de qué estado a cuál). */
    default void registrar(Cita cita, EstadoCita anterior, String usuario, LocalDateTime cuando, String detalle) {
        save(new CitaHistorial(cita, anterior, cita.getEstado(), usuario, cuando, detalle));
    }
}
