package com.spacita.repository;

import com.spacita.model.Cita;
import com.spacita.model.Cliente;
import com.spacita.model.EstadoCita;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;

public interface CitaRepository extends JpaRepository<Cita, Long> {

    List<Cita> findByFechaBetweenOrderByFechaAscHoraInicioAsc(LocalDate desde, LocalDate hasta);

    List<Cita> findByFechaOrderByHoraInicioAsc(LocalDate fecha);

    List<Cita> findByClienteOrderByFechaDescHoraInicioDesc(Cliente cliente);

    List<Cita> findByTerapeutaIdAndFechaOrderByHoraInicioAsc(Long terapeutaId, LocalDate fecha);

    List<Cita> findByTerapeutaIdAndFechaAndEstadoNotIn(Long terapeutaId, LocalDate fecha, Collection<EstadoCita> estados);

    List<Cita> findByEstadoOrderByFechaAscHoraInicioAsc(EstadoCita estado);

    List<Cita> findByEstadoIn(Collection<EstadoCita> estados);

    long countByFecha(LocalDate fecha);

    long countByEstado(EstadoCita estado);

    long countByClienteAndFechaGreaterThanEqualAndEstado(Cliente cliente, LocalDate fecha, EstadoCita estado);

    // ---- Cruces de horario: la franja [inicio, fin) se cruza con otra cita que no esté cancelada ni no apta ----

    boolean existsByTerapeutaIdAndFechaAndEstadoNotInAndHoraInicioLessThanAndHoraFinGreaterThan(
            Long terapeutaId, LocalDate fecha, Collection<EstadoCita> libres, LocalTime fin, LocalTime inicio);

    boolean existsByCabinaIdAndFechaAndEstadoNotInAndHoraInicioLessThanAndHoraFinGreaterThan(
            Long cabinaId, LocalDate fecha, Collection<EstadoCita> libres, LocalTime fin, LocalTime inicio);

    boolean existsByClienteIdAndFechaAndEstadoNotInAndHoraInicioLessThanAndHoraFinGreaterThan(
            Long clienteId, LocalDate fecha, Collection<EstadoCita> libres, LocalTime fin, LocalTime inicio);

    default boolean terapeutaOcupada(Long terapeutaId, LocalDate fecha, LocalTime inicio, LocalTime fin) {
        return existsByTerapeutaIdAndFechaAndEstadoNotInAndHoraInicioLessThanAndHoraFinGreaterThan(
                terapeutaId, fecha, EstadoCita.LIBERAN_HORARIO, fin, inicio);
    }

    default boolean cabinaOcupada(Long cabinaId, LocalDate fecha, LocalTime inicio, LocalTime fin) {
        return existsByCabinaIdAndFechaAndEstadoNotInAndHoraInicioLessThanAndHoraFinGreaterThan(
                cabinaId, fecha, EstadoCita.LIBERAN_HORARIO, fin, inicio);
    }

    default boolean clienteOcupado(Long clienteId, LocalDate fecha, LocalTime inicio, LocalTime fin) {
        return existsByClienteIdAndFechaAndEstadoNotInAndHoraInicioLessThanAndHoraFinGreaterThan(
                clienteId, fecha, EstadoCita.LIBERAN_HORARIO, fin, inicio);
    }
}
